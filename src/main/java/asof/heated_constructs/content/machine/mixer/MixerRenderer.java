package asof.heated_constructs.content.machine.mixer;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.client.util.RenderHelpers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.Random;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class MixerRenderer implements BlockEntityRenderer<MixerBlockEntity> {

    static ModelResourceLocation turbineModelLocation =
            ModelResourceLocation.standalone(
                    ResourceLocation.fromNamespaceAndPath(
                            HeatedConstructs.MOD_ID, "block/pieces/small_turbine"));
    private final ItemRenderer itemRenderer;
    private final BlockEntityRenderDispatcher blockEntityRenderDispatcher;

    public MixerRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
        blockEntityRenderDispatcher = context.getBlockEntityRenderDispatcher();
    }

    public static void collectModels(ArrayList<ModelResourceLocation> list) {
        list.add(turbineModelLocation);
    }

    @Override
    public void render(
            MixerBlockEntity entity,
            float v,
            PoseStack pose,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        Minecraft mc = Minecraft.getInstance();

        BakedModel turbine = mc.getModelManager().getModel(turbineModelLocation);

        int packedLightAbove = LevelRenderer.getLightColor(entity.getLevel(), entity.getBlockPos().above());
        Direction facing = entity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);

        VertexConsumer vertexConsumer = bufferSource.getBuffer(RenderType.CUTOUT);

        pose.pushPose();

        RenderHelpers.rotateToDir(pose, facing);

        float f = 1.0f;
        double processingAngle = entity.getLevel().getGameTime() * (entity.recipeProcessor.isProcessing() ? 0.1 : 0);

        pose.translate(0, 0, 0);

        for (int l = 0; l < 2; l += 1) {

            double angle = processingAngle + ((double) l / 2 * Math.PI * 2);
            float oz = (float) Math.sin(angle) * 1.5f / 16f;
            float oy = (float) Math.cos(angle) * 2.5f / 16f;

            pose.pushPose();

            pose.translate(-8f / 16f, -7f / 16f, -10f / 16f);
            pose.translate(0, oy, oz);

            pose.translate(0.5, 0.5, 0.5); // center the model

            mc.getBlockRenderer()
                    .getModelRenderer()
                    .renderModel(
                            pose.last(),
                            vertexConsumer,
                            entity.getBlockState(),
                            turbine,
                            f,
                            f,
                            f,
                            packedLightAbove,
                            packedOverlay,
                            ModelData.EMPTY,
                            RenderType.CUTOUT);
            pose.popPose();
        }

        Random random = new Random();
        random.setSeed(entity.getBlockPos().asLong());

        pose.translate(0.8, 10f / 16, 0.8);
        float sc = 0.65f;

        int itemCount = entity.items.size();

        for (int i = 0; i < itemCount; i++) {
            pose.pushPose();
            pose.translate(
                    (double) i / (itemCount - 1) - 0.5,
                    0,
                    Math.sin(
                                            processingAngle * (random.nextDouble() * 0.7 + 1)
                                                    + random.nextDouble() * Math.PI * 2)
                                    * 0.1f
                            - 0.4f);

            ItemStack item = entity.items.get(i);

            pose.mulPose(Axis.YP.rotation((float) (processingAngle * 1.2)));

            itemRenderer.renderStatic(
                    item,
                    ItemDisplayContext.GROUND,
                    packedLightAbove,
                    packedOverlay,
                    pose,
                    bufferSource,
                    null,
                    -1);
            pose.popPose();
        }

        pose.popPose();

        VertexConsumer fluidVerts = bufferSource.getBuffer(Sheets.translucentCullBlockSheet());

        RenderHelpers.drawFluidCube(
                fluidVerts,
                pose,
                packedOverlay,
                packedLightAbove,
                entity,
                entity.currentFluid,
                entity.filledAmount / 20f,
                new AABB(2, 5, 2, 14, 14, 14));
    }
}
