package asof.heated_constructs.development;

import asof.heated_constructs.HeatedConstructs;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = HeatedConstructs.MOD_ID)
public final class LiveDatagenServer {
    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (!Boolean.getBoolean("heated_constructs.liveDatagen")) {
            return;
        }
        LiveDatagen.start();
        MinecraftServer server = event.getServer();
        ReloadCoordinator.SERVER.tick(() -> server.reloadResources(server.getPackRepository().getSelectedIds()));
    }

    @SubscribeEvent
    public static void stopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        ReloadCoordinator.SERVER.stopped();
    }
}
