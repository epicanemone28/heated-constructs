package asof.heated_constructs.content.block.pipe.visible;

import asof.heated_constructs.client.util.RenderHelpers;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;

/** Draws the fluid inside the glass shell using the block atlas and the tube axis. */
public class VisibleFluidTubeRenderer implements BlockEntityRenderer<VisibleFluidTubeBlockEntity> {
	public VisibleFluidTubeRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	public void render(VisibleFluidTubeBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
	                   int light, int overlay) {
		if (be.fluid == Fluids.EMPTY || be.getLevel() == null) return;
		pose.pushPose();
		RenderHelpers.rotateToAxis(pose, be.getBlockState().getValue(BlockStateProperties.AXIS));
		RenderHelpers.drawFluidTube(buffers.getBuffer(RenderType.solid()), pose, overlay, light,
				be, be.fluid, be.flowDir, 0.235f);
		pose.popPose();
	}
}
