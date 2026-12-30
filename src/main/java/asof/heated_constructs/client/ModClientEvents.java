package asof.heated_constructs.client;

import asof.heated_constructs.content.machine.mixer.MixerRenderer;
import asof.heated_constructs.content.machine.saw.ScarmetalSawRenderer;
import asof.heated_constructs.content.machine.depot.ShuntDepotRenderer;
import asof.heated_constructs.content.block.pipe.visible.VisibleFluidTubeRenderer;
import asof.heated_constructs.client.model.HeatReactingGeometryLoader;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.util.ArrayList;

import static asof.heated_constructs.HeatedConstructs.MODID;

@EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
public class ModClientEvents {

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event){
        ArrayList<ModelResourceLocation> modelResourceLocations = new ArrayList<>();

        ScarmetalSawRenderer.collectModels(modelResourceLocations);
        MixerRenderer.collectModels(modelResourceLocations);
        ShuntDepotRenderer.collectModels(modelResourceLocations);

        for(ModelResourceLocation location : modelResourceLocations){
            event.register(location);
        }
    }

    @SubscribeEvent // on the mod event bus only on the physical client
    public static void registerGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register(HeatReactingGeometryLoader.ID, HeatReactingGeometryLoader.INSTANCE);
    }
}
