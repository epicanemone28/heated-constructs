package asof.heated_constructs.development;

import java.io.IOException;
import java.nio.file.*;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static java.nio.file.StandardWatchEventKinds.*;

final class SourceWatcher implements AutoCloseable {
    enum Work {
        NONE, SYNC, CLIENT, SERVER, ALL;

        Work merge(Work other) {
            if (this == other) return this;
            if (this == NONE || other == NONE || this == SYNC || other == SYNC) {
                return ordinal() > other.ordinal() ? this : other;
            }
            return ALL;
        }
    }

    private final Path root;
    private final WatchService service;
    private final Set<Path> directories = new HashSet<>();

    SourceWatcher(Path root) throws IOException {
        this.root = root;
        service = root.getFileSystem().newWatchService();
        try {
            register(root);
            register(root.resolve("src"));
            for (String dir : new String[]{"src/main", "src/development", "gradle"}) {
                tree(root.resolve(dir));
            }
        } catch (IOException e) {
            close();
            throw e;
        }
    }

    private void register(Path dir) throws IOException {
        dir.register(service, ENTRY_CREATE, ENTRY_DELETE, ENTRY_MODIFY);
        directories.add(dir);
    }

    private void tree(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return;
        try (var paths = Files.walk(dir)) {
            for (Path path : paths.filter(Files::isDirectory).toList()) register(path);
        }
    }

    static Work classify(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        if (name.startsWith(".") || path.contains("/.") || name.endsWith("~")
                || name.matches(".*\\.(tmp|bak|swp|log|class)") || name.contains("___jb_")) return Work.NONE;
        if (path.equals("live-regenerate")) return Work.ALL;
        if (path.startsWith("src/main/sprites/")) return Work.SYNC;
        if (path.startsWith("src/main/resources/assets/") || path.startsWith("src/main/resources/data/")) return Work.SYNC;
        if (path.startsWith("src/main/java/") && name.endsWith(".java")) {
            if (path.contains("/datagen/client/")) return Work.CLIENT;
            if (path.contains("/datagen/server/")) return Work.SERVER;
            if (path.contains("/integration/") || path.contains("/mixin/")) {
                LiveDatagen.LOGGER.warn("Restart for plugin discovery or mixin changes: {}", path);
                return Work.NONE;
            }
            if (path.contains("/registry/") || name.equals("HeatedConstructs.java")) {
                LiveDatagen.LOGGER.warn("Restart for registration or initialization changes: {}", path);
            } else if (path.contains("/client/")
                    || path.contains("/recipe/") || name.equals("RecipeProcessor.java") || name.endsWith("Renderer.java")
                    || name.endsWith("Screen.java") || path.contains("/network/") && !name.equals("HeatLevel.java")
                    || name.endsWith("BlockEntity.java") || name.endsWith("Menu.java")) {
                return Work.NONE;
            }
            return Work.ALL;
        }
        if (path.startsWith("src/") || path.startsWith("gradle/") || path.endsWith(".gradle") || path.equals("gradle.properties")) {
            LiveDatagen.LOGGER.warn("Restart after infrastructure or metadata changes: {}", path);
        }
        return Work.NONE;
    }

    Work next(long delay) throws IOException, InterruptedException {
        Work work = Work.NONE;
        WatchKey key = service.take();
        do {
            Path parent = (Path) key.watchable();
            for (WatchEvent<?> event : key.pollEvents()) {
                if (event.kind() == OVERFLOW) {
                    tree(root.resolve("src/main"));
                    work = Work.ALL;
                    continue;
                }
                Path file = parent.resolve((Path) event.context());
                String path = root.relativize(file).toString().replace('\\', '/');
                if (parent.equals(root) && !Set.of("src", "gradle", "live-regenerate", "gradle.properties",
                        "build.gradle", "settings.gradle").contains(path)) continue;
                if (parent.equals(root.resolve("src")) && !Set.of("src/main", "src/development").contains(path)) continue;
                if (event.kind() == ENTRY_MODIFY && directories.contains(file)) continue;
                if (event.kind() == ENTRY_CREATE && Files.isDirectory(file)) {
                    try {
                        if (path.equals("src")) {
                            register(file);
                            tree(file.resolve("main"));
                            tree(file.resolve("development"));
                        } else tree(file);
                    } catch (NoSuchFileException ignored) {
                        // A transient directory disappeared during registration.
                    }
                    work = work.merge(directoryWork(path));
                } else if (event.kind() == ENTRY_DELETE && directories.contains(file)) {
                    directories.removeIf(p -> p.startsWith(file));
                    work = work.merge(directoryWork(path));
                } else {
                    Work change = classify(path);
                    if (change != Work.NONE && Boolean.getBoolean("heated_constructs.diagnostics")) LiveDatagen.LOGGER.info("Live change {} -> {}", path, change);
                    work = work.merge(change);
                }
            }
            key.reset();
            key = service.poll(Math.max(1, delay), TimeUnit.MILLISECONDS);
        } while (key != null);
        return work;
    }

    private static Work directoryWork(String path) {
        if (path.startsWith("src/main/resources") || path.startsWith("src/main/sprites")) return Work.SYNC;
        return path.equals("src") || path.startsWith("src/main") ? Work.ALL : Work.NONE;
    }

    @Override
    public void close() throws IOException {
        service.close();
    }
}
