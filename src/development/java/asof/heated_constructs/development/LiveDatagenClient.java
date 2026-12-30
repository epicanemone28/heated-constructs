package asof.heated_constructs.development;

import asof.heated_constructs.HeatedConstructs;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = HeatedConstructs.MOD_ID, value = Dist.CLIENT)
public final class LiveDatagenClient {
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("heated_constructs.liveDatagen")) {
            return;
        }
        LiveDatagen.start();
        ReloadCoordinator.CLIENT.tick(() -> Minecraft.getInstance().reloadResourcePacks());
    }
}
