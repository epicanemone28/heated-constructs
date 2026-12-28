package asof.heated_constructs.blocks.visible_fluid_tube;

import asof.heated_constructs.client.RenderHelpers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.textures.FluidSpriteCache;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.Random;

import static asof.heated_constructs.HeatedConstructs.MODID;

@ParametersAreNonnullByDefault
public class VisibleFluidTubeBER implements BlockEntityRenderer<VisibleFluidTubeBlockEntity> {


    static ModelResourceLocation innerModelLocation = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(MODID,"block/pieces/pipeworks_inner"));
    public static void collectModels(ArrayList<ModelResourceLocation> list){
        list.add(innerModelLocation);
    }

    private final ItemRenderer itemRenderer;
    private final BlockEntityRenderDispatcher blockEntityRenderDispatcher;

    public VisibleFluidTubeBER(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
        blockEntityRenderDispatcher = context.getBlockEntityRenderDispatcher();
    }

    private static void drawFluid(VertexConsumer builder, PoseStack pose, TextureAtlasSprite tex, float texSize, int overlay, int light, int color) {


        float radius1 = (float) (Math.sin(System.currentTimeMillis()/1000.0) * 0.0625 + 0.125);
        float radius2 = (float) (Math.sin(System.currentTimeMillis()/1000.0 + 1) * 0.0625 + 0.125);
        radius1 = 0.25f;
        radius2 = 0.25f;


        float minZ = 0f;
        float maxZ = 1f;

        float minU = tex.getU((0.5f-radius1)*texSize);
        float maxU = tex.getU((0.5f+radius2)*texSize);
        float minV = tex.getV(0);
        float maxV = tex.getV(texSize);


        Matrix4f matrix = pose.last().pose();
        builder.addVertex(matrix, 0.5f, 0.5f+radius1, minZ).setUv(minU, minV).setOverlay(overlay).setLight(light).setNormal(0,1,0).setColor(color);
        builder.addVertex(matrix, 0.5f, 0.5f-radius1, minZ).setUv(maxU, minV).setOverlay(overlay).setLight(light).setNormal(0,1,0).setColor(color);
        builder.addVertex(matrix, 0.5f, 0.5f-radius2, maxZ).setUv(maxU, maxV).setOverlay(overlay).setLight(light).setNormal(0,1,0).setColor(color);
        builder.addVertex(matrix, 0.5f, 0.5f+radius2, maxZ).setUv(minU, maxV).setOverlay(overlay).setLight(light).setNormal(0,1,0).setColor(color);
        for (int i = 0; i < 4; i++) {
            pose.translate(0.5,0.5,0.5);
            pose.mulPose(Axis.ZP.rotationDegrees(90));
            pose.translate(-0.5,-0.5,-0.5);
        }
    }

    @Override
    public void render(VisibleFluidTubeBlockEntity be, float v, PoseStack pose, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel inner = mc.getModelManager().getModel(innerModelLocation);
        Direction.Axis axis = be.getBlockState().getValue(BlockStateProperties.AXIS);

        pose.pushPose();

        Random random = new Random();
        random.setSeed(be.getBlockPos().asLong());


        RenderHelpers.rotateToAxis(pose,axis);

        VertexConsumer vertexConsumer = bufferSource.getBuffer(RenderType.TRANSLUCENT);

        mc.getBlockRenderer().getModelRenderer().renderModel(
                pose.last(),vertexConsumer,be.getBlockState(),inner,
                1f,1f,1f,
                packedLight,packedOverlay, ModelData.EMPTY, RenderType.CUTOUT
        );

        RenderHelpers.rotateToCamera(pose,blockEntityRenderDispatcher.camera,axis,be.getBlockPos().getCenter());
        RenderHelpers.drawFluidTube(vertexConsumer,pose,packedOverlay,packedLight,be,be.fluid,be.flowDir,0.25f);

        pose.popPose();
    }
}
