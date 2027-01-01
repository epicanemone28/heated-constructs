package asof.heated_constructs.datagen.common;

import asof.heated_constructs.HeatedConstructs;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Collects JSON files for one pack type and writes them through Minecraft’s
 * data cache. Each output path must be unique within the provider.
 */
public abstract class JsonProvider implements DataProvider {
    private static final Gson GSON = new Gson();
    private final Path root;
    private final Map<Path, JsonObject> files = new LinkedHashMap<>();

    protected JsonProvider(
            PackOutput output,
            PackOutput.Target target
    ) {
        root = output.getOutputFolder(target).toAbsolutePath().normalize();
    }

    /**
     * @param fields alternating string keys and JSON-serializable values
     *
     * @return an object containing the supplied fields
     *
     * @throws IllegalArgumentException if a key occurs twice
     */
    protected static JsonObject object(Object... fields) {
        if (fields.length % 2 != 0) {
            throw new IllegalArgumentException("Expected key/value pairs");
        }
        JsonObject json = new JsonObject();
        for (int i = 0; i < fields.length; i += 2) {
            String key = (String) fields[i];
            if (json.has(key)) {
                throw new IllegalArgumentException("Duplicate field: " + key);
            }
            json.add(key, GSON.toJsonTree(fields[i + 1]));
        }
        return json;
    }

    /**
     * Declares this run’s files through {@link #add(String, JsonObject)}.
     */
    protected abstract void generate();

    /**
     * @param path path within the mod namespace, without the JSON extension
     * @param json content to write
     */
    protected void add(
            String path,
            JsonObject json
    ) {
        add(HeatedConstructs.MOD_ID, path, json);
    }

    /**
     * @param namespace resource owner, including Minecraft or NeoForge for shared data
     * @param path      path relative to the namespace, without the JSON extension
     * @param json      content to write
     *
     * @throws IllegalArgumentException if the path escapes the pack or is already registered
     */
    protected void add(
            String namespace,
            String path,
            JsonObject json
    ) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(namespace, path);
        Path file = root.resolve(id.getNamespace()).resolve(id.getPath() + ".json").normalize();
        if (!file.startsWith(root) || files.putIfAbsent(file, json) != null) {
            throw new IllegalArgumentException("Invalid or duplicate output: " + file);
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        files.clear();
        generate();
        LinkedHashMap<Path, JsonObject> pending = new LinkedHashMap<>(files);
        files.clear();
        return CompletableFuture.allOf(
                pending.entrySet().stream()
                        .map(
                                entry ->
                                        DataProvider.saveStable(
                                                cache, entry.getValue(), entry.getKey()))
                        .toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return HeatedConstructs.MOD_ID + " / " + getClass().getSimpleName();
    }
}
