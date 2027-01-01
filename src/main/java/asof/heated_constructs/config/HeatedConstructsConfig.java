package asof.heated_constructs.config;

import asof.heated_constructs.HeatedConstructs;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

@EventBusSubscriber(modid = HeatedConstructs.MOD_ID)
public class HeatedConstructsConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.BooleanValue EXCESSIVE_DEBUG_LOGGING =
            BUILDER.comment(
                            "Produce a bajillion log lines to narrow down problems with network creation very slightly.")
                    .define("excessive_debug_logging", false);
    public static final ModConfigSpec SPEC = BUILDER.build();
    public static boolean excessiveDebugLogging;

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {
        excessiveDebugLogging = EXCESSIVE_DEBUG_LOGGING.get();
    }
}
