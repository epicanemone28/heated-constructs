package asof.heated_constructs.development;

import asof.heated_constructs.HeatedConstructs;

import net.minecraft.server.MinecraftServer;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = HeatedConstructs.MOD_ID)
public final class LiveDatagenServer {

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (!LiveDatagen.isEnabled()) {
            return;
        }

        LiveDatagen.start();

        MinecraftServer server = event.getServer();

        ReloadCoordinator.SERVER.tick(() -> reload(server));
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        ReloadCoordinator.SERVER.stopped();
    }

    private static CompletableFuture<Void> reload(MinecraftServer server) {
        return server.reloadResources(
                server.getPackRepository().getSelectedIds()
        );
    }
}