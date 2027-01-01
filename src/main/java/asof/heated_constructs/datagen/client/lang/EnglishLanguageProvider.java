package asof.heated_constructs.datagen.client.lang;

import asof.heated_constructs.HeatedConstructs;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public final class EnglishLanguageProvider extends LanguageProvider {

    public EnglishLanguageProvider(PackOutput output) {
        super(output, HeatedConstructs.MOD_ID, "en_us");
    }

    @Override
    protected void addTranslations() {
        addGeneralTranslations();
        addTagTranslations();
        addIntegrationTranslations();
        addJadeTranslations();
        addRecipeTranslations();
        addBlockTranslations();
        addItemTranslations();
        addFluidTranslations();
        addConfigurationTranslations();
    }

    private void addGeneralTranslations() {
        add("heated_constructs.dev.world.button", "Test World");
        add("heated_constructs.dev.world.create", "Create a creative flat world with Heated Constructs test builds.");
        add("heated_constructs.dev.world.load", "Load your test world. Hold Shift to regenerate it.");
        add("heated_constructs.dev.world.reset", "Shift-click to move the current test world to backups and create a fresh one.");
        add("heated_constructs.machine.open", "Shift-right-click with an empty hand to open");
        add("heated_constructs.machine.idle", "Idle");
        add("heated_constructs.machine.fuel", "Fuel");
        add("heated_constructs.machine.grill", "Grill");
        add("heated_constructs.machine.items", "Items");
        add("heated_constructs.machine.input", "Input");


        add("itemGroup.heated_constructs", "Heated Constructs");

        add(
                "heated_constructs.message.blast_alloy_forge.menu_inaccessible_hatch",
                "You can't look inside without opening the door! (Sneak R-Click)");
    }

    private void addTagTranslations() {
        add("tag.item.heated_constructs.volcanic_blocks", "Volcanic Blocks");
        add("tag.item.heated_constructs.excluded_log_rending", "Excluded from Automatic Log Rending");
        add("tag.item.heated_constructs.catalysts", "Smelting Flux Sources");
        add("tag.item.heated_constructs.hotdog_fillings", "Hotdog Fillings");
        add("tag.item.heated_constructs.hotdog_casings", "Hotdog Casings");
    }

    private void addIntegrationTranslations() {
        // EMI
        add("emi.category.heated_constructs.forging", "Blast Alloy Forging");
        add("emi.category.heated_constructs.rending", "Saw Rending");
        add("emi.category.heated_constructs.mixing", "Pipework Mixing");

        // JEI
        add("heated_constructs.jei.chance", "Chance: %s%%");
        add("heated_constructs.jei.yield", "Yield: %sÃ— total input");
        add("heated_constructs.jei.duration", "Mixing time: %s s");
        add("heated_constructs.jei.saw", "Requires heat");
    }

    private void addJadeTranslations() {
        // Configuration
        add("config.jade.plugin_heated_constructs.status", "Heat and Machine Status");
        add("config.jade.plugin_heated_constructs.fluid", "Fluid Network");

        // Heat
        add("heated_constructs.jade.heat", "Heat: %s");
        add("heated_constructs.jade.heat.unheated", "Unheated");
        add("heated_constructs.jade.heat.heated", "Heated");
        add("heated_constructs.jade.heat.smoldering", "Smoldering");
        add("heated_constructs.jade.heat.glowing", "Glowing");
        add("heated_constructs.jade.heat.chilled", "Chilled");
        add("heated_constructs.jade.heat.frozen", "Frozen");

        // Machine status
        add("heated_constructs.jade.network", "Heat network: %s blocks");
        add("heated_constructs.jade.progress", "Progress: %s%%");
        add("heated_constructs.jade.fuel", "Burn time left: %s ticks");

        // Fluid storage
        add("heated_constructs.jade.fluid.mixed", "Mixed fluids");
        add("heated_constructs.jade.fluid.inactive", "No active outlet");
        add("heated_constructs.jade.fluid.still", "No flow");
        add("heated_constructs.jade.fluid.supply", "Network supply: %s b/h");
        add("heated_constructs.jade.fluid.local", "Routed supply: %s b/h");
        add("heated_constructs.jade.fluid.flow", "Flow: %s");
        add("heated_constructs.jade.fluid.size", "Tubes and junctions: %s");
        add("heated_constructs.jade.fluid.north", "North");
        add("heated_constructs.jade.fluid.south", "South");
        add("heated_constructs.jade.fluid.east", "East");
        add("heated_constructs.jade.fluid.west", "West");
        add("heated_constructs.jade.fluid.up", "Up");
        add("heated_constructs.jade.fluid.down", "Down");
        add("heated_constructs.jade.fluid.rate", "%sb/h of %s");
        add("heated_constructs.jade.fluid.offered", "Supply: %sb/h of %s");
        add("heated_constructs.jade.fluid.type", "Fluid: %s");
        add("heated_constructs.jade.fluid.amount", "%s / %s mB");
        add("heated_constructs.jade.fluid.empty", "Fluid: Empty");
        add("heated_constructs.jade.fluid.tank", "Tank %s");
    }

    private void addRecipeTranslations() {
        add("heated_constructs.tooltip.recipe_range_fraction", "Must be between %s%% and %s%% of the mix.");

        add("heated_constructs.tooltip.recipe_min_fraction", "Must be at least %s%% of the mix.");

        add("heated_constructs.tooltip.recipe_max_fraction", "Must be at most %s%% of the mix.");

        add("heated_constructs.tooltip.fluid_threshold", "Requires at least %sb/h.");

        add("heated_constructs.tooltip.fluid_throughput", "Can produce between %sb/h and %sb/h.");

        add("heated_constructs.recipe_verb.alloying", "ALLOY");
        add("heated_constructs.recipe_verb.forging", "FORGE");
        add("heated_constructs.recipe_verb.smelting", "SMELT");
    }

    private void addBlockTranslations() {
        // Machines
        addBlock(
                "mixer",
                "Mixing Apparatus",
                "A pipeworks arrangement that receives fluid from the back, mixes it with items and outputs fluid to the bottom.");

        addBlock(
                "scarmetal_saw",
                "Scarmetal Saw",
                "A heated construct that spins wildly when heated and can be used to refine and polish materials.");

        addBlock(
                "blast_alloy_forge",
                "Blast Alloy Forge",
                "A heated construct that alloys and smelts its contents while closed and heated.");

        addBlock("coal_generator", "Fueled Stove", "A stove that warms adjacent metal.");

        addBlock(
                "conveyor_belt",
                "Conveyor Belt",
                "Right-click to load a stack or use an empty hand to retrieve it. Place facing the direction of travel.");
        addBlock("shunt_depot", "Shunt Depot", "A device that slowly moves items along its top face.");

        // Pipeworks
        addBlock(
                "pipeworks",
                "Pipe Junction",
                "Connects fluid tubes, adjacent junctions and compatible machine ports.");

        addBlock(
                "pipeworks_tube",
                "Pipeworks Tube",
                "A straight tube of pipeworks that shows its contents and is more efficient.");

        addBlock(
                "pipework_bricks",
                "Pipework Bricks",
                "Decorative bricks that have been plated with pipeworks. Nonfunctional as piping.");

        addBlock(
                "pipework_crate",
                "Pipework Crate",
                "Pipeworks that have been packed together for transport and storage.");

        // Scarmetal
        addBlock("scarmetal_block", "Scarmetal Block", "A charred metal that conducts heat extremely well.");

        addBlock(
                "scarmetal_structs",
                "Scarmetal Structs",
                "A lattice structure that conducts heat equally well. Not notably more efficient.");

        addBlock(
                "scarmetal_plating",
                "Scarmetal Plating",
                "A structure that conducts heat exactly as efficiently, despite its different surface appearance.");

        addBlock(
                "scarmetal_heat_cable",
                "Scarmetal Heat Cable",
                "A smaller piece of metal useful for connecting heat systems. Doesn't conduct to its sides.");

        addBlock("scarmetal_bloom_ore", "Scarmetal Bloom Ore", "A metal bloom embedded in artificial basalt.");

        // Materials
        addBlock(
                "hyperductile_glass",
                "Hyperductile Glass",
                "Glass that has been alloyed with gold to produce a flexible transparent material.");

        addBlock(
                "fuel_block",
                "Fuel Block",
                "A significant chunk of fuel. Due to airflow differences, it burns for longer with the same energy output.");

        // Creative machines
        addBlock("nuclear_cheat_heater", "Nuclear Cheat Heater", "Supplies heat without consuming fuel.");

        addBlock("nuclear_cheat_quencher", "Nuclear Cheat Quencher", "Supplies water to connected pipes.");
    }

    private void addItemTranslations() {
        // Food
        addItem("cut_loaf", "Cut Loaf", "A loaf of bread that has been sliced open.");

        addItem("raw_hotdog", "Raw Hotdog", "An inedible tube of meatlike substance.");

        addItem(
                "burnt_hotdog",
                "Burnt Hotdog",
                "Inedible, but flammable. Incredibly similar to the composition of purified fuel.");

        addItem("boiled_hotdog", "Boiled Hotdog", "Edible. Might be more appealing with bread.");

        addItem("passable_hotdog", "Passable Hotdog", "A popular and affordable meal, despite its problems.");

        // Buckets
        addItem("hotdog_water_bucket", "Hotdog Water Bucket", "A bucket of water left over from boiling hotdogs.");

        // Materials
        addItem("fuel", "Fuel", "A purified chunk of energy-dense flammable material.");

        addItem(
                "scarmetal_bloom",
                "Scarmetal Bloom",
                "A chunk of metal bloom. Process with a saw or otherwise to get pure metal.");
    }

    private void addFluidTranslations() {
        add("fluid.heated_constructs.hotdog_water", "Hotdog Water");
    }

    private void addConfigurationTranslations() {
        add("heated_constructs.configuration.title", "Heated Constructs Configuration");

        add("heated_constructs.configuration.excessive_debug_logging", "Excessive Debug Logging");

        add(
                "heated_constructs.configuration.excessive_debug_logging.tooltip",
                "Log detailed network creation diagnostics.");
    }

    private void addBlock(
            String registryName,
            String name,
            String tooltip
    ) {
        add("block." + HeatedConstructs.MOD_ID + "." + registryName, name);
        addTooltip(registryName, tooltip);
    }

    private void addItem(
            String registryName,
            String name,
            String tooltip
    ) {
        add("item." + HeatedConstructs.MOD_ID + "." + registryName, name);
        addTooltip(registryName, tooltip);
    }

    private void addTooltip(
            String registryName,
            String tooltip
    ) {
        add("tooltip." + HeatedConstructs.MOD_ID + "." + registryName, tooltip);
    }
}
