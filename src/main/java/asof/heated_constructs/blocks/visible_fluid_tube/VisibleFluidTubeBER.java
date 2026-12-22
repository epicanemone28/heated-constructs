package asof.heated_constructs.blocks.visible_fluid_tube;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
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

    private static void drawFluid(VertexConsumer builder, PoseStack pose, TextureAtlasSprite tex, float texSize, int overlay, int light) {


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
        builder.addVertex(matrix, 0.5f, 0.5f+radius1, minZ).setUv(minU, minV).setOverlay(overlay).setLight(light).setNormal(0,1,0).setColor(-1);
        builder.addVertex(matrix, 0.5f, 0.5f-radius1, minZ).setUv(maxU, minV).setOverlay(overlay).setLight(light).setNormal(0,1,0).setColor(-1);
        builder.addVertex(matrix, 0.5f, 0.5f-radius2, maxZ).setUv(maxU, maxV).setOverlay(overlay).setLight(light).setNormal(0,1,0).setColor(-1);
        builder.addVertex(matrix, 0.5f, 0.5f+radius2, maxZ).setUv(minU, maxV).setOverlay(overlay).setLight(light).setNormal(0,1,0).setColor(-1);
        for (int i = 0; i < 4; i++) {
            pose.translate(0.5,0.5,0.5);
            pose.mulPose(Axis.ZP.rotationDegrees(90));
            pose.translate(-0.5,-0.5,-0.5);
        }
    }

    @Override
    public void render(VisibleFluidTubeBlockEntity entity, float v, PoseStack pose, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel inner = mc.getModelManager().getModel(innerModelLocation);
        Direction.Axis axis = entity.getBlockState().getValue(BlockStateProperties.AXIS);

        pose.pushPose();

        Random random = new Random();
        random.setSeed(entity.getBlockPos().asLong());

        VertexConsumer vertexConsumer = bufferSource.getBuffer(RenderType.TRANSLUCENT);

        pose.translate(0.5,0.5,0.5);
        switch (axis){
            case X -> pose.mulPose(Axis.YP.rotationDegrees(90));
            case Y -> pose.mulPose(Axis.XN.rotationDegrees(90));
            case Z -> {}
        }
        pose.translate(-0.5,-0.5,-0.5);

        mc.getBlockRenderer().getModelRenderer().renderModel(
                pose.last(),vertexConsumer,entity.getBlockState(),inner,
                1f,1f,1f,
                packedLight,packedOverlay, ModelData.EMPTY, RenderType.CUTOUT
        );

        Vec3 eyePos = this.blockEntityRenderDispatcher.camera.getEntity().getEyePosition();
        Vec3 center = entity.getBlockPos().getCenter();
        double angle = switch (axis){
            case X -> -Math.atan2(eyePos.y-center.y,eyePos.z-center.z);
            case Y -> Math.PI-Math.atan2(eyePos.z-center.z,eyePos.x-center.x);
            case Z -> Math.PI+Math.atan2(eyePos.y-center.y,eyePos.x-center.x);
        };



        if(entity.fluid != Fluids.EMPTY){
            TextureAtlasSprite[] sprites = FluidSpriteCache.getFluidSprites(entity.getLevel(),entity.getBlockPos(),entity.fluid.defaultFluidState());
            TextureAtlasSprite still = sprites[0];
            TextureAtlasSprite flowing = sprites[1];
            TextureAtlasSprite overlay = sprites[2];


            pose.translate(0.5,0.5,0.5);
            pose.mulPose(Axis.ZP.rotation((float) angle));
            pose.translate(-0.5,-0.5,-0.5);

            switch(entity.flowDir){
                case NEGATIVE:
                    pose.translate(0.5,0.5,0.5);
                    pose.mulPose(Axis.XP.rotationDegrees(180));
                    pose.translate(-0.5,-0.5,-0.5);
                case POSITIVE:
                    drawFluid(vertexConsumer,pose,flowing,0.5f,packedOverlay,packedLight);
                    break;
                case STANDSTILL:
                    drawFluid(vertexConsumer,pose,still,1f,packedOverlay,packedLight);
            }
        }
        pose.popPose();
    }
}
