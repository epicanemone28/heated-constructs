package asof.heated_constructs.development;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.channels.FileChannel;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.TimeUnit;

final class LiveDatagen {
    static final Logger LOGGER = LogUtils.getLogger();
    private static boolean started;
    private static volatile Process child;

    private LiveDatagen() {}

    static synchronized void start() {
        if (started || !Boolean.getBoolean("heated_constructs.liveDatagen")) {
            return;
        }
        String directory = System.getProperty("heated_constructs.projectDir");
        if (directory == null) {
            LOGGER.warn("Live Datagen: project directory missing");
            return;
        }
        started = true;
        Path root = Path.of(directory);
        Thread worker = new Thread(() -> watch(root), "Heated Constructs Live Datagen");
        worker.setDaemon(true);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            worker.interrupt();
            Process process = child;
            if (process != null) {
                stop(process);
            }
        }, "Live Datagen shutdown"));
        worker.start();
    }

    private static void watch(Path root) {
        try (var watcher = new SourceWatcher(root)) {
            var sync = new ResourceSync(root.resolve("build/resources/main"));
            var pending = SourceWatcher.Work.NONE;
            LOGGER.info("Live Datagen watching src/main, src/development and Gradle configuration in {}", root);
            while (!Thread.currentThread().isInterrupted()) {
                var work = watcher.next(Long.getLong("heated_constructs.debounceMs", 500));
                if (work == SourceWatcher.Work.NONE) continue;
                pending = pending.merge(work);
                String task = switch (pending) {
                    case CLIENT -> "runClientData";
                    case SERVER -> "runServerData";
                    case SYNC -> "processResources";
                    default -> "runData";
                };
                Path lock = root.resolve("run/live-datagen.lock");
                try (var channel = FileChannel.open(lock, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                     var ignored = channel.lock()) {
                    long start = System.nanoTime();
                    LOGGER.info("Starting live {}", task);
                    gradle(root, task);
                    long staged = System.nanoTime();
                    ResourceSync.Changes changes;
                    try (var publication = PublicationLock.acquire(true)) {
                        changes = sync.publish(root.resolve("build/live/stage"));
                    }
                    LOGGER.info("{} staged in {} ms, sync {} ms (+{} ~{} -{}) {}", task,
                            (staged - start) / 1_000_000, (System.nanoTime() - staged) / 1_000_000,
                            changes.added().size(), changes.modified().size(), changes.removed().size(), changes.categories());
                    if (Boolean.getBoolean("heated_constructs.diagnostics")) {
                        LOGGER.info("{} heap {}", changes, java.lang.management.ManagementFactory.getMemoryMXBean().getHeapMemoryUsage());
                    }
                    ReloadCoordinator.CLIENT.queue(changes);
                    ReloadCoordinator.SERVER.queue(changes);
                    pending = SourceWatcher.Work.NONE;
                } catch (IOException e) {
                    LOGGER.error("Live {} pending until next change. See run/live-datagen.log", task, e);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            LOGGER.error("Live Datagen watcher stopped", e);
        }
    }

    private static void stop(Process process) {
        // Disconnect the wrapper to request cancellation; never kill a reusable daemon.
        process.descendants().filter(handle -> handle.info().commandLine().orElse("").contains("gradle-wrapper.jar"))
                .forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }

    private static void gradle(Path root, String task) throws IOException, InterruptedException {
        boolean windows = System.getProperty("os.name").startsWith("Windows");
        String stage = "-PliveStage=" + task;
        String[] arguments = windows
                ? new String[]{"cmd.exe", "/d", "/c", "gradlew.bat", "stageLiveResources", stage}
                : new String[]{"sh", "gradlew", "stageLiveResources", stage};
        Path log = root.resolve("run/live-datagen.log");
        if (Files.exists(log) && Files.size(log) > 4_000_000) {
            Files.move(log, log.resolveSibling("live-datagen.previous.log"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        Process process = new ProcessBuilder(arguments).directory(root.toFile())
                .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.appendTo(log.toFile())).start();
        LOGGER.info("Live Gradle wrapper PID {}", process.pid());
        child = process;
        try {
            if (!process.waitFor(Long.getLong("heated_constructs.timeoutSeconds", 180), TimeUnit.SECONDS)) {
                throw new IOException("Gradle timed out");
            }
            if (process.exitValue() != 0) throw new IOException("Gradle exit " + process.exitValue());
        } finally {
            if (process.isAlive()) {
                stop(process);
            }
            child = null;
        }
    }
}
