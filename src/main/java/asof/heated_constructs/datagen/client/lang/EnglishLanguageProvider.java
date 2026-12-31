package asof.heated_constructs.datagen.client.lang;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

import static asof.heated_constructs.HeatedConstructs.MOD_ID;

/**
 * Provides English names, tooltips and messages for the mod and its integrations.
 */
public final class EnglishLanguageProvider extends LanguageProvider {
    /**
     * @param output shared pack output supplied by the data generator
     */
    public EnglishLanguageProvider(PackOutput output) {
        super(output, MOD_ID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add("heated_constructs.message.blast_alloy_forge.menu_inaccessible_hatch", "You can't look inside without opening the door! (Sneak R-Click)");
        add("tag.item.heated_constructs.volcanic_blocks", "Volcanic Blocks");
        add("tag.item.heated_constructs.excluded_log_rending", "Excluded from Automatic Log Rending");
        add("tag.item.heated_constructs.catalysts", "Smelting Flux Sources");
        add("tag.item.heated_constructs.hotdog_fillings", "Hotdog Fillings");
        add("tag.item.heated_constructs.hotdog_casings", "Hotdog Casings");
        add("emi.category.heated_constructs.forging", "Blast Alloy Forging");
        add("emi.category.heated_constructs.rending", "Saw Rending");
        add("emi.category.heated_constructs.mixing", "Pipework Mixing");
        add("itemGroup.heated_constructs", "Heated Constructs");
        add("heated_constructs.jei.chance", "Chance: %s%%");
        add("heated_constructs.jei.yield", "Yield: %s× total input");
        add("heated_constructs.jei.duration", "Mixing time: %s s");
        add("heated_constructs.jei.saw", "Requires heat");
        add("config.jade.plugin_heated_constructs.status", "Heat and machine status");
        add("heated_constructs.jade.heat", "Heat: %s");
        add("heated_constructs.jade.heat.unheated", "Unheated");
        add("heated_constructs.jade.heat.heated", "Heated");
        add("heated_constructs.jade.heat.smoldering", "Smoldering");
        add("heated_constructs.jade.heat.glowing", "Glowing");
        add("heated_constructs.jade.heat.chilled", "Chilled");
        add("heated_constructs.jade.heat.frozen", "Frozen");
        add("heated_constructs.jade.network", "Heat network: %s blocks");
        add("heated_constructs.jade.progress", "Progress: %s%%");
        add("heated_constructs.jade.fuel", "Burn time left: %s ticks");
        add("heated_constructs.tooltip.recipe_range_fraction", "Must be between %s%% and %s%% of the mix.");
        add("heated_constructs.tooltip.recipe_min_fraction", "Must be at least %s%% of the mix.");
        add("heated_constructs.tooltip.recipe_max_fraction", "Must be at most %s%% of the mix.");
        add("heated_constructs.tooltip.fluid_threshold", "Requires at least %sb/h.");
        add("heated_constructs.tooltip.fluid_throughput", "Can produce between %sb/h and %sb/h.");
        add("block.heated_constructs.mixer", "Mixing Apparatus");
        add("tooltip.heated_constructs.mixer", "Pipeworks arrangement that recieves a fluid from the back, mixes it with items and outputs a fluid to the bottom.");
        add("block.heated_constructs.scarmetal_saw", "Scarmetal Saw");
        add("tooltip.heated_constructs.scarmetal_saw", "Heated construct that spins wildly when heated, can be used to refine and polish materials.");
        add("block.heated_constructs.blast_alloy_forge", "Blast Alloy Forge");
        add("tooltip.heated_constructs.blast_alloy_forge", "Heated construct that alloys and smelts its contents while closed and heated.");
        add("block.heated_constructs.coal_generator", "Fueled Stove");
        add("tooltip.heated_constructs.coal_generator", "A stove that warms adjacent metal.");
        add("block.heated_constructs.shunt_depot", "Shunt Depot");
        add("tooltip.heated_constructs.shunt_depot", "A device that slowly moves items along its top face.");
        add("block.heated_constructs.hyperductile_glass", "Hyperductile Glass");
        add("tooltip.heated_constructs.hyperductile_glass", "Glass that has been alloyed with gold to produce a flexible transparent material.");
        add("block.heated_constructs.pipeworks", "Pipeworks");
        add("tooltip.heated_constructs.pipeworks", "A porous structure that insulates and conducts liquid.");
        add("block.heated_constructs.pipework_bricks", "Pipework Bricks");
        add("tooltip.heated_constructs.pipework_bricks", "Decorative bricks that have been plated with pipeworks. Nonfunctional as piping.");
        add("block.heated_constructs.pipework_crate", "Pipework Crate");
        add("tooltip.heated_constructs.pipework_crate", "Pipeworks that have been packed together for transport and storage.");
        add("block.heated_constructs.pipeworks_tube", "Pipeworks Tube");
        add("tooltip.heated_constructs.pipeworks_tube", "A straight tube of pipeworks, it shows its contents and is more efficient.");
        add("block.heated_constructs.scarmetal_block", "Scarmetal Block");
        add("tooltip.heated_constructs.scarmetal_block", "A charred metal that conducts heat extremely well.");
        add("block.heated_constructs.scarmetal_structs", "Scarmetal Structs");
        add("tooltip.heated_constructs.scarmetal_structs", "A lattice structure that conducts heat equally well. not notably more efficient.");
        add("block.heated_constructs.scarmetal_plating", "Scarmetal Plating");
        add("tooltip.heated_constructs.scarmetal_plating", "A structure that conducts heat exactly as efficiently, despite different surface appearance.");
        add("block.heated_constructs.scarmetal_heat_cable", "Scarmetal Heat Cable");
        add("tooltip.heated_constructs.scarmetal_heat_cable", "A smaller piece of metal useful for connecting heat systems. Doesn't conduct to its sides.");
        add("item.heated_constructs.cut_loaf", "Cut Loaf");
        add("tooltip.heated_constructs.cut_loaf", "A loaf of bread that has been sliced open.");
        add("item.heated_constructs.raw_hotdog", "Raw Hotdog");
        add("tooltip.heated_constructs.raw_hotdog", "Inedible tube of meatlike substance.");
        add("item.heated_constructs.burnt_hotdog", "Burnt Hotdog");
        add("tooltip.heated_constructs.burnt_hotdog", "Inedible, but flammable. Incredibly similar to the composition of purified fuel.");
        add("item.heated_constructs.boiled_hotdog", "Boiled Hotdog");
        add("tooltip.heated_constructs.boiled_hotdog", "Edible. Might be more appealing with bread.");
        add("item.heated_constructs.passable_hotdog", "Passable Hotdog");
        add("tooltip.heated_constructs.passable_hotdog", "A popular and affordable meal, despite its problems.");
        add("fluid.heated_constructs.hotdog_water", "Hotdog Water");
        add("item.heated_constructs.hotdog_water_bucket", "Hotdog Water Bucket");
        add("tooltip.heated_constructs.hotdog_water_bucket", "A bucket of water left over from boiling hotdogs.");
        add("block.heated_constructs.nuclear_cheat_heater", "Nuclear Cheat Heater");
        add("tooltip.heated_constructs.nuclear_cheat_heater", "Supplies heat without consuming fuel.");
        add("block.heated_constructs.nuclear_cheat_quencher", "Nuclear Cheat Quencher");
        add("tooltip.heated_constructs.nuclear_cheat_quencher", "Supplies water to connected pipes.");
        add("heated_constructs.configuration.title", "Heated Constructs Configuration");
        add("heated_constructs.configuration.excessive_debug_logging", "Excessive Debug Logging");
        add("heated_constructs.configuration.excessive_debug_logging.tooltip", "Log detailed network creation diagnostics.");
        add("item.heated_constructs.fuel", "Fuel");
        add("tooltip.heated_constructs.fuel", "A purified chunk of energy-dense flammable material.");
        add("block.heated_constructs.fuel_block", "Fuel Block");
        add("tooltip.heated_constructs.fuel_block", "A significant chunk of fuel. Due to airflow differences, burns for longer with the same energy output.");
        add("block.heated_constructs.scarmetal_bloom_ore", "Scarmetal Bloom Ore");
        add("tooltip.heated_constructs.scarmetal_bloom_ore", "A metal bloom, embedded in artificial basalt.");
        add("item.heated_constructs.scarmetal_bloom", "Scarmetal Bloom");
        add("tooltip.heated_constructs.scarmetal_bloom", "A chunk of metal bloom. process with a saw or otherwise to get pure metal.");
        add("heated_constructs.recipe_verb.alloying", "ALLOY");
        add("heated_constructs.recipe_verb.forging", "FORGE");
        add("heated_constructs.recipe_verb.smelting", "SMELT");
    }
}
