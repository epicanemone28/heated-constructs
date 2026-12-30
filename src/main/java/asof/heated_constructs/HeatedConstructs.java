package asof.heated_constructs;

import asof.heated_constructs.config.HeatedConstructsConfig;
import asof.heated_constructs.registry.ModBlockEntities;
import asof.heated_constructs.registry.ModBlocks;
import asof.heated_constructs.registry.ModFluids;
import asof.heated_constructs.registry.ModItems;
import asof.heated_constructs.registry.ModMenus;
import asof.heated_constructs.registry.ModRecipes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(HeatedConstructs.MODID)
public class HeatedConstructs {
    public static final String MODID = "heated_constructs";

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EXAMPLE_TAB = CREATIVE_MODE_TABS.register("example_tab",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.heated_constructs"))
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> ModBlocks.SCARMETAL_SAW.asItem().getDefaultInstance())
            .displayItems(HeatedConstructs::displayItemsGenerator)
            .build()
    );

    private static void displayItemsGenerator(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output){
        for (DeferredHolder<Item, ? extends Item> item : ModBlocks.BLOCK_ITEMS.getEntries()) {
            output.accept(item.get());
        }
        for (DeferredHolder<Item, ? extends Item> item : ModItems.BLOCK_ITEMS.getEntries()) {
            output.accept(item.get());
        }
        for (DeferredHolder<Item, ? extends Item> item : ModItems.ITEMS.getEntries()) {
            output.accept(item.get());
        }
    }

    public HeatedConstructs(IEventBus eventBus, ModContainer modContainer) {
        CREATIVE_MODE_TABS.register(eventBus);

        ModBlocks.register(eventBus);
        ModBlockEntities.register(eventBus);
        ModRecipes.register(eventBus);
        ModItems.register(eventBus);
        ModFluids.register(eventBus);
        ModMenus.register(eventBus);

        modContainer.registerConfig(ModConfig.Type.COMMON, HeatedConstructsConfig.SPEC);
    }
}
