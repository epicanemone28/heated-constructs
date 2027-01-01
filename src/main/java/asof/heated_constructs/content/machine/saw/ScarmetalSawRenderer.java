package asof.heated_constructs.content.machine.saw;

import static asof.heated_constructs.registry.ModBlocks.HEAT_LEVEL;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.client.util.RenderHelpers;
import asof.heated_constructs.network.heat.HeatLevel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.Random;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class ScarmetalSawRenderer implements BlockEntityRenderer<ScarmetalSawBlockEntity> {

    static ModelResourceLocation sawModelLocation =
            ModelResourceLocation.standalone(
                    ResourceLocation.fromNamespaceAndPath(
                            HeatedConstructs.MOD_ID, "block/pieces/sawblade"));
    private final ItemRenderer itemRenderer;

    public ScarmetalSawRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    public static void collectModels(ArrayList<ModelResourceLocation> list) {
        list.add(sawModelLocation);
    }

    @Override
    public void render(
            ScarmetalSawBlockEntity entity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        Minecraft minecraft = Minecraft.getInstance();

        HeatLevel heatLevel = entity.getBlockState().getValue(HEAT_LEVEL);
        BakedModel saw = minecraft.getModelManager().getModel(sawModelLocation);

        Level level = entity.getLevel();
        BlockPos blockPosition = entity.getBlockPos();
        Vec3 flingDir = entity.getFlingDirection();
        ItemStack item = entity.items.get(0);

        int speedMult =
                switch (heatLevel) {
                    case FROZEN -> 2;
                    case CHILLED -> 1;
                    case UNHEATED -> 0;
                    case HEATED -> 2;
                    case SMOLDERING -> 6;
                    case GLOWING -> 16;
                };

        poseStack.pushPose();

        float f = 1.0f;
        poseStack.pushPose();
        poseStack.translate(0, 0, 0);

        VertexConsumer vertexConsumer = bufferSource.getBuffer(RenderType.CUTOUT);

        poseStack.popPose();

        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.translate(0.0, 5f / 16f, 0.0);

        poseStack.mulPose(
                Axis.YP.rotationDegrees(
                        switch (entity.getBlockState()
                                .getValue(BlockStateProperties.HORIZONTAL_FACING)) {
                            case NORTH -> 0;
                            case WEST -> 90;
                            case SOUTH -> 180;
                            case EAST -> 270;
                            default -> 45;
                        }));
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getLevel().getGameTime() * speedMult));
        poseStack.translate(-0.5, -0.5, -0.5);

        minecraft
                .getBlockRenderer()
                .getModelRenderer()
                .renderModel(
                        poseStack.last(),
                        vertexConsumer,
                        entity.getBlockState(),
                        saw,
                        f,
                        f,
                        f,
                        packedLight,
                        packedOverlay,
                        ModelData.EMPTY,
                        RenderType.CUTOUT);

        poseStack.popPose();

        Random random = new Random();
        random.setSeed(entity.getBlockPos().asLong());

        poseStack.pushPose();

        poseStack.translate(0.5, 13.5 / 16, 0.5);

        poseStack.pushPose();
        poseStack.translate(0.25, 0, 0.25);
        RenderHelpers.RenderItemPile(
                itemRenderer,
                random,
                item,
                item.getCount() - (entity.recipeProcessor.isProcessing() ? 1 : 0),
                poseStack,
                bufferSource,
                packedLight,
                packedOverlay);
        poseStack.popPose();

        if (entity.recipeProcessor.isProcessing()) {
            Vec3 offset = entity.getFlingDirection().scale(entity.recipeProcessor.getProgress() - 0.5);
            poseStack.translate(offset.x, 0, offset.z);

            RenderHelpers.RenderItemPile(
                    itemRenderer,
                    random,
                    item,
                    1,
                    poseStack,
                    bufferSource,
                    packedLight,
                    packedOverlay);
        }

        poseStack.popPose();
    }
}
