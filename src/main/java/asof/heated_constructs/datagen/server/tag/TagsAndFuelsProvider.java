package asof.heated_constructs.datagen.server.tag;

import asof.heated_constructs.datagen.common.JsonProvider;

import com.google.gson.JsonObject;

import net.minecraft.data.PackOutput;

import java.util.List;

/**
 * Writes item tags, Minecraft mining tool tags and the NeoForge furnace fuel data map.
 */
public final class TagsAndFuelsProvider extends JsonProvider {
    /**
     * @param output shared pack output supplied by the data generator
     */
    public TagsAndFuelsProvider(PackOutput output) {
        super(output, PackOutput.Target.DATA_PACK);
    }

    @Override
    protected void generate() {
        add("heated_constructs", "tags/item/excluded_log_rending", object("values", List.of()));
        add(
                "heated_constructs",
                "tags/item/catalysts",
                object("values", List.of("minecraft:calcite", "minecraft:redstone")));
        add(
                "heated_constructs",
                "tags/item/hotdog_casings",
                object("values", List.of("minecraft:slime_ball", "minecraft:dried_kelp")));
        add(
                "heated_constructs",
                "tags/item/hotdog_fillings",
                object(
                        "values",
                        List.of(
                                "minecraft:porkchop",
                                "minecraft:beef",
                                "minecraft:rotten_flesh",
                                "minecraft:brown_mushroom")));
        add(
                "heated_constructs",
                "tags/item/volcanic_blocks",
                object("values", List.of("minecraft:basalt", "minecraft:smooth_basalt")));
        add(
                "minecraft",
                "tags/block/mineable/pickaxe",
                object(
                        "values",
                        List.of(
                                "heated_constructs:pipeworks",
                                "heated_constructs:pipework_bricks",
                                "heated_constructs:pipework_crate",
                                "heated_constructs:pipeworks_tube",
                                "heated_constructs:scarmetal_heat_cable",
                                "heated_constructs:scarmetal_block",
                                "heated_constructs:scarmetal_structs",
                                "heated_constructs:scarmetal_plating",
                                "heated_constructs:mixer",
                                "heated_constructs:scarmetal_saw",
                                "heated_constructs:blast_alloy_forge",
                                "heated_constructs:coal_generator",
                                "heated_constructs:conveyor_belt",
                                "heated_constructs:shunt_depot",
                                "heated_constructs:scarmetal_bloom_ore",
                                "heated_constructs:fuel_block")));
        add("minecraft", "tags/block/mineable/shovel", object("values", List.of("heated_constructs:fuel_block")));

        JsonObject fuels =
                object(
                        "heated_constructs:burnt_hotdog", object("burn_time", 2000),
                        "heated_constructs:fuel", object("burn_time", 2000),
                        "heated_constructs:fuel_block", object("burn_time", 9000));
        add("neoforge", "data_maps/item/furnace_fuels", object("values", fuels));
    }
}
