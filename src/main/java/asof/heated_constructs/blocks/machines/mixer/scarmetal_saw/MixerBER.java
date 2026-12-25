package asof.heated_constructs.blocks.machines.mixer.scarmetal_saw;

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

        HeatLevel heatLevel = entity.getBlockState().getValue(heatLevelProperty);
        BakedModel saw = mc.getModelManager().getModel(sawModelLocation);


        pose.pushPose();

        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(switch (entity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)){
            case NORTH ->0;
            case WEST -> 90;
            case SOUTH -> 180;
            case EAST -> 270;
            default -> 45;
        }));
        pose.translate(-0.5, -0.5, -0.5);

        float f = 1.0f;

        VertexConsumer vertexConsumer = bufferSource.getBuffer(RenderType.CUTOUT);

        pose.translate(0.5, 0.5, 0.5);
        pose.translate(0.0, 5f/16f, 0.0);
        pose.mulPose(Axis.YP.rotationDegrees(entity.getLevel().getGameTime() * (entity.recipeProcessor.isProcessing() ? 4 : 0)));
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
        pose.popPose();


        int itemCount = entity.items.size();

        for (int i = 0; i < itemCount; i++) {
            pose.translate((double) i /itemCount,0,0);

            ItemStack item = entity.items.get(i);
            RenderHelpers.RenderItemPile(itemRenderer,random,item,item.getCount(),pose,bufferSource,packedLight,packedOverlay);
        }


        pose.popPose();
    }
}
