package asof.heated_constructs.development;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.TimeUnit;

final class LiveDatagen {

    static final Logger LOGGER = LogUtils.getLogger();

    private static final String ENABLED_PROPERTY = "heated_constructs.liveDatagen";
    private static final String PROJECT_PROPERTY = "heated_constructs.projectDir";
    private static final String DIAGNOSTICS_PROPERTY = "heated_constructs.diagnostics";
    private static final String DEBOUNCE_PROPERTY = "heated_constructs.debounceMs";
    private static final String TIMEOUT_PROPERTY = "heated_constructs.timeoutSeconds";

    private static final long MAX_LOG_SIZE = 4_000_000L;

    private static boolean started;
    private static volatile Process child;

    private LiveDatagen() {
    }

    static synchronized void start() {
        if (started || !isEnabled()) {
            return;
        }

        String directory = System.getProperty(PROJECT_PROPERTY);

        if (directory == null) {
            LOGGER.warn("Live Datagen: project directory missing");
            return;
        }

        started = true;

        Path root = Path.of(directory);
        Thread worker = createWorker(root);

        registerShutdownHook(worker);

        worker.start();
    }

    static boolean isEnabled() {
        return Boolean.getBoolean(ENABLED_PROPERTY);
    }

    static boolean diagnosticsEnabled() {
        return Boolean.getBoolean(DIAGNOSTICS_PROPERTY);
    }

    private static Thread createWorker(Path root) {
        Thread worker = new Thread(
                () -> watch(root),
                "Heated Constructs Live Datagen"
        );

        worker.setDaemon(true);

        return worker;
    }

    private static void registerShutdownHook(Thread worker) {
        Thread shutdown = new Thread(
                () -> shutdown(worker),
                "Live Datagen shutdown"
        );

        Runtime.getRuntime().addShutdownHook(shutdown);
    }

    private static void shutdown(Thread worker) {
        worker.interrupt();

        Process process = child;

        if (process != null) {
            stop(process);
        }
    }

    private static void watch(Path root) {
        try (var watcher = new SourceWatcher(root)) {
            ResourceSync sync = new ResourceSync(
                    root.resolve("build/resources/main")
            );

            LOGGER.info(
                    "Live Datagen watching src/main, src/development and Gradle configuration in {}",
                    root
            );

            processChanges(root, watcher, sync);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            LOGGER.error("Live Datagen watcher stopped", e);
        }
    }

    private static void processChanges(
            Path root,
            SourceWatcher watcher,
            ResourceSync sync
    ) throws IOException, InterruptedException {
        SourceWatcher.Work pending = SourceWatcher.Work.NONE;

        while (!Thread.currentThread().isInterrupted()) {
            SourceWatcher.Work work = watcher.next(
                    Long.getLong(DEBOUNCE_PROPERTY, 500L),
                    pending == SourceWatcher.Work.NONE ? 0L : 5000L
            );

            if (work == SourceWatcher.Work.NONE && pending == SourceWatcher.Work.NONE) {
                continue;
            }

            pending = pending.merge(work);

            String task = resolveTask(pending);

            try {
                regenerate(root, sync, task);

                pending = SourceWatcher.Work.NONE;
            } catch (IOException e) {
                LOGGER.error(
                        "Live {} pending; retrying automatically. See run/live-datagen.log",
                        task,
                        e
                );
            }
        }
    }

    private static String resolveTask(SourceWatcher.Work work) {
        return switch (work) {
            case CLIENT, SERVER -> "runData";
            case SYNC -> "processResources";
            default -> "runData";
        };
    }

    private static void regenerate(
            Path root,
            ResourceSync sync,
            String task
    ) throws IOException, InterruptedException {
        Path lock = root.resolve("run/live-datagen.lock");

        try (
                var channel = FileChannel.open(
                        lock,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.WRITE
                );

                var ignored = channel.lock()
        ) {
            long start = System.nanoTime();

            LOGGER.info("Starting live {}", task);

            gradle(root, task);

            long staged = System.nanoTime();

            ResourceSync.Changes changes = publish(root, sync);

            logPublication(task, start, staged, changes);
            logDiagnostics(changes);

            queueReloads(changes);
        }
    }

    private static ResourceSync.Changes publish(
            Path root,
            ResourceSync sync
    ) throws IOException, InterruptedException {
        try (var publication = PublicationLock.acquire(true)) {
            return sync.publish(root.resolve("build/live/stage"));
        }
    }

    private static void queueReloads(ResourceSync.Changes changes) {
        ReloadCoordinator.CLIENT.queue(changes);
        ReloadCoordinator.SERVER.queue(changes);
    }

    private static void logPublication(
            String task,
            long start,
            long staged,
            ResourceSync.Changes changes
    ) {
        LOGGER.info(
                "{} staged in {} ms, sync {} ms (+{} ~{} -{}) {}",
                task,
                (staged - start) / 1_000_000,
                (System.nanoTime() - staged) / 1_000_000,
                changes.added().size(),
                changes.modified().size(),
                changes.removed().size(),
                changes.categories()
        );
    }

    private static void logDiagnostics(ResourceSync.Changes changes) {
        if (!diagnosticsEnabled()) {
            return;
        }

        LOGGER.info(
                "{} heap {}",
                changes,
                ManagementFactory.getMemoryMXBean().getHeapMemoryUsage()
        );
    }

    private static void gradle(
            Path root,
            String task
    ) throws IOException, InterruptedException {
        Path log = root.resolve("run/live-datagen.log");

        rotateLog(log);

        Process process = createProcess(root, task, log);

        LOGGER.info("Live Gradle wrapper PID {}", process.pid());

        child = process;

        try {
            awaitProcess(process);
        } finally {
            cleanupProcess(process);
        }
    }

    private static Process createProcess(
            Path root,
            String task,
            Path log
    ) throws IOException {
        return new ProcessBuilder(createArguments(task))
                .directory(root.toFile())
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.appendTo(log.toFile()))
                .start();
    }

    private static String[] createArguments(String task) {
        String stage = "-PliveStage=" + task;

        boolean windows = System.getProperty("os.name")
                .startsWith("Windows");

        return windows
                ? new String[]{
                "cmd.exe",
                "/d",
                "/c",
                "gradlew.bat",
                "stageLiveResources",
                stage
        }
                : new String[]{
                "sh",
                "gradlew",
                "stageLiveResources",
                stage
        };
    }

    private static void rotateLog(Path log) throws IOException {
        if (!Files.exists(log) || Files.size(log) <= MAX_LOG_SIZE) {
            return;
        }

        Files.move(
                log,
                log.resolveSibling("live-datagen.previous.log"),
                StandardCopyOption.REPLACE_EXISTING
        );
    }

    private static void awaitProcess(
            Process process
    ) throws IOException, InterruptedException {
        long timeout = Long.getLong(TIMEOUT_PROPERTY, 180L);

        if (!process.waitFor(timeout, TimeUnit.SECONDS)) {
            throw new IOException("Gradle timed out");
        }

        int exitCode = process.exitValue();

        if (exitCode != 0) {
            throw new IOException("Gradle exit " + exitCode);
        }
    }

    private static void cleanupProcess(Process process) {
        if (process.isAlive()) {
            stop(process);
        }

        child = null;
    }

    private static void stop(Process process) {
        // Disconnect the wrapper without killing a reusable daemon.
        process.descendants()
                .filter(LiveDatagen::isGradleWrapper)
                .forEach(ProcessHandle::destroyForcibly);

        process.destroyForcibly();
    }

    private static boolean isGradleWrapper(ProcessHandle handle) {
        return handle.info()
                .commandLine()
                .orElse("")
                .contains("gradle-wrapper.jar");
    }
}