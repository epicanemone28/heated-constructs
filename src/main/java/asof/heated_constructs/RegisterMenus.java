package asof.heated_constructs;

import asof.heated_constructs.blocks.machines.blast_alloy_forge.BlastAlloyForgeMenu;
import asof.heated_constructs.blocks.machines.blast_alloy_forge.BlastAlloyForgeScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

import static asof.heated_constructs.HeatedConstructs.MODID;

@EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
public class RegisterMenus {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(Registries.MENU,MODID);

    public static final Supplier<MenuType<BlastAlloyForgeMenu>> BLAST_ALLOY_FORGE_MENU = MENU_TYPES.register("menu",()->{
        return IMenuTypeExtension.create(BlastAlloyForgeMenu::new);
    });

    public static void register(IEventBus eventBus){
        MENU_TYPES.register(eventBus);
    }

    @SubscribeEvent
    public static void registerScreen(RegisterMenuScreensEvent event){
        event.register(BLAST_ALLOY_FORGE_MENU.get(), BlastAlloyForgeScreen::new);
    }
}
