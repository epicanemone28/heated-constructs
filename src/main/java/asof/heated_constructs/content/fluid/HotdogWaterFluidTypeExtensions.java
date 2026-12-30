package asof.heated_constructs.content.fluid;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

import static asof.heated_constructs.HeatedConstructs.MOD_ID;

public class HotdogWaterFluidTypeExtensions implements IClientFluidTypeExtensions {

    @Override
    public ResourceLocation getStillTexture() {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, "block/hotdog_water_still");
    }

    @Override
    public ResourceLocation getFlowingTexture() {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, "block/hotdog_water_flowing");
    }
}
