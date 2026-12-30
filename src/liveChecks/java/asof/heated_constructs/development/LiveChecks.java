package asof.heated_constructs.development;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static asof.heated_constructs.development.SourceWatcher.Work.*;

public final class LiveChecks {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("live-check");
        try {
            Path assets = Files.createDirectories(root.resolve("src/main/resources/assets/example"));
            try (var watcher = new SourceWatcher(root)) {
                Path file = assets.resolve("lang.json");
                Files.writeString(file, "a");
                assert watcher.next(100) == SYNC;
                Files.writeString(file, "b");
                assert watcher.next(100) == SYNC;
                Path temp = Files.writeString(assets.resolve("edit.tmp"), "c");
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                assert watcher.next(100) == SYNC;
                Path renamed = Files.move(file, assets.resolve("new.json"));
                assert watcher.next(100) == SYNC;
                Files.delete(renamed);
                assert watcher.next(100) == SYNC;
                Files.writeString(assets.resolve("ignore.bak"), "test");
                assert watcher.next(100) == NONE;
                Path folder = Files.createDirectories(assets.resolve("new/models"));
                assert watcher.next(100) == SYNC;
                Files.writeString(folder.resolve("item.json"), "{}");
                assert watcher.next(100) == SYNC;
            }
            assert CLIENT.merge(SERVER) == ALL;
            assert SYNC.merge(CLIENT) == CLIENT;
            assert SourceWatcher.classify("src/main/java/a/network/HeatNetwork.java") == NONE;
            assert SourceWatcher.classify("src/main/java/a/network/HeatLevel.java") == ALL;
            assert SourceWatcher.classify("src/main/java/a/datagen/client/Lang.java") == CLIENT;
            assert SourceWatcher.classify("src/main/java/a/datagen/server/Recipe.java") == SERVER;
            Path stage = Files.createDirectory(root.resolve("stage"));
            Files.createDirectory(stage.resolve("META-INF"));
            Path resource = Files.createDirectories(stage.resolve("assets/example")).resolve("item.json");
            Files.writeString(resource, "1");
            Path target = root.resolve("output");
            ResourceSync sync = new ResourceSync(target);
            var first = sync.publish(stage);
            assert first.added().size() == 1 && !first.affects("data");
            var stamp = Files.getLastModifiedTime(target.resolve(stage.relativize(resource)));
            assert !sync.publish(stage).affects("assets");
            assert stamp.equals(Files.getLastModifiedTime(target.resolve(stage.relativize(resource))));
            Files.writeString(resource, "2");
            assert sync.publish(stage).modified().size() == 1;
            Files.delete(resource);
            assert sync.publish(stage).removed().size() == 1;

            var client = ReloadCoordinator.CLIENT;
            var server = ReloadCoordinator.SERVER;
            client.queue(first);
            server.queue(new ResourceSync.Changes(Set.of(Path.of("data/test")), Set.of(), Set.of()));
            var running = new CompletableFuture<Void>();
            client.tick(() -> running);
            client.queue(first);
            AtomicInteger calls = new AtomicInteger();
            server.tick(() -> { throw new AssertionError(); });
            running.complete(null);
            client.tick(() -> {
                calls.incrementAndGet();
                return CompletableFuture.completedFuture(null);
            });
            assert calls.get() == 1;
            client.tick(() -> { throw new AssertionError(); });
            System.setProperty("heated_constructs.reloadRetries", "0");
            server.queue(new ResourceSync.Changes(Set.of(Path.of("data/test")), Set.of(), Set.of()));
            server.tick(() -> {
                calls.incrementAndGet();
                return CompletableFuture.failedFuture(new IllegalStateException("expected test failure"));
            });
            assert calls.get() == 2;
            server.tick(() -> { throw new AssertionError(); });
            server.queue(new ResourceSync.Changes(Set.of(Path.of("data/test")), Set.of(), Set.of()));
            server.tick(() -> CompletableFuture.completedFuture(null));
            server.stopped();
            server.tick(() -> { throw new AssertionError(); });
        } finally {
            try (var paths = Files.walk(root)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(path);
            }
        }
    }
}
