package asof.heated_constructs;

import asof.heated_constructs.config.HeatedConstructsConfig;
import asof.heated_constructs.registry.ModBlockEntities;
import asof.heated_constructs.registry.ModBlocks;
import asof.heated_constructs.registry.ModCreativeTabs;
import asof.heated_constructs.registry.ModFluids;
import asof.heated_constructs.registry.ModItems;
import asof.heated_constructs.registry.ModMenus;
import asof.heated_constructs.registry.ModRecipes;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(HeatedConstructs.MOD_ID)
public class HeatedConstructs {

    public static final String MOD_ID = "heated_constructs";

    public HeatedConstructs(
            IEventBus eventBus,
            ModContainer modContainer
    ) {
        ModBlocks.register(eventBus);
        ModBlockEntities.register(eventBus);
        ModItems.register(eventBus);
        ModFluids.register(eventBus);
        ModMenus.register(eventBus);
        ModRecipes.register(eventBus);
        ModCreativeTabs.register(eventBus);

        modContainer.registerConfig(ModConfig.Type.COMMON, HeatedConstructsConfig.SPEC);
    }
}
