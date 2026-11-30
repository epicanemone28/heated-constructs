package asof.heated_constructs.blocks.entities;

import asof.heated_constructs.HeatLevel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.HashMap;

import static asof.heated_constructs.HeatedConstructs.MODID;
import static asof.heated_constructs.RegisterMisc.heatLevelProperty;

@ParametersAreNonnullByDefault
public class CoalPoweredHeatGeneratorBER implements BlockEntityRenderer<CoalPoweredHeatGeneratorBlockEntity> {


    private final ItemRenderer itemRenderer;
    public CoalPoweredHeatGeneratorBER(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(CoalPoweredHeatGeneratorBlockEntity entity, float v, PoseStack pose, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();

        HeatLevel heatLevel = entity.getBlockState().getValue(heatLevelProperty);

        pose.pushPose();

        pose.translate(0.5, 1.1, 0.5);

        ItemStack item = entity.items.get(CoalPoweredHeatGeneratorBlockEntity.cookingSlot);
        for (int i = 0; i < Math.ceil(Math.log(item.getCount())+1); i++) {
            itemRenderer.renderStatic(
                    item,ItemDisplayContext.GROUND,packedLight,packedOverlay,
                    pose,bufferSource,null,-1
            );
            pose.translate(0, 0.15, 0);
        }


        pose.popPose();
    }
}
