package asof.heated_constructs.datagen.client.model;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.datagen.common.JsonProvider;

import com.google.gson.JsonObject;

import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.List;

/**
 * Builds blockstates and reusable block models. Composite models refer to the
 * hand-authored geometry in the main resource pack.
 */
public final class BlockAssetsProvider extends JsonProvider {
    private static final String BLOCK = "heated_constructs:block/";
    private static final String HEATED = BLOCK + "heated/";
    private final ExistingFileHelper files;

    /**
     * @param output shared pack output supplied by the data generator
     * @param files  tracks generated block parents for item model validation
     */
    public BlockAssetsProvider(
            PackOutput output,
            ExistingFileHelper files
    ) {
        super(output, PackOutput.Target.RESOURCE_PACK);
        this.files = files;
    }

    private static String tubeSuffix(
            boolean low,
            boolean high
    ) {
        if (low && high) {
            return "_both";
        }
        if (low) {
            return "_right";
        }
        return high ? "_left" : "";
    }

    private static JsonObject model(String name) {
        return object("model", BLOCK + name);
    }

    private static JsonObject rotated(
            String name,
            int angle
    ) {
        return object("model", BLOCK + name, "y", angle);
    }

    private static JsonObject facing(String name) {
        return object(
                "facing=north",
                model(name),
                "facing=east",
                rotated(name, 90),
                "facing=south",
                rotated(name, 180),
                "facing=west",
                rotated(name, 270));
    }

    @Override
    protected void add(
            String path,
            JsonObject json
    ) {
        super.add(path, json);
        // Only advertise models this provider actually emits to the item model generator.
        if (path.startsWith("models/")) {
            ResourceLocation id =
                    ResourceLocation.fromNamespaceAndPath(
                            HeatedConstructs.MOD_ID, path.substring("models/".length()));
            files.trackGenerated(id, PackType.CLIENT_RESOURCES, ".json", "models");
        }
    }

    @Override
    protected void generate() {
        for (String name :
                List.of(
                        "fuel_block",
                        "hyperductile_glass",
                        "nuclear_cheat_heater",
                        "nuclear_cheat_quencher",
                        "pipework_bricks",
                        "pipework_crate",
                        "scarmetal_block",
                        "scarmetal_bloom_ore",
                        "scarmetal_plating",
                        "scarmetal_structs")) {
            state(name, object("", model(name)));
        }
        junction();
        tubes();
        state(
                "scarmetal_heat_cable",
                object(
                        "axis=x",
                        rotated("scarmetal_heat_cable", 90),
                        "axis=y",
                        model("scarmetal_heat_cable_vertical"),
                        "axis=z",
                        model("scarmetal_heat_cable")));
        state("coal_generator", object("lit=false", model("coal_generator"), "lit=true", model("coal_generator_on")));
        state("mixer", facing("mixer"));
        state("scarmetal_saw", facing("scarmetal_saw"));
        // TODO: Replace the placeholder conveyor_belt*.json models with finished straight, bend and
        // merge models.
        // TODO: Replace conveyor_top.png, conveyor_side.png and conveyor_end.png with final belt
        // textures.
        var belts = new JsonObject();
        List<String> directions = List.of("north", "east", "south", "west");
        List<String> models = List.of("", "_left", "_right", "_tee", "", "_merge_left", "_merge_right", "_cross");
        for (int mask = 0; mask < models.size(); mask++) {
            for (int i = 0; i < directions.size(); i++) {
                belts.add(
                        "facing=" + directions.get(i) + ",inputs=" + mask,
                        rotated("conveyor_belt" + models.get(mask), i * 90));
            }
        }
        state("conveyor_belt", belts);
        state("shunt_depot", facing("shunt_depot_base"));
        JsonObject forge = new JsonObject();
        for (boolean open : List.of(false, true)) {
            String name = "blast_alloy_forge_" + (open ? "open" : "closed");
            facing(name)
                    .entrySet()
                    .forEach(
                            variant ->
                                    forge.add(
                                            variant.getKey() + ",open=" + open,
                                            variant.getValue()));
            heated(
                    name,
                    "templates/facing_block",
                    object(
                            "top",
                            HEATED + "scarmetal_vents",
                            "front",
                            HEATED + name,
                            "sides",
                            HEATED + "scarmetal_block"));
        }
        state("blast_alloy_forge", forge);

        for (String name :
                List.of(
                        "fuel_block",
                        "hyperductile_glass",
                        "nuclear_cheat_heater",
                        "pipework_bricks",
                        "pipework_crate")) {
            cube(name, false);
        }
        for (String name :
                List.of(
                        "scarmetal_block",
                        "scarmetal_bloom_ore",
                        "scarmetal_plating",
                        "scarmetal_structs")) {
            cube(name, true);
        }
        for (String name : List.of("coal_generator", "coal_generator_on")) {
            bottomTop(name, BLOCK + name, BLOCK + "coal_generator_top", BLOCK + "coal_generator_top");
        }
        bottomTop(
                "nuclear_cheat_quencher",
                BLOCK + "nuclear_cheat_quencher_side",
                "minecraft:block/basalt_top",
                BLOCK + "nuclear_cheat_quencher");

        {
            String name = "mixer";
            JsonObject children =
                    object(
                            "base",
                            object("parent", BLOCK + name + "_base"),
                            "glass",
                            object("parent", BLOCK + name + "_glass"));
            add(
                    "models/block/" + name,
                    object(
                            "parent",
                            BLOCK + name + "_base",
                            "loader",
                            "neoforge:composite",
                            "children",
                            children));
        }
        JsonObject cable =
                object(
                        "particle",
                        "#side",
                        "end",
                        HEATED + "scarmetal_block",
                        "side",
                        HEATED + "scarmetal_heat_cable");
        heated("scarmetal_heat_cable", "templates/tube_horizontal", cable);
        heated("scarmetal_heat_cable_vertical", "templates/tube_vertical", cable);
        heated(
                "scarmetal_saw",
                "depot",
                object(
                        "side",
                        HEATED + "depot_side",
                        "bottom",
                        HEATED + "scarmetal_block",
                        "top",
                        HEATED + "saw_depot_top"));
    }

    private void junction() {
        state("pipeworks", object("", model("pipeworks")));
        var elements = new com.google.gson.JsonArray();
        var faces = new JsonObject();
        for (String face : List.of("north", "east", "south", "west", "up", "down")) {
            faces.add(face, object("texture", "#particle", "cullface", face));
        }
        elements.add(object("from", List.of(0, 0, 0), "to", List.of(16, 16, 16), "faces", faces));

        // Close the three recessed surfaces behind each transparent texture corner.
        JsonObject inset = object("texture", "#trim", "uv", List.of(2, 2, 4, 4));
        for (int x : List.of(0, 14)) {
            for (int y : List.of(0, 14)) {
                for (int z : List.of(0, 14)) {
                    elements.add(
                            object(
                                    "from",
                                    List.of(x == 0 ? 2 : 12, y, z),
                                    "to",
                                    List.of(x == 0 ? 4 : 14, y + 2, z + 2),
                                    "faces",
                                    object(x == 0 ? "west" : "east", inset)));
                    elements.add(
                            object(
                                    "from",
                                    List.of(x, y == 0 ? 2 : 12, z),
                                    "to",
                                    List.of(x + 2, y == 0 ? 4 : 14, z + 2),
                                    "faces",
                                    object(y == 0 ? "down" : "up", inset)));
                    elements.add(
                            object(
                                    "from",
                                    List.of(x, y, z == 0 ? 2 : 12),
                                    "to",
                                    List.of(x + 2, y + 2, z == 0 ? 4 : 14),
                                    "faces",
                                    object(z == 0 ? "north" : "south", inset)));
                }
            }
        }
        add(
                "models/block/pipeworks",
                object(
                        "parent",
                        "minecraft:block/block",
                        "render_type",
                        "minecraft:cutout",
                        "textures",
                        object("particle", BLOCK + "junction", "trim", BLOCK + "pipeworks_merged"),
                        "elements",
                        elements));
    }

    private void tubes() {
        var variants = new JsonObject();
        for (boolean negative : List.of(false, true)) {
            for (boolean positive : List.of(false, true)) {
                String key = ",negative=" + negative + ",positive=" + positive;
                String suffix = tubeSuffix(negative, positive);
                String horizontal = "pipeworks_tube" + suffix;
                variants.add("axis=x" + key, rotated("pipeworks_tube" + tubeSuffix(positive, negative), 90));
                variants.add("axis=z" + key, model(horizontal));
                variants.add("axis=y" + key, model("pipeworks_tube_vertical" + suffix));
                for (String parent : List.of("pipeworks_tube", "pipeworks_tube_vertical")) {
                    // Opposite faces read U in opposite directions. The left asset changes the
                    // high-U end.
                    JsonObject textures =
                            object(
                                    "side",
                                    BLOCK + "pipework_tube" + suffix,
                                    "reverse",
                                    BLOCK + "pipework_tube" + tubeSuffix(positive, negative));
                    JsonObject children =
                            object(
                                    "base",
                                    object(
                                            "parent",
                                            BLOCK + parent + "_base",
                                            "textures",
                                            textures),
                                    "glass",
                                    object("parent", BLOCK + parent + "_glass"));
                    add(
                            "models/block/" + parent + suffix,
                            object(
                                    "parent",
                                    BLOCK + parent + "_base",
                                    "loader",
                                    "neoforge:composite",
                                    "children",
                                    children));
                }
            }
        }
        state("pipeworks_tube", variants);
    }

    private void cube(
            String name,
            boolean heated
    ) {
        JsonObject cube =
                object(
                        "parent",
                        "minecraft:block/cube_all",
                        "textures",
                        object("all", (heated ? HEATED : BLOCK) + name));
        if (heated) {
            cube.addProperty("loader", "heated_constructs:heat_reacting");
        }
        if (name.equals("scarmetal_structs")) {
            cube.addProperty("render_type", "minecraft:cutout");
        }
        if (name.equals("hyperductile_glass")) {
            cube.addProperty("render_type", "minecraft:translucent");
        }
        add("models/block/" + name, cube);
    }

    private void bottomTop(
            String name,
            String side,
            String bottom,
            String top
    ) {
        add(
                "models/block/" + name,
                object(
                        "parent",
                        "minecraft:block/cube_bottom_top",
                        "textures",
                        object("side", side, "bottom", bottom, "top", top)));
    }

    private void heated(
            String name,
            String parent,
            JsonObject textures
    ) {
        add(
                "models/block/" + name,
                object(
                        "loader",
                        "heated_constructs:heat_reacting",
                        "parent",
                        BLOCK + parent,
                        "textures",
                        textures));
    }

    private void state(
            String name,
            JsonObject variants
    ) {
        add("blockstates/" + name, object("variants", variants));
    }
}
