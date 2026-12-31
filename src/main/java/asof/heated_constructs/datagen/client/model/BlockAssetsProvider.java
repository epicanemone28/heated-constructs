package asof.heated_constructs.datagen.client.model;

import asof.heated_constructs.datagen.common.JsonProvider;
import com.google.gson.JsonObject;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.List;

import static asof.heated_constructs.HeatedConstructs.MOD_ID;

/**
 * Builds blockstates and reusable block models. Composite models refer to the
 * hand-authored geometry in the main resource pack.
 */
public final class BlockAssetsProvider extends JsonProvider {
    private final ExistingFileHelper files;

    /**
     * @param output shared pack output supplied by the data generator
     * @param files tracks generated block parents for item model validation
     */
    public BlockAssetsProvider(PackOutput output, ExistingFileHelper files) {
        super(output, PackOutput.Target.RESOURCE_PACK);
        this.files = files;
    }

    @Override
    protected void add(String path, JsonObject json) {
        super.add(path, json);
        // Only advertise models this provider actually emits to the item model generator.
        if (path.startsWith("models/")) {
            var id = ResourceLocation.fromNamespaceAndPath(MOD_ID, path.substring("models/".length()));
            files.trackGenerated(id, PackType.CLIENT_RESOURCES, ".json", "models");
        }
    }

    @Override
    protected void generate() {
        for (String name : List.of("fuel_block", "hyperductile_glass", "nuclear_cheat_heater",
                "nuclear_cheat_quencher", "pipework_bricks", "pipework_crate", "pipeworks",
                "scarmetal_block", "scarmetal_bloom_ore", "scarmetal_plating", "scarmetal_structs")) {
            state(name, object("", model(name)));
        }
        for (String name : List.of("pipeworks_tube", "scarmetal_heat_cable")) {
            state(name, object("axis=x", rotated(name, 90), "axis=y", model(name + "_vertical"),
                    "axis=z", model(name)));
        }
        state("coal_generator", object("lit=false", model("coal_generator"), "lit=true", model("coal_generator_on")));
        state("mixer", facing("mixer"));
        state("scarmetal_saw", facing("scarmetal_saw"));
        state("shunt_depot", facing("shunt_depot_base"));
        JsonObject forge = new JsonObject();
        for (boolean open : List.of(false, true)) {
            String name = "blast_alloy_forge_" + (open ? "open" : "closed");
            facing(name).entrySet().forEach(e -> forge.add(e.getKey() + ",open=" + open, e.getValue()));
            heated(name, "templates/facing_block", object("top", HEATED + "scarmetal_vents",
                    "front", HEATED + name, "sides", HEATED + "scarmetal_block"));
        }
        state("blast_alloy_forge", forge);

        for (String name : List.of("fuel_block", "hyperductile_glass", "nuclear_cheat_heater",
                "pipework_bricks", "pipework_crate", "pipeworks")) {
            cube(name, false);
        }
        for (String name : List.of("scarmetal_block", "scarmetal_bloom_ore", "scarmetal_plating", "scarmetal_structs")) {
            cube(name, true);
        }
        for (String name : List.of("coal_generator", "coal_generator_on")) {
            bottomTop(name, BLOCK + name, BLOCK + "coal_generator_top", BLOCK + "coal_generator_top");
        }
        bottomTop("nuclear_cheat_quencher", BLOCK + "nuclear_cheat_quencher_side",
                "minecraft:block/basalt_top", BLOCK + "nuclear_cheat_quencher");

        for (String name : List.of("mixer", "pipeworks_tube", "pipeworks_tube_vertical")) {
            JsonObject children = object("base", object("parent", BLOCK + name + "_base"),
                    "glass", object("parent", BLOCK + name + "_glass"));
            add("models/block/" + name, object("parent", BLOCK + name + "_base",
                    "loader", "neoforge:composite", "children", children));
        }
        JsonObject cable = object("particle", "#side", "end", HEATED + "scarmetal_block",
                "side", HEATED + "scarmetal_heat_cable");
        heated("scarmetal_heat_cable", "templates/tube_horizontal", cable);
        heated("scarmetal_heat_cable_vertical", "templates/tube_vertical", cable);
        heated("scarmetal_saw", "depot", object("side", HEATED + "depot_side",
                "bottom", HEATED + "scarmetal_block", "top", HEATED + "saw_depot_top"));
    }

    private static final String BLOCK = "heated_constructs:block/";
    private static final String HEATED = BLOCK + "heated/";

    private void cube(String name, boolean heated) {
        JsonObject cube = object("parent", "minecraft:block/cube_all",
                "textures", object("all", (heated ? HEATED : BLOCK) + name));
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

    private void bottomTop(String name, String side, String bottom, String top) {
        add("models/block/" + name, object("parent", "minecraft:block/cube_bottom_top",
                "textures", object("side", side, "bottom", bottom, "top", top)));
    }

    private void heated(String name, String parent, JsonObject textures) {
        add("models/block/" + name, object("loader", "heated_constructs:heat_reacting",
                "parent", BLOCK + parent, "textures", textures));
    }

    private void state(String name, JsonObject variants) {
        add("blockstates/" + name, object("variants", variants));
    }

    private static JsonObject model(String name) {
        return object("model", BLOCK + name);
    }

    private static JsonObject rotated(String name, int angle) {
        return object("model", BLOCK + name, "y", angle);
    }

    private static JsonObject facing(String name) {
        return object("facing=north", model(name), "facing=east", rotated(name, 90),
                "facing=south", rotated(name, 180), "facing=west", rotated(name, 270));
    }
}
