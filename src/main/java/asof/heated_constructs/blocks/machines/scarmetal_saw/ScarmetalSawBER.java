package asof.heated_constructs.blocks.machines.scarmetal_saw;

import asof.heated_constructs.HeatLevel;
import asof.heated_constructs.client.RenderHelpers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;

import static asof.heated_constructs.HeatedConstructs.MODID;
import static asof.heated_constructs.RegisterIndustryBlocks.heatLevelProperty;

@ParametersAreNonnullByDefault
public class ScarmetalSawBER implements BlockEntityRenderer<ScarmetalSawBlockEntity> {


    private final ItemRenderer itemRenderer;
    private final BlockEntityRenderDispatcher blockEntityRenderDispatcher;

    public ScarmetalSawBER(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
        blockEntityRenderDispatcher = context.getBlockEntityRenderDispatcher();
    }

    static ModelResourceLocation depotModelLocation = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(MODID,"block/scarmetal_saw"));
    static ModelResourceLocation sawModelLocation = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(MODID,"block/sawblade"));
    public static void collectModels(ArrayList<ModelResourceLocation> list){
        list.add(sawModelLocation);
    }

    @Override
    public void render(ScarmetalSawBlockEntity entity, float v, PoseStack pose, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();

        HeatLevel heatLevel = entity.getBlockState().getValue(heatLevelProperty);
        BakedModel saw = mc.getModelManager().getModel(sawModelLocation);

        Level level = entity.getLevel();
        BlockPos pos = entity.getBlockPos();
        Vec3 flingDir = entity.getFlingDirection();
        ItemStack item = entity.items.get(0);

        int speedMult = switch(heatLevel){
            case UNHEATED -> 0;
            case HEATED -> 2;
            case SMOLDERING -> 6;
            case GLOWING -> 16;
        };

        pose.pushPose();

        //mc.getBlockRenderer().renderSingleBlock(entity.getBlockState(),pose,bufferSource,packedLight,packedOverlay,ModelData.EMPTY,RenderType.SOLID);

        //mc.getBlockRenderer().renderSingleBlock(entity.getBlockState(),pose,bufferSource,packedLight,packedOverlay,ModelData.EMPTY,RenderType.SOLID);

        float f = 1.0f;
        pose.pushPose();
        pose.translate(0,0,0);

        VertexConsumer vertexConsumer = bufferSource.getBuffer(RenderType.CUTOUT);


        pose.popPose();

        pose.translate(0.5, 0.5, 0.5);
        pose.translate(0.0, 5f/16f, 0.0);

        pose.mulPose(Axis.YP.rotationDegrees(switch (entity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)){
            case NORTH ->0;
            case WEST -> 90;
            case SOUTH -> 180;
            case EAST -> 270;
            default -> 45;
        }));
        pose.mulPose(Axis.XP.rotationDegrees(entity.getLevel().getGameTime() * speedMult));
        pose.translate(-0.5, -0.5, -0.5);

        mc.getBlockRenderer().getModelRenderer().renderModel(
                pose.last(),vertexConsumer,entity.getBlockState(),saw,
                f,f,f,
                packedLight,packedOverlay, ModelData.EMPTY, RenderType.CUTOUT
        );


        pose.popPose();

        Random random = new Random();
        random.setSeed(entity.getBlockPos().asLong());

        pose.pushPose();

        pose.translate(0.5, 13.5/16, 0.5);

        pose.pushPose();
        pose.translate(0.25,0,0.25);
        RenderHelpers.RenderItemPile(itemRenderer,random,item,item.getCount() - (entity.recipeProcessor.isProcessing()?1:0),pose,bufferSource,packedLight,packedOverlay);
        pose.popPose();

        if(entity.recipeProcessor.isProcessing()){
            Vec3 offset = entity.getFlingDirection().scale(entity.recipeProcessor.getProgress()-0.5);
            pose.translate(offset.x,0,offset.z);

            RenderHelpers.RenderItemPile(itemRenderer,random,item,1,pose,bufferSource,packedLight,packedOverlay);
        }


        pose.popPose();

        pose.pushPose();
        pose.translate(0.5, 2, 0.5);

        pose.mulPose(this.blockEntityRenderDispatcher.camera.rotation());
        pose.scale(0.025F, -0.025F, 0.025F);
        String text = "hi:";
        if(entity.network != null){
            text += entity.network.getSize();
        }
        Font font = mc.font;

        font.drawInBatch(
                text,-font.width(text)/2,0,
                FastColor.ARGB32.color(255,0,0), // probably color?
                false, pose.last().pose(),bufferSource,Font.DisplayMode.SEE_THROUGH,packedLight,15728880);
        pose.popPose();
    }
}
