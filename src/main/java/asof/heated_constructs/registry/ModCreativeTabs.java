package asof.heated_constructs.registry;

import asof.heated_constructs.HeatedConstructs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(
                    Registries.CREATIVE_MODE_TAB,
                    HeatedConstructs.MOD_ID
            );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> HEATED_CONSTRUCTS =
            CREATIVE_MODE_TABS.register("example_tab",
                    () -> CreativeModeTab.builder()
                            .title(Component.translatable("itemGroup.heated_constructs"))
                            .withTabsBefore(CreativeModeTabs.COMBAT)
                            .icon(() -> ModBlocks.SCARMETAL_SAW.asItem().getDefaultInstance())
                            .displayItems(ModCreativeTabs::displayItems)
                            .build()
            );

    private ModCreativeTabs() {
    }

    private static void displayItems(
            CreativeModeTab.ItemDisplayParameters parameters,
            CreativeModeTab.Output output
    ) {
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

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}