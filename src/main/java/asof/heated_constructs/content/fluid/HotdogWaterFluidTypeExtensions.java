package asof.heated_constructs.content.fluid;

import asof.heated_constructs.HeatedConstructs;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

public class HotdogWaterFluidTypeExtensions implements IClientFluidTypeExtensions {

    @Override
    public ResourceLocation getStillTexture() {
        return ResourceLocation.fromNamespaceAndPath(HeatedConstructs.MOD_ID, "block/hotdog_water_still");
    }

    @Override
    public ResourceLocation getFlowingTexture() {
        return ResourceLocation.fromNamespaceAndPath(HeatedConstructs.MOD_ID, "block/hotdog_water_flowing");
    }
}
