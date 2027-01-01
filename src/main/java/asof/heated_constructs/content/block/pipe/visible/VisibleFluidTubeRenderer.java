package asof.heated_constructs.content.block.pipe.visible;

import asof.heated_constructs.client.util.RenderHelpers;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;

/** Draws the fluid inside the glass shell using the block atlas and the tube axis. */
public class VisibleFluidTubeRenderer implements BlockEntityRenderer<VisibleFluidTubeBlockEntity> {
    private final BlockEntityRenderDispatcher dispatcher;

    public VisibleFluidTubeRenderer(BlockEntityRendererProvider.Context context) {
        dispatcher = context.getBlockEntityRenderDispatcher();
    }

    @Override
    public void render(
            VisibleFluidTubeBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        if (blockEntity.fluid == Fluids.EMPTY || blockEntity.getLevel() == null) {
            return;
        }
        poseStack.pushPose();
        Direction.Axis axis = blockEntity.getBlockState().getValue(BlockStateProperties.AXIS);
        RenderHelpers.rotateToAxis(poseStack, axis);
        RenderHelpers.rotateToCameraFromAxis(poseStack, dispatcher.camera, axis, blockEntity.getBlockPos().getCenter());
        RenderHelpers.drawFluidTube(
                bufferSource.getBuffer(RenderType.solid()),
                poseStack,
                packedOverlay,
                packedLight,
                blockEntity,
                blockEntity.fluid,
                blockEntity.flowDir,
                0.235f);
        poseStack.popPose();
    }
}
