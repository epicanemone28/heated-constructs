package asof.heated_constructs.client;

import asof.heated_constructs.blocks.machines.mixer.scarmetal_saw.MixerBER;
import asof.heated_constructs.blocks.machines.scarmetal_saw.ScarmetalSawBER;
import asof.heated_constructs.blocks.machines.shunt_depot.ShuntDepotBER;
import asof.heated_constructs.blocks.visible_fluid_tube.VisibleFluidTubeBER;
import asof.heated_constructs.client.models.HeatReactingGeometryLoader;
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

        ScarmetalSawBER.collectModels(modelResourceLocations);
        MixerBER.collectModels(modelResourceLocations);
        ShuntDepotBER.collectModels(modelResourceLocations);
        VisibleFluidTubeBER.collectModels(modelResourceLocations);

        for(ModelResourceLocation location : modelResourceLocations){
            event.register(location);
        }
    }

    @SubscribeEvent // on the mod event bus only on the physical client
    public static void registerGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register(HeatReactingGeometryLoader.ID, HeatReactingGeometryLoader.INSTANCE);
    }
}
