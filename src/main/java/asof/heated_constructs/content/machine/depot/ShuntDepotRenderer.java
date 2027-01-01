package asof.heated_constructs.content.machine.depot;

import static asof.heated_constructs.registry.ModBlocks.HEAT_LEVEL;

import asof.heated_constructs.HeatedConstructs;
import asof.heated_constructs.client.util.RenderHelpers;
import asof.heated_constructs.network.heat.HeatLevel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.Random;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class ShuntDepotRenderer implements BlockEntityRenderer<ShuntDepotBlockEntity> {

    static ModelResourceLocation plateModelLocation =
            ModelResourceLocation.standalone(
                    ResourceLocation.fromNamespaceAndPath(
                            HeatedConstructs.MOD_ID, "block/pieces/shunt_depot_segment"));
    private final ItemRenderer itemRenderer;

    public ShuntDepotRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    public static void collectModels(ArrayList<ModelResourceLocation> list) {
        list.add(plateModelLocation);
    }

    @Override
    public void render(
            ShuntDepotBlockEntity entity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        Minecraft minecraft = Minecraft.getInstance();

        HeatLevel heatLevel = entity.getBlockState().getValue(HEAT_LEVEL);
        BakedModel plate = minecraft.getModelManager().getModel(plateModelLocation);

        double speedMult =
                switch (heatLevel) {
                    case FROZEN -> 2;
                    case CHILLED -> 1;
                    case UNHEATED -> 0;
                    case HEATED -> 1;
                    case SMOLDERING -> 1.5;
                    case GLOWING -> 2;
                };

        poseStack.pushPose();

        poseStack.translate(0, 13f / 16f, 0);

        Direction direction = entity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);

        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(
                Axis.YP.rotationDegrees(
                        switch (direction) {
                            case NORTH -> 0;
                            case WEST -> 90;
                            case SOUTH -> 180;
                            case EAST -> 270;
                            default -> 45;
                        }));
        poseStack.translate(0, -0.5, 0);

        Random random = new Random();

        poseStack.translate(0, 0, -0.25 - 0.125);
        for (int l = 0; l < 4; l++) {
            random.setSeed(entity.getBlockPos().asLong() + l);
            poseStack.pushPose();
            double t = (entity.getLevel().getGameTime() + partialTick) * 0.025 * speedMult + l * 0.25;

            t = (t % 1 + 1) % 1;

            poseStack.translate(0, Math.pow(Math.sin(Math.pow(t, 0.5) * Math.PI), 4) * 0.0625 * speedMult, l * 0.25);
            minecraft
                    .getBlockRenderer()
                    .getModelRenderer()
                    .renderModel(
                            poseStack.last(),
                            bufferSource.getBuffer(RenderType.cutout()),
                            entity.getBlockState(),
                            plate,
                            1,
                            1,
                            1,
                            packedLight,
                            packedOverlay,
                            ModelData.EMPTY,
                            RenderType.CUTOUT);

            poseStack.translate(0, 0.5f / 16f, 0);

            ItemStack item = entity.items.get(l);
            RenderHelpers.RenderItemPile(
                    itemRenderer,
                    random,
                    item,
                    item.getCount(),
                    poseStack,
                    bufferSource,
                    packedLight,
                    packedOverlay);
            poseStack.popPose();
        }

        poseStack.popPose();
    }
}
