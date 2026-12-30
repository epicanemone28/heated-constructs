package asof.heated_constructs.content.block.pipe.visible;

import asof.heated_constructs.client.util.RenderHelpers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Matrix4f;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.Random;

@ParametersAreNonnullByDefault
public class VisibleFluidTubeRenderer implements BlockEntityRenderer<VisibleFluidTubeBlockEntity> {

    private final BlockEntityRenderDispatcher blockEntityRenderDispatcher;

    public VisibleFluidTubeRenderer(BlockEntityRendererProvider.Context context) {
        blockEntityRenderDispatcher = context.getBlockEntityRenderDispatcher();
    }

    @Override
    public void render(VisibleFluidTubeBlockEntity be, float v, PoseStack pose, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Direction.Axis axis = be.getBlockState().getValue(BlockStateProperties.AXIS);

        pose.pushPose();

        Random random = new Random();
        random.setSeed(be.getBlockPos().asLong());

        RenderHelpers.rotateToAxis(pose,axis);

        VertexConsumer vertexConsumer = bufferSource.getBuffer(RenderType.TRANSLUCENT);

        RenderHelpers.rotateToCameraFromAxis(pose,blockEntityRenderDispatcher.camera,axis,be.getBlockPos().getCenter());
        RenderHelpers.drawFluidTube(vertexConsumer,pose,packedOverlay,packedLight,be,be.fluid,be.flowDir,0.25f);

        pose.popPose();
    }
}
