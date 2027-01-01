package asof.heated_constructs.datagen.server.recipe;

import asof.heated_constructs.datagen.common.JsonProvider;

import com.google.gson.JsonObject;

import net.minecraft.data.PackOutput;

import java.util.List;

/**
 * Defines crafting, smelting and machine recipes. Paths are relative to
 * {@code data/heated_constructs/recipe} and determine the saved recipe IDs.
 * Repeated chance rolls stay separate, and a mixer may produce only fluid.
 */
public final class RecipeDataProvider extends JsonProvider {
    /**
     * @param output shared pack output supplied by the data generator
     */
    public RecipeDataProvider(PackOutput output) {
        super(output, PackOutput.Target.DATA_PACK);
    }

    private static JsonObject item(String id) {
        return object("item", id);
    }

    private static JsonObject tag(String id) {
        return object("tag", id);
    }

    private static JsonObject stack(String id) {
        return object("id", id);
    }

    private static JsonObject stack(
            String id,
            int count
    ) {
        return object("id", id, "count", count);
    }

    // Each entry is an independent roll, even when the same item occurs several times.
    private static JsonObject roll(JsonObject stack) {
        return object("item", stack);
    }

    private static JsonObject roll(
            JsonObject stack,
            double chance
    ) {
        return object("item", stack, "chance", chance);
    }

    // Forging uses "ingredients" while rending uses "children".
    private static JsonObject compound(
            String field,
            JsonObject... options
    ) {
        return object("type", "neoforge:compound", field, options);
    }

    private static JsonObject minFraction(
            JsonObject ingredient,
            double fraction
    ) {
        ingredient.addProperty("min_fraction", fraction);
        return ingredient;
    }

    private static JsonObject maxFraction(
            JsonObject ingredient,
            double fraction
    ) {
        ingredient.addProperty("max_fraction", fraction);
        return ingredient;
    }

    @Override
    protected void generate() {
        shapedRecipes();
        shapelessRecipes();
        mixingRecipes();
        rendingRecipes();
        smeltingRecipes();
        forgingRecipes();
    }

    private void shapedRecipes() {
        shaped(
                "crafting/craft_coal_generator",
                stack("heated_constructs:coal_generator", 1),
                List.of("tft", "tft", "tft"),
                object("t", item("minecraft:tuff"), "f", item("heated_constructs:fuel_block")));
        shaped(
                "crafting/craft_forge",
                stack("heated_constructs:blast_alloy_forge", 1),
                List.of("bbb", "bfb", "bbb"),
                object(
                        "f",
                        item("minecraft:blast_furnace"),
                        "b",
                        item("heated_constructs:scarmetal_block")));
        shaped(
                "crafting/craft_heat_cables",
                stack("heated_constructs:scarmetal_heat_cable", 6),
                List.of("bbb"),
                object("b", item("heated_constructs:scarmetal_block")));
        shaped(
                "crafting/craft_mixer",
                stack("heated_constructs:mixer"),
                List.of("pp", "pg", "ph"),
                object(
                        "h",
                        item("minecraft:hopper"),
                        "p",
                        item("heated_constructs:pipeworks"),
                        "g",
                        item("heated_constructs:hyperductile_glass")));
        shaped(
                "crafting/craft_pipeworks_tubes",
                stack("heated_constructs:pipeworks_tube", 6),
                List.of("bbb"),
                object("b", item("heated_constructs:pipeworks")));
        shaped(
                "crafting/deco/craft_pipework_bricks",
                stack("heated_constructs:pipework_bricks", 6),
                List.of("pb", "bp"),
                object("p", item("heated_constructs:pipeworks"), "b", item("minecraft:bricks")));
        shaped(
                "crafting/deco/scarmetal_plating",
                stack("heated_constructs:scarmetal_plating", 4),
                List.of("bb", "bb"),
                object("b", item("heated_constructs:scarmetal_block")));
        shaped(
                "crafting/deco/scarmetal_structs",
                stack("heated_constructs:scarmetal_structs", 4),
                List.of(" c ", "cbc", " c "),
                object(
                        "b",
                        item("heated_constructs:scarmetal_block"),
                        "c",
                        item("heated_constructs:scarmetal_heat_cable")));
        shaped(
                "crafting/resource/compress_burnt_hotdogs",
                stack("heated_constructs:fuel_block", 1),
                List.of("ff", "ff"),
                object("f", item("heated_constructs:burnt_hotdog")));
        shaped(
                "crafting/resource/compress_fuel",
                stack("heated_constructs:fuel_block", 1),
                List.of("ff", "ff"),
                object("f", item("heated_constructs:fuel")));
        shaped(
                "crafting/resource/compress_pipeworks",
                stack("heated_constructs:pipework_crate"),
                List.of("ppp", "ppp", "ppp"),
                object("p", item("heated_constructs:pipeworks")));
        shaped(
                "crafting/resource/decompress_fuel",
                stack("heated_constructs:fuel", 4),
                List.of("m"),
                object("m", item("heated_constructs:fuel_block")));
        shaped(
                "crafting/resource/decompress_pipeworks",
                stack("heated_constructs:pipeworks", 9),
                List.of("m"),
                object("m", item("heated_constructs:pipework_crate")));
        shaped(
                "crafting/resource/tuff",
                stack("minecraft:tuff", 4),
                List.of("cb", "bc"),
                object(
                        "b",
                        tag("heated_constructs:volcanic_blocks"),
                        "c",
                        item("minecraft:cobblestone")));
        shaped(
                "crafting/scarmetal_saw",
                stack("heated_constructs:scarmetal_saw", 1),
                List.of(" b ", "bbb", "tpt"),
                object(
                        "t",
                        item("minecraft:tuff"),
                        "p",
                        item("minecraft:piston"),
                        "b",
                        item("heated_constructs:scarmetal_block")));
    }

    private void shapelessRecipes() {
        shapeless(
                "crafting/scarmetal_bloom",
                stack("heated_constructs:scarmetal_bloom_ore"),
                item("minecraft:raw_copper"),
                item("heated_constructs:fuel"),
                item("minecraft:raw_copper"),
                item("heated_constructs:fuel"),
                item("minecraft:raw_copper"),
                item("heated_constructs:fuel"));
        shapeless(
                "food/assemble_hotdog",
                stack("heated_constructs:passable_hotdog"),
                item("heated_constructs:boiled_hotdog"),
                item("heated_constructs:cut_loaf"));
        shapeless(
                "food/craft_hotdog",
                stack("heated_constructs:raw_hotdog", 2),
                tag("heated_constructs:hotdog_casings"),
                tag("heated_constructs:hotdog_fillings"),
                tag("heated_constructs:hotdog_fillings"));
    }

    private void mixingRecipes() {
        mixing(
                "food/boil_hotdog",
                10,
                100,
                200,
                "minecraft:water",
                "heated_constructs:hotdog_water",
                List.of(item("heated_constructs:raw_hotdog")),
                roll(stack("heated_constructs:boiled_hotdog")));
        mixing(
                "mixing/mix_basalt",
                1,
                1,
                20,
                "minecraft:lava",
                "minecraft:water",
                List.of(item("minecraft:cobblestone")),
                roll(stack("minecraft:basalt")));
        mixing(
                "mixing/mix_bricks",
                10,
                100,
                400,
                "minecraft:water",
                null,
                List.of(
                        object("item", "minecraft:clay_ball", "count", 2),
                        item("minecraft:dirt"),
                        item("minecraft:bone_meal")),
                roll(stack("minecraft:brick", 7), 1),
                roll(stack("minecraft:brick", 2), 0.5));
        mixing(
                "mixing/mix_clay",
                10,
                10,
                1000,
                "minecraft:water",
                null,
                List.of(item("minecraft:sand")),
                roll(stack("minecraft:clay"), 0.8),
                roll(stack("minecraft:redstone"), 0.5),
                roll(stack("minecraft:kelp"), 0.1),
                roll(stack("minecraft:gold_nugget"), 0.01));
        mixing(
                "mixing/water_to_lava",
                1,
                20,
                20000,
                "minecraft:water",
                "minecraft:lava",
                List.of(item("heated_constructs:fuel"), item("minecraft:netherrack")));
    }

    private void rendingRecipes() {
        rending("food/slice_bread", item("minecraft:bread"), roll(stack("heated_constructs:cut_loaf", 1), 0.95));
        rending(
                "rending/oak_log_processing",
                item("minecraft:oak_log"),
                roll(stack("minecraft:oak_planks", 3), 1),
                roll(stack("minecraft:oak_planks", 1), 0.5),
                roll(stack("minecraft:stick", 1), 0.25));
        rending(
                "rending/planks_processing",
                tag("minecraft:planks"),
                roll(stack("minecraft:stick")),
                roll(stack("minecraft:stick"), 0.5),
                roll(stack("minecraft:stick"), 0.25));
        rending(
                "rending/rend_basalt",
                tag("heated_constructs:volcanic_blocks"),
                roll(stack("minecraft:tuff", 1), 1),
                roll(stack("minecraft:tuff", 1), 0.5),
                roll(stack("minecraft:cobblestone", 1), 0.25),
                roll(stack("minecraft:iron_nugget", 1), 0.25),
                roll(stack("minecraft:iron_nugget", 1), 0.1));
        rending(
                "rending/rend_bloom",
                item("heated_constructs:scarmetal_bloom"),
                roll(stack("heated_constructs:scarmetal_block", 1), 1),
                roll(stack("heated_constructs:scarmetal_block", 1), 0.5),
                roll(stack("minecraft:raw_copper", 1), 0.25),
                roll(stack("minecraft:iron_nugget", 2), 0.5),
                roll(stack("minecraft:iron_nugget", 1), 0.25));
        rending(
                "rending/rend_bloom_ore",
                item("heated_constructs:scarmetal_bloom_ore"),
                roll(stack("heated_constructs:scarmetal_bloom", 2), 1),
                roll(stack("heated_constructs:scarmetal_bloom", 1), 0.5),
                roll(stack("minecraft:iron_nugget", 2), 0.5),
                roll(stack("minecraft:basalt", 1), 1),
                roll(stack("minecraft:basalt", 2), 0.5));
        rending(
                "rending/rend_fuel",
                compound("children", item("minecraft:coal"), item("minecraft:charcoal")),
                roll(stack("heated_constructs:fuel")),
                roll(stack("heated_constructs:fuel"), 0.5),
                roll(stack("minecraft:black_dye"), 0.25));
        rending(
                "rending/rend_gold_ore",
                item("minecraft:raw_gold"),
                roll(stack("minecraft:gold_nugget", 9)),
                roll(stack("minecraft:gold_nugget", 6), 0.5));
        rending(
                "rending/rend_iron_ore",
                item("minecraft:raw_iron"),
                roll(stack("minecraft:iron_nugget", 9)),
                roll(stack("minecraft:iron_nugget", 3), 0.5));
        rending(
                "rending/rend_melon",
                item("minecraft:melon"),
                roll(stack("minecraft:red_dye", 1), 0.5),
                roll(stack("minecraft:melon_seeds", 1), 1));
        rending(
                "rending/rend_pipeworks",
                item("heated_constructs:pipeworks"),
                roll(stack("heated_constructs:pipeworks_tube", 4)));
        rending(
                "rending/rend_pumpkin",
                item("minecraft:pumpkin"),
                roll(stack("minecraft:orange_dye", 1), 0.75),
                roll(stack("minecraft:pumpkin_seeds", 3), 0.5));
        rending(
                "rending/rend_scarmetal_block",
                item("heated_constructs:scarmetal_block"),
                roll(stack("heated_constructs:scarmetal_heat_cable", 4)));
        rending(
                "rending/rend_tuff",
                item("minecraft:tuff"),
                roll(stack("minecraft:cobblestone", 1), 1),
                roll(stack("minecraft:cobblestone", 1), 0.5),
                roll(stack("minecraft:magma_block", 1), 0.05));
        rending("rending/sticks_processing", item("minecraft:stick"), roll(stack("minecraft:sand"), 0.1));
    }

    private void smeltingRecipes() {
        smelting("food/smelt_hotdog", item("heated_constructs:raw_hotdog"), stack("heated_constructs:burnt_hotdog"));
        smelting("smelt_bloom", item("heated_constructs:scarmetal_bloom"), stack("heated_constructs:scarmetal_block"));
    }

    private void forgingRecipes() {
        forging(
                "forge/alloy_hyperductile_glass",
                stack("heated_constructs:hyperductile_glass"),
                stack("minecraft:sand"),
                1,
                minFraction(
                        compound(
                                "ingredients",
                                item("minecraft:raw_gold"),
                                item("minecraft:gold_ingot")),
                        0.1),
                compound("ingredients", item("minecraft:sand"), tag("c:glass_blocks/cheap")));
        forging(
                "forge/alloy_netherite",
                stack("minecraft:netherite_ingot"),
                stack("minecraft:gravel"),
                0.3,
                minFraction(item("minecraft:netherite_scrap"), 0.45),
                compound("ingredients", item("minecraft:raw_gold"), item("minecraft:gold_ingot")));
        forging(
                "forge/alloy_pipeworks",
                stack("heated_constructs:pipeworks"),
                stack("minecraft:sand"),
                0.35,
                minFraction(
                        compound(
                                "ingredients",
                                item("minecraft:raw_gold"),
                                item("minecraft:gold_ingot")),
                        0.4),
                minFraction(item("heated_constructs:hyperductile_glass"), 0.4));
        forging(
                "forge/alloy_pumpkin_pie",
                stack("minecraft:pumpkin_pie"),
                stack("minecraft:gravel"),
                0.5,
                item("minecraft:sugar"),
                item("minecraft:egg"),
                item("minecraft:pumpkin"));
        forging(
                "forge/alloy_scarmetal",
                stack("heated_constructs:scarmetal_bloom_ore"),
                stack("minecraft:sand"),
                1,
                compound(
                        "ingredients",
                        item("minecraft:raw_copper"),
                        item("minecraft:copper_ingot")),
                minFraction(item("heated_constructs:fuel"), 0.4));
        forging(
                "forge/alloy_scarmetal_catalyzed",
                stack("heated_constructs:scarmetal_bloom_ore"),
                stack("minecraft:sand"),
                1,
                compound(
                        "ingredients",
                        item("minecraft:raw_copper"),
                        item("minecraft:copper_ingot")),
                minFraction(item("heated_constructs:fuel"), 0.2),
                maxFraction(tag("heated_constructs:catalysts"), 0.6));
        forging(
                "forge/raw_copper",
                stack("minecraft:copper_ingot"),
                stack("minecraft:gravel"),
                null,
                item("minecraft:raw_copper"));
        forging(
                "forge/raw_copper_catalyzed",
                stack("minecraft:copper_ingot"),
                stack("minecraft:sand"),
                null,
                item("minecraft:raw_copper"),
                maxFraction(tag("heated_constructs:catalysts"), 0.6));
        forging(
                "forge/raw_iron",
                stack("minecraft:iron_ingot"),
                stack("minecraft:gravel"),
                null,
                item("minecraft:raw_iron"));
        forging(
                "forge/raw_iron_catalyzed",
                stack("minecraft:iron_ingot"),
                stack("minecraft:sand"),
                null,
                item("minecraft:raw_iron"),
                maxFraction(tag("heated_constructs:catalysts"), 0.4));
    }

    // Keep the original IDs and optional fields without adding unlock advancements.
    private void shaped(
            String path,
            JsonObject result,
            List<String> pattern,
            JsonObject key
    ) {
        add(
                "recipe/" + path,
                object(
                        "type",
                        "minecraft:crafting_shaped",
                        "category",
                        "building",
                        "pattern",
                        pattern,
                        "key",
                        key,
                        "result",
                        result));
    }

    private void shapeless(
            String path,
            JsonObject result,
            JsonObject... ingredients
    ) {
        add(
                "recipe/" + path,
                object(
                        "type",
                        "minecraft:crafting_shapeless",
                        "category",
                        "misc",
                        "ingredients",
                        ingredients,
                        "result",
                        result));
    }

    private void smelting(
            String path,
            JsonObject ingredient,
            JsonObject result
    ) {
        add(
                "recipe/" + path,
                object(
                        "type",
                        "minecraft:smelting",
                        "category",
                        "misc",
                        "ingredient",
                        ingredient,
                        "result",
                        result));
    }

    private void forging(
            String path,
            JsonObject result,
            JsonObject waste,
            Number multiplier,
            JsonObject... ingredients
    ) {
        JsonObject recipe =
                object(
                        "type",
                        "heated_constructs:forging",
                        "ingredients",
                        ingredients,
                        "result",
                        result,
                        "waste",
                        waste);
        if (multiplier != null) {
            recipe.addProperty("output_mult", multiplier);
        }
        add("recipe/" + path, recipe);
    }

    private void mixing(
            String path,
            int minFlow,
            int maxFlow,
            int duration,
            String input,
            String output,
            List<JsonObject> ingredients,
            JsonObject... results
    ) {
        JsonObject recipe =
                object(
                        "type",
                        "heated_constructs:mixing",
                        "minimum_flow",
                        minFlow,
                        "maximum_flow",
                        maxFlow,
                        "duration",
                        duration,
                        "input_fluid",
                        input,
                        "ingredients",
                        ingredients,
                        "results",
                        results);
        if (output != null) {
            recipe.addProperty("output_fluid", output);
        }
        add("recipe/" + path, recipe);
    }

    private void rending(
            String path,
            JsonObject ingredient,
            JsonObject... results
    ) {
        add(
                "recipe/" + path,
                object(
                        "type",
                        "heated_constructs:rending",
                        "ingredient",
                        ingredient,
                        "results",
                        results));
    }
}
