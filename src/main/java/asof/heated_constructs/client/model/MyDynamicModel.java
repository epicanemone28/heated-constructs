package asof.heated_constructs.client.model;

import static asof.heated_constructs.registry.ModBlocks.HEAT_LEVEL;

import asof.heated_constructs.network.heat.HeatLevel;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

/** Selects a baked heat variant at render time and uses unheated geometry for items. */
public class MyDynamicModel implements IDynamicBakedModel {
    private final BakedModel base;

    private final Map<HeatLevel, BakedModel> models;

    public MyDynamicModel(Map<HeatLevel, BakedModel> models) {
        this.models = models;
        this.base = models.get(HeatLevel.UNHEATED);
    }

    @Override
    public List<BakedQuad> getQuads(
            @Nullable BlockState state,
            @Nullable Direction side,
            RandomSource rand,
            ModelData extraData,
            @Nullable RenderType renderType
    ) {
        BakedModel model =
                state != null && state.hasProperty(HEAT_LEVEL)
                        ? models.getOrDefault(state.getValue(HEAT_LEVEL), base)
                        : base;
        return model.getQuads(state, side, rand, extraData, renderType);
    }

    @Override
    public BakedModel applyTransform(
            ItemDisplayContext transformType,
            PoseStack poseStack,
            boolean applyLeftHandTransform
    ) {
        return base.applyTransform(transformType, poseStack, applyLeftHandTransform);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return true;
    }

    @Override
    public boolean isGui3d() {
        return false;
    }

    @Override
    public boolean usesBlockLight() {
        return false;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData modelData) {
        return this.base.getParticleIcon(modelData);
    }

    /**
     * @deprecated Minecraft 1.21.1 requires this bridge. Use {@link #getParticleIcon(ModelData)}.
     */
    @Deprecated
    @Override
    public TextureAtlasSprite getParticleIcon() {
        return getParticleIcon(ModelData.EMPTY);
    }

    @Override
    public ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(
            BlockState state,
            RandomSource rand,
            ModelData data
    ) {
        return this.base.getRenderTypes(state, rand, data);
    }
}
