package asof.heated_constructs.blocks.machines.mixer.scarmetal_saw;

import asof.heated_constructs.HeatLevel;
import asof.heated_constructs.client.RenderHelpers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.CompositeModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.textures.FluidSpriteCache;
import org.joml.Matrix4f;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.Random;

import static asof.heated_constructs.HeatedConstructs.MODID;
import static asof.heated_constructs.RegisterIndustryBlocks.heatLevelProperty;

@ParametersAreNonnullByDefault
public class MixerBER implements BlockEntityRenderer<MixerBlockEntity> {


    private final ItemRenderer itemRenderer;
    private final BlockEntityRenderDispatcher blockEntityRenderDispatcher;

    public MixerBER(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
        blockEntityRenderDispatcher = context.getBlockEntityRenderDispatcher();
    }

    static ModelResourceLocation sawModelLocation = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(MODID,"block/pieces/sawblade"));
    public static void collectModels(ArrayList<ModelResourceLocation> list){
        list.add(sawModelLocation);
    }

    @Override
    public void render(MixerBlockEntity entity, float v, PoseStack pose, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();

        BakedModel saw = mc.getModelManager().getModel(sawModelLocation);

        int packedLightAbove = LevelRenderer.getLightColor(entity.getLevel(),entity.getBlockPos().above());

        VertexConsumer vertexConsumer = bufferSource.getBuffer(RenderType.CUTOUT);

        pose.pushPose();

        RenderHelpers.rotateToDir(pose,entity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING));

        float f = 1.0f;

        pose.translate(0.5, 0.5, 0.5);
        pose.translate(0.0, 5f/16f, 0.0);
        pose.mulPose(Axis.YP.rotationDegrees(entity.getLevel().getGameTime() * (entity.recipeProcessor.isProcessing() ? 4 : 0)));
        pose.translate(-0.5, -0.5, -0.5);

        mc.getBlockRenderer().getModelRenderer().renderModel(
                pose.last(),vertexConsumer,entity.getBlockState(),saw,
                f,f,f,
                packedLightAbove,packedOverlay, ModelData.EMPTY, RenderType.CUTOUT
        );


        pose.popPose();

        Random random = new Random();
        random.setSeed(entity.getBlockPos().asLong());

        pose.pushPose();

        pose.translate(0.5, 13.5/16, 0.5);

        int itemCount = entity.items.size();

        for (int i = 0; i < itemCount; i++) {
            pose.translate((double) i/itemCount,0,0);

            ItemStack item = entity.items.get(i);
            RenderHelpers.RenderItemPile(itemRenderer,random,item,item.getCount(),pose,bufferSource,packedLightAbove,packedOverlay);
        }

        pose.popPose();

        VertexConsumer fluidVerts = bufferSource.getBuffer(Sheets.translucentCullBlockSheet());


        RenderHelpers.drawFluidCube(fluidVerts,pose,packedOverlay,packedLightAbove,
                entity,entity.currentFluid,entity.filledAmount/20f,new AABB(2,5,2,14,14,14)
        );



    }
}
