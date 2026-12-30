package asof.heated_constructs.development;

import java.io.IOException;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

import static java.nio.file.StandardCopyOption.*;

final class ResourceSync {
    record Changes(Set<Path> added, Set<Path> modified, Set<Path> removed) {
        Set<String> categories() {
            Set<String> kinds = new TreeSet<>();
            for (var group : List.of(added, modified, removed)) {
                for (Path path : group) {
                    String kind = path.getNameCount() > 2 ? path.getName(2).toString() : "other";
                    if (kind.equals("sounds.json")) kind = "sounds";
                    kinds.add(path.getName(0) + "/" + kind);
                }
            }
            return kinds;
        }

        boolean affects(String side) {
            return java.util.stream.Stream.of(added, modified, removed)
                    .flatMap(Set::stream).anyMatch(path -> path.startsWith(side));
        }
    }

    private final Path target;
    private Map<Path, String> previous;

    ResourceSync(Path target) throws IOException {
        this.target = target;
        previous = inventory(target);
    }

    private static Map<Path, String> inventory(Path base) throws IOException {
        Map<Path, String> files = new HashMap<>();
        byte[] buffer = new byte[16384];
        for (String side : List.of("assets", "data")) {
            Path dir = base.resolve(side);
            if (!Files.isDirectory(dir)) continue;
            try (var paths = Files.walk(dir)) {
                for (Path file : paths.filter(Files::isRegularFile).toList()) {
                    try (var input = Files.newInputStream(file)) {
                        MessageDigest digest = MessageDigest.getInstance("SHA-256");
                        for (int n; (n = input.read(buffer)) >= 0;) digest.update(buffer, 0, n);
                        files.put(base.relativize(file), HexFormat.of().formatHex(digest.digest()));
                    } catch (NoSuchAlgorithmException e) {
                        throw new AssertionError(e);
                    }
                }
            }
        }
        return files;
    }

    Changes publish(Path stage) throws IOException {
        if (!Files.isDirectory(stage.resolve("META-INF"))) throw new IOException("Incomplete stage: " + stage);
        var next = inventory(stage);
        var current = inventory(target);
        var changes = new Changes(new HashSet<>(), new HashSet<>(), new HashSet<>(previous.keySet()));
        changes.removed.removeAll(next.keySet());
        for (var entry : next.entrySet()) {
            Path path = entry.getKey();
            if (!previous.containsKey(path)) changes.added.add(path);
            else if (!entry.getValue().equals(previous.get(path))) changes.modified.add(path);
            if (entry.getValue().equals(current.get(path))) continue;
            Path output = target.resolve(path);
            Files.createDirectories(output.getParent());
            Path temp = Files.createTempFile(output.getParent(), ".live", ".tmp");
            try {
                Files.copy(stage.resolve(path), temp, REPLACE_EXISTING);
                Files.move(temp, output, ATOMIC_MOVE, REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        }
        for (Path path : current.keySet()) {
            if (!next.containsKey(path)) Files.deleteIfExists(target.resolve(path));
        }
        previous = next;
        return changes;
    }
}
