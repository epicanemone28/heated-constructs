package asof.heated_constructs.development;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import static java.nio.file.StandardWatchEventKinds.ENTRY_CREATE;
import static java.nio.file.StandardWatchEventKinds.ENTRY_DELETE;
import static java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY;
import static java.nio.file.StandardWatchEventKinds.OVERFLOW;

final class SourceWatcher implements AutoCloseable {

    private static final Pattern IGNORED_EXTENSIONS = Pattern.compile(
            ".*\\.(tmp|bak|swp|log|class)"
    );

    private static final List<String> WATCHED_TREES = List.of(
            "src/main",
            "src/development",
            "gradle"
    );

    private static final Set<String> ROOT_ENTRIES = Set.of(
            "src",
            "gradle",
            "live-regenerate",
            "gradle.properties",
            "build.gradle",
            "settings.gradle"
    );

    private static final Set<String> SOURCE_ENTRIES = Set.of(
            "src/main",
            "src/development"
    );

    private static final List<String> RESOURCE_PREFIXES = List.of(
            "src/main/sprites/",
            "src/main/resources/assets/",
            "src/main/resources/data/"
    );

    private static final List<String> RESTART_PATHS = List.of(
            "/integration/",
            "/mixin/"
    );

    private static final List<String> RUNTIME_PATHS = List.of(
            "/client/",
            "/recipe/"
    );

    private static final List<String> RUNTIME_SUFFIXES = List.of(
            "Renderer.java",
            "Screen.java",
            "BlockEntity.java",
            "Menu.java"
    );

    private final Path root;
    private final WatchService service;

    private final Set<Path> directories = new HashSet<>();

    enum Work {

        NONE,
        SYNC,
        CLIENT,
        SERVER,
        ALL;

        Work merge(Work other) {
            if (this == other) {
                return this;
            }

            if (isPassive() || other.isPassive()) {
                return ordinal() > other.ordinal() ? this : other;
            }

            return ALL;
        }

        private boolean isPassive() {
            return this == NONE || this == SYNC;
        }
    }

    private enum EventType {

        OVERFLOW,
        DIRECTORY_CREATED,
        DIRECTORY_DELETED,
        DIRECTORY_MODIFIED,
        FILE_CHANGED,
        IGNORED
    }

    SourceWatcher(Path root) throws IOException {
        this.root = root;

        service = root.getFileSystem().newWatchService();

        try {
            initialize();
        } catch (IOException e) {
            close();

            throw e;
        }
    }

    private void initialize() throws IOException {
        register(root);
        register(root.resolve("src"));

        for (String directory : WATCHED_TREES) {
            tree(root.resolve(directory));
        }
    }

    private void register(Path directory) throws IOException {
        directory.register(
                service,
                ENTRY_CREATE,
                ENTRY_DELETE,
                ENTRY_MODIFY
        );

        directories.add(directory);
    }

    private void tree(Path directory) throws IOException {
        if (!Files.isDirectory(directory)) {
            return;
        }

        try (var paths = Files.walk(directory)) {
            for (Path path : paths.filter(Files::isDirectory).toList()) {
                register(path);
            }
        }
    }

    static Work classify(String path) {
        String name = fileName(path);

        if (isIgnored(path, name)) {
            return Work.NONE;
        }

        if (path.equals("live-regenerate")) {
            return Work.ALL;
        }

        if (isResource(path)) {
            return Work.SYNC;
        }

        if (isJavaSource(path, name)) {
            return classifyJava(path, name);
        }

        warnInfrastructureChange(path);

        return Work.NONE;
    }

    private static String fileName(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private static boolean isIgnored(String path, String name) {
        return name.startsWith(".")
                || path.contains("/.")
                || name.endsWith("~")
                || name.contains("___jb_")
                || IGNORED_EXTENSIONS.matcher(name).matches();
    }

    private static boolean isResource(String path) {
        return RESOURCE_PREFIXES.stream()
                .anyMatch(path::startsWith);
    }

    private static boolean isJavaSource(String path, String name) {
        return path.startsWith("src/main/java/")
                && name.endsWith(".java");
    }

    private static Work classifyJava(String path, String name) {
        Work datagen = classifyDatagen(path);

        if (datagen != Work.NONE) {
            return datagen;
        }

        if (requiresPluginRestart(path)) {
            warnPluginRestart(path);

            return Work.NONE;
        }

        if (requiresRegistrationRestart(path, name)) {
            warnRegistrationRestart(path);

            return Work.ALL;
        }

        return isRuntimeSource(path, name)
                ? Work.NONE
                : Work.ALL;
    }

    private static Work classifyDatagen(String path) {
        if (path.contains("/datagen/client/")) {
            return Work.CLIENT;
        }

        if (path.contains("/datagen/server/")) {
            return Work.SERVER;
        }

        return Work.NONE;
    }

    private static boolean requiresPluginRestart(String path) {
        return RESTART_PATHS.stream()
                .anyMatch(path::contains);
    }

    private static boolean requiresRegistrationRestart(
            String path,
            String name
    ) {
        return path.contains("/registry/")
                || name.equals("HeatedConstructs.java");
    }

    private static boolean isRuntimeSource(String path, String name) {
        return RUNTIME_PATHS.stream().anyMatch(path::contains)
                || RUNTIME_SUFFIXES.stream().anyMatch(name::endsWith)
                || name.equals("RecipeProcessor.java")
                || isRuntimeNetwork(path, name);
    }

    private static boolean isRuntimeNetwork(String path, String name) {
        return path.contains("/network/")
                && !name.equals("HeatLevel.java");
    }

    private static boolean isInfrastructure(String path) {
        return path.startsWith("src/")
                || path.startsWith("gradle/")
                || path.endsWith(".gradle")
                || path.equals("gradle.properties");
    }

    private static void warnPluginRestart(String path) {
        LiveDatagen.LOGGER.warn(
                "Restart for plugin discovery or mixin changes: {}",
                path
        );
    }

    private static void warnRegistrationRestart(String path) {
        LiveDatagen.LOGGER.warn(
                "Restart for registration or initialization changes: {}",
                path
        );
    }

    private static void warnInfrastructureChange(String path) {
        if (!isInfrastructure(path)) {
            return;
        }

        LiveDatagen.LOGGER.warn(
                "Restart after infrastructure or metadata changes: {}",
                path
        );
    }

    Work next(long delay) throws IOException, InterruptedException {
        return next(delay, 0L);
    }

    Work next(long delay, long timeout) throws IOException, InterruptedException {
        Work work = Work.NONE;

        WatchKey key = timeout <= 0 ? service.take() : service.poll(timeout, TimeUnit.MILLISECONDS);
        if (key == null) {
            return Work.NONE;
        }

        do {
            work = work.merge(processKey(key));

            key.reset();

            key = service.poll(
                    Math.max(1, delay),
                    TimeUnit.MILLISECONDS
            );
        } while (key != null);

        return work;
    }

    private Work processKey(WatchKey key) throws IOException {
        Work work = Work.NONE;

        Path parent = (Path) key.watchable();

        for (WatchEvent<?> event : key.pollEvents()) {
            work = work.merge(processEvent(parent, event));
        }

        return work;
    }

    private Work processEvent(
            Path parent,
            WatchEvent<?> event
    ) throws IOException {
        if (event.kind() == OVERFLOW) {
            return handleOverflow();
        }

        Path file = parent.resolve((Path) event.context());

        String path = relativePath(file);

        EventType type = resolveEventType(
                parent,
                file,
                path,
                event
        );

        return switch (type) {
            case OVERFLOW -> handleOverflow();
            case DIRECTORY_CREATED -> handleDirectoryCreated(file, path);
            case DIRECTORY_DELETED -> handleDirectoryDeleted(file, path);
            case FILE_CHANGED -> handleFileChanged(path);
            case DIRECTORY_MODIFIED, IGNORED -> Work.NONE;
        };
    }

    private String relativePath(Path file) {
        return root.relativize(file)
                .toString()
                .replace('\\', '/');
    }

    private EventType resolveEventType(
            Path parent,
            Path file,
            String path,
            WatchEvent<?> event
    ) {
        if (!isWatchedEntry(parent, path)) {
            return EventType.IGNORED;
        }

        WatchEvent.Kind<?> kind = event.kind();

        boolean registeredDirectory = directories.contains(file);

        if (kind == ENTRY_MODIFY && registeredDirectory) {
            return EventType.DIRECTORY_MODIFIED;
        }

        if (kind == ENTRY_CREATE && Files.isDirectory(file)) {
            return EventType.DIRECTORY_CREATED;
        }

        if (kind == ENTRY_DELETE && registeredDirectory) {
            return EventType.DIRECTORY_DELETED;
        }

        return EventType.FILE_CHANGED;
    }

    private boolean isWatchedEntry(Path parent, String path) {
        if (parent.equals(root)) {
            return ROOT_ENTRIES.contains(path);
        }

        if (parent.equals(root.resolve("src"))) {
            return SOURCE_ENTRIES.contains(path);
        }

        return true;
    }

    private Work handleOverflow() throws IOException {
        tree(root.resolve("src/main"));

        return Work.ALL;
    }

    private Work handleDirectoryCreated(
            Path directory,
            String path
    ) throws IOException {
        try {
            registerCreatedDirectory(directory, path);
        } catch (NoSuchFileException ignored) {
            // A transient directory disappeared during registration.
        }

        return directoryWork(path);
    }

    private void registerCreatedDirectory(
            Path directory,
            String path
    ) throws IOException {
        if (!path.equals("src")) {
            tree(directory);

            return;
        }

        register(directory);

        tree(directory.resolve("main"));
        tree(directory.resolve("development"));
    }

    private Work handleDirectoryDeleted(Path directory, String path) {
        directories.removeIf(
                registered -> registered.startsWith(directory)
        );

        return directoryWork(path);
    }

    private Work handleFileChanged(String path) {
        Work change = classify(path);

        logChange(path, change);

        return change;
    }

    private static void logChange(String path, Work change) {
        if (change == Work.NONE || !LiveDatagen.diagnosticsEnabled()) {
            return;
        }

        LiveDatagen.LOGGER.info(
                "Live change {} -> {}",
                path,
                change
        );
    }

    private static Work directoryWork(String path) {
        if (isResourceDirectory(path)) {
            return Work.SYNC;
        }

        return path.equals("src") || path.startsWith("src/main")
                ? Work.ALL
                : Work.NONE;
    }

    private static boolean isResourceDirectory(String path) {
        return path.startsWith("src/main/resources")
                || path.startsWith("src/main/sprites");
    }

    @Override
    public void close() throws IOException {
        service.close();
    }
}