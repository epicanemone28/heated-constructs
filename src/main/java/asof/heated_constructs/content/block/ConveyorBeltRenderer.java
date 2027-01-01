package asof.heated_constructs.content.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ConveyorBeltRenderer implements BlockEntityRenderer<ConveyorBeltBlockEntity> {
    private final ItemRenderer renderer;

    public ConveyorBeltRenderer(BlockEntityRendererProvider.Context context) {
        renderer = context.getItemRenderer();
    }

    @Override
    public void render(
            ConveyorBeltBlockEntity beltEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        Level level = beltEntity.getLevel();
        ItemStack stack = beltEntity.stack();
        if (level == null || stack.isEmpty()) {
            return;
        }
        float travelProgress =
                Math.clamp(
                        (level.getGameTime() - beltEntity.started + partialTick)
                                / ConveyorBeltBlockEntity.TRAVEL_TICKS,
                        0f,
                        1f);
        // Quadratic curve from the entry edge through the center toward the exit.
        Direction outputDirection = beltEntity.facing();
        Direction inputDirection = beltEntity.incoming == null ? outputDirection : beltEntity.incoming;
        float entryOffset = -0.5f * (1 - travelProgress) * (1 - travelProgress);
        float exitOffset = 0.5f * travelProgress * travelProgress;
        // Keep waiting stacks clear of the inventory wall or the open edge.
        if (travelProgress > 0.75f
                && !(level.getBlockState(beltEntity.getBlockPos().relative(outputDirection))
                                .getBlock()
                        instanceof ConveyorBeltBlock)) {
            exitOffset = Math.min(exitOffset, 0.32f);
        }
        boolean flat = !renderer.getModel(stack, level, null, 0).isGui3d();
        packedLight = LevelRenderer.getLightColor(level, beltEntity.getBlockPos().above());
        poseStack.pushPose();
        poseStack.translate(
                0.5
                        + inputDirection.getStepX() * entryOffset
                        + outputDirection.getStepX() * exitOffset,
                13 / 16.0 + (flat ? 0.025 : 0.115),
                0.5
                        + inputDirection.getStepZ() * entryOffset
                        + outputDirection.getStepZ() * exitOffset);
        if (flat) {
            poseStack.mulPose(Axis.XP.rotationDegrees(-90));
        }
        poseStack.scale(0.42f, 0.42f, 0.42f);
        renderer.renderStatic(
                stack,
                ItemDisplayContext.FIXED,
                packedLight,
                packedOverlay,
                poseStack,
                bufferSource,
                level,
                0);
        poseStack.popPose();
    }
}
