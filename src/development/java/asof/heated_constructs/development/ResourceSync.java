package asof.heated_constructs.development;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

final class ResourceSync {

    private static final int BUFFER_SIZE = 16384;

    private static final String HASH_ALGORITHM = "SHA-256";

    private static final List<String> RESOURCE_SIDES = List.of(
            "assets",
            "data"
    );

    private final Path target;

    private Map<Path, String> previous;

    record Changes(
            Set<Path> added,
            Set<Path> modified,
            Set<Path> removed
    ) {

        Set<String> categories() {
            Set<String> kinds = new TreeSet<>();

            paths()
                    .map(Changes::category)
                    .forEach(kinds::add);

            return kinds;
        }

        boolean affects(String side) {
            return paths().anyMatch(path -> path.startsWith(side));
        }

        private Stream<Path> paths() {
            return Stream.of(added, modified, removed)
                    .flatMap(Set::stream);
        }

        private static String category(Path path) {
            String kind = path.getNameCount() > 2
                    ? path.getName(2).toString()
                    : "other";

            String category = switch (kind) {
                case "sounds.json" -> "sounds";
                default -> kind;
            };

            return path.getName(0) + "/" + category;
        }
    }

    ResourceSync(Path target) throws IOException {
        this.target = target;

        previous = inventory(target);
    }

    Changes publish(Path stage) throws IOException {
        validateStage(stage);

        Map<Path, String> next = inventory(stage);
        Map<Path, String> current = inventory(target);

        // Reject a stage that unexpectedly loses an entire resource side.
        for (String side : RESOURCE_SIDES) {
            if (previous.keySet().stream().anyMatch(path -> path.startsWith(side))
                    && next.keySet().stream().noneMatch(path -> path.startsWith(side))) {
                throw new IOException("Incomplete stage: missing " + side);
            }
        }

        Changes logical = compare(previous, next);
        Changes repaired = compare(current, next);
        Changes changes = new Changes(
                union(logical.added(), repaired.added()),
                union(logical.modified(), repaired.modified()),
                union(logical.removed(), repaired.removed())
        );

        publishResources(stage, next, current);
        removeObsoleteResources(next, current);

        previous = next;

        return changes;
    }

    private static Set<Path> union(Set<Path> first, Set<Path> second) {
        Set<Path> result = new HashSet<>(first);
        result.addAll(second);
        return result;
    }

    private static void validateStage(Path stage) throws IOException {
        if (!Files.isDirectory(stage.resolve("META-INF"))) {
            throw new IOException("Incomplete stage: " + stage);
        }
    }

    private static Map<Path, String> inventory(Path base) throws IOException {
        Map<Path, String> files = new HashMap<>();

        byte[] buffer = new byte[BUFFER_SIZE];

        for (String side : RESOURCE_SIDES) {
            inventoryDirectory(
                    base,
                    base.resolve(side),
                    files,
                    buffer
            );
        }

        return files;
    }

    private static void inventoryDirectory(
            Path base,
            Path directory,
            Map<Path, String> files,
            byte[] buffer
    ) throws IOException {
        if (!Files.isDirectory(directory)) {
            return;
        }

        try (var paths = Files.walk(directory)) {
            for (Path file : paths.filter(Files::isRegularFile).toList()) {
                files.put(
                        base.relativize(file),
                        hash(file, buffer)
                );
            }
        }
    }

    private static String hash(
            Path file,
            byte[] buffer
    ) throws IOException {
        MessageDigest digest = createDigest();

        try (InputStream input = Files.newInputStream(file)) {
            for (int count; (count = input.read(buffer)) >= 0;) {
                digest.update(buffer, 0, count);
            }
        }

        return HexFormat.of().formatHex(digest.digest());
    }

    private static MessageDigest createDigest() {
        try {
            return MessageDigest.getInstance(HASH_ALGORITHM);
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    private static Changes compare(
            Map<Path, String> previous,
            Map<Path, String> next
    ) {
        Set<Path> added = new HashSet<>(next.keySet());
        Set<Path> removed = new HashSet<>(previous.keySet());
        Set<Path> modified = new HashSet<>();

        added.removeAll(previous.keySet());
        removed.removeAll(next.keySet());

        next.forEach((path, hash) -> {
            if (isModified(previous, path, hash)) {
                modified.add(path);
            }
        });

        return new Changes(added, modified, removed);
    }

    private static boolean isModified(
            Map<Path, String> previous,
            Path path,
            String hash
    ) {
        return previous.containsKey(path)
                && !Objects.equals(previous.get(path), hash);
    }

    private void publishResources(
            Path stage,
            Map<Path, String> next,
            Map<Path, String> current
    ) throws IOException {
        for (var entry : next.entrySet()) {
            Path path = entry.getKey();

            if (Objects.equals(entry.getValue(), current.get(path))) {
                continue;
            }

            publishFile(
                    stage.resolve(path),
                    target.resolve(path)
            );
        }
    }

    private static void publishFile(
            Path source,
            Path output
    ) throws IOException {
        Path directory = output.getParent();

        Files.createDirectories(directory);

        Path temporary = Files.createTempFile(
                directory,
                ".live",
                ".tmp"
        );

        try {
            Files.copy(
                    source,
                    temporary,
                    REPLACE_EXISTING
            );

            Files.move(
                    temporary,
                    output,
                    ATOMIC_MOVE,
                    REPLACE_EXISTING
            );
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private void removeObsoleteResources(
            Map<Path, String> next,
            Map<Path, String> current
    ) throws IOException {
        Set<Path> obsolete = new HashSet<>(current.keySet());

        obsolete.removeAll(next.keySet());

        for (Path path : obsolete) {
            Files.deleteIfExists(target.resolve(path));
        }
    }
}