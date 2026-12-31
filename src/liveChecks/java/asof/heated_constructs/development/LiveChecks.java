package asof.heated_constructs.development;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;


public final class LiveChecks {

    private static final int WATCH_TIMEOUT = 100;

    private static final String RELOAD_RETRIES_PROPERTY =
            "heated_constructs.reloadRetries";

    private LiveChecks() {
    }

    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("live-check");

        try {
            checkSourceWatcher(root);
            checkWorkMerging();
            checkSourceClassification();

            ResourceSync.Changes changes = checkResourceSync(root);

            checkReloadCoordinator(changes);

            System.out.println("All live checks passed.");
        } finally {
            deleteDirectory(root);
        }
    }

    private static void checkSourceWatcher(Path root) throws Exception {
        Path assets = Files.createDirectories(
                root.resolve("src/main/resources/assets/example")
        );

        try (var watcher = new SourceWatcher(root)) {
            Path file = assets.resolve("lang.json");

            Files.writeString(file, "a");
            expectWork(watcher, SourceWatcher.Work.SYNC, "Resource creation");

            Files.writeString(file, "b");
            expectWork(watcher, SourceWatcher.Work.SYNC, "Resource modification");

            Path temporary = Files.writeString(
                    assets.resolve("edit.tmp"),
                    "c"
            );

            Files.move(
                    temporary,
                    file,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
            );

            expectWork(watcher, SourceWatcher.Work.SYNC, "Atomic resource replacement");

            Path renamed = Files.move(
                    file,
                    assets.resolve("new.json")
            );

            expectWork(watcher, SourceWatcher.Work.SYNC, "Resource rename");

            Files.delete(renamed);
            expectWork(watcher, SourceWatcher.Work.SYNC, "Resource deletion");

            Files.writeString(assets.resolve("ignore.bak"), "test");
            expectWork(watcher, SourceWatcher.Work.NONE, "Backup file exclusion");

            Path models = Files.createDirectories(
                    assets.resolve("new/models")
            );

            expectWork(watcher, SourceWatcher.Work.SYNC, "Directory creation");

            Files.writeString(models.resolve("item.json"), "{}");
            expectWork(watcher, SourceWatcher.Work.SYNC, "Nested resource creation");
        }
    }

    private static void checkWorkMerging() {
        expectEquals(
                SourceWatcher.Work.ALL,
                SourceWatcher.Work.CLIENT.merge(SourceWatcher.Work.SERVER),
                "Client and server work merging"
        );

        expectEquals(
                SourceWatcher.Work.CLIENT,
                SourceWatcher.Work.SYNC.merge(SourceWatcher.Work.CLIENT),
                "Sync and client work merging"
        );
    }

    private static void checkSourceClassification() {
        expectEquals(
                SourceWatcher.Work.NONE,
                SourceWatcher.classify(
                        "src/main/java/a/network/HeatNetwork.java"
                ),
                "Network source classification"
        );

        expectEquals(
                SourceWatcher.Work.ALL,
                SourceWatcher.classify(
                        "src/main/java/a/network/HeatLevel.java"
                ),
                "Shared source classification"
        );

        expectEquals(
                SourceWatcher.Work.CLIENT,
                SourceWatcher.classify(
                        "src/main/java/a/datagen/client/Lang.java"
                ),
                "Client datagen classification"
        );

        expectEquals(
                SourceWatcher.Work.SERVER,
                SourceWatcher.classify(
                        "src/main/java/a/datagen/server/Recipe.java"
                ),
                "Server datagen classification"
        );
    }

    private static ResourceSync.Changes checkResourceSync(
            Path root
    ) throws IOException {
        Path stage = Files.createDirectory(root.resolve("stage"));
        Path target = root.resolve("output");

        Files.createDirectory(stage.resolve("META-INF"));

        Path resource = Files.createDirectories(
                stage.resolve("assets/example")
        ).resolve("item.json");

        Files.writeString(resource, "1");

        var sync = new ResourceSync(target);
        var first = sync.publish(stage);

        expectEquals(1, first.added().size(), "Added resource count");

        require(
                !first.affects("data"),
                "Asset publication must not affect server data"
        );

        Path published = target.resolve(stage.relativize(resource));
        var originalTimestamp = Files.getLastModifiedTime(published);

        var unchanged = sync.publish(stage);

        require(
                !unchanged.affects("assets"),
                "Unchanged resources must not trigger asset updates"
        );

        expectEquals(
                originalTimestamp,
                Files.getLastModifiedTime(published),
                "Unchanged resource timestamp"
        );

        Files.writeString(resource, "2");

        expectEquals(
                1,
                sync.publish(stage).modified().size(),
                "Modified resource count"
        );

        Files.writeString(resource.resolveSibling("keep.json"), "{}");
        sync.publish(stage);
        Files.delete(resource);

        expectEquals(
                1,
                sync.publish(stage).removed().size(),
                "Removed resource count"
        );

        return first;
    }

    private static void checkReloadCoordinator(
            ResourceSync.Changes assetChanges
    ) {
        var client = ReloadCoordinator.CLIENT;
        var server = ReloadCoordinator.SERVER;

        var dataChanges = new ResourceSync.Changes(
                Set.of(Path.of("data/test")),
                Set.of(),
                Set.of()
        );

        var running = new CompletableFuture<Void>();
        var calls = new AtomicInteger();

        String previousRetries = System.getProperty(
                RELOAD_RETRIES_PROPERTY
        );

        try {
            client.queue(assetChanges);
            server.queue(dataChanges);

            client.tick(() -> running);
            client.queue(assetChanges);

            server.tick(() -> unexpectedReload(
                    "Server reload during active client reload"
            ));

            running.complete(null);

            client.tick(() -> {
                calls.incrementAndGet();
                return CompletableFuture.completedFuture(null);
            });

            expectEquals(
                    1,
                    calls.get(),
                    "Deferred client reload count"
            );

            client.tick(() -> unexpectedReload(
                    "Redundant client reload"
            ));

            System.setProperty(RELOAD_RETRIES_PROPERTY, "0");

            server.queue(dataChanges);

            server.tick(() -> {
                calls.incrementAndGet();

                return CompletableFuture.failedFuture(
                        new IllegalStateException("Expected test failure")
                );
            });

            expectEquals(
                    2,
                    calls.get(),
                    "Failed server reload count"
            );

            server.tick(() -> unexpectedReload(
                    "Server reload retry when retries are disabled"
            ));

            server.queue(dataChanges);
            server.tick(() -> CompletableFuture.completedFuture(null));

            server.stopped();

            server.tick(() -> unexpectedReload(
                    "Server reload after stopping"
            ));
        } finally {
            if (previousRetries == null) {
                System.clearProperty(RELOAD_RETRIES_PROPERTY);
            } else {
                System.setProperty(
                        RELOAD_RETRIES_PROPERTY,
                        previousRetries
                );
            }
        }
    }

    private static void expectWork(
            SourceWatcher watcher,
            SourceWatcher.Work expected,
            String description
    ) throws Exception {
        expectEquals(
                expected,
                watcher.next(WATCH_TIMEOUT),
                description
        );
    }

    private static void expectEquals(
            Object expected,
            Object actual,
            String description
    ) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(
                    "%s: expected <%s>, received <%s>"
                            .formatted(description, expected, actual)
            );
        }
    }

    private static void require(
            boolean condition,
            String description
    ) {
        if (!condition) {
            throw new AssertionError(description);
        }
    }

    private static CompletableFuture<Void> unexpectedReload(
            String description
    ) {
        throw new AssertionError(description);
    }

    private static void deleteDirectory(Path root) throws IOException {
        try (var paths = Files.walk(root)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }
}