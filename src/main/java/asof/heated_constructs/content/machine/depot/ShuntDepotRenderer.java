package asof.heated_constructs.content.machine.depot;

import asof.heated_constructs.network.heat.HeatLevel;
import asof.heated_constructs.client.util.RenderHelpers;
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
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.Random;

import static asof.heated_constructs.HeatedConstructs.MOD_ID;
import static asof.heated_constructs.registry.ModBlocks.HEAT_LEVEL;

@ParametersAreNonnullByDefault
public class ShuntDepotRenderer implements BlockEntityRenderer<ShuntDepotBlockEntity> {


    private final ItemRenderer itemRenderer;
    private final BlockEntityRenderDispatcher blockEntityRenderDispatcher;

    public ShuntDepotRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
        blockEntityRenderDispatcher = context.getBlockEntityRenderDispatcher();
    }

    static ModelResourceLocation plateModelLocation = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(MOD_ID,"block/pieces/shunt_depot_segment"));
    public static void collectModels(ArrayList<ModelResourceLocation> list){
        list.add(plateModelLocation);
    }

    @Override
    public void render(ShuntDepotBlockEntity entity, float v, PoseStack pose, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();

        HeatLevel heatLevel = entity.getBlockState().getValue(HEAT_LEVEL);
        BakedModel plate = mc.getModelManager().getModel(plateModelLocation);

        double speedMult = switch(heatLevel){
            case FROZEN -> 2;
            case CHILLED -> 1;
            case UNHEATED -> 0;
            case HEATED -> 1;
            case SMOLDERING -> 1.5;
            case GLOWING -> 2;
        };

        pose.pushPose();

        float f = 1.0f;
        pose.pushPose();
        pose.translate(0,0,0);

        VertexConsumer vertexConsumer = bufferSource.getBuffer(RenderType.CUTOUT);


        pose.popPose();

        pose.translate(0, 13f/16f, 0);


        Direction dir = entity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);

        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(switch (dir){
            case NORTH ->0;
            case WEST -> 90;
            case SOUTH -> 180;
            case EAST -> 270;
            default -> 45;
        }));
        pose.translate(0, -0.5, 0);

        Random random = new Random();

        pose.translate(0, 0,-0.25-0.125);
        for(int l = 0; l<4; l++){
            random.setSeed(entity.getBlockPos().asLong()+l);
            pose.pushPose();
            double t = entity.getLevel().getGameTime()*0.025 * speedMult + l*0.25;

            t = (t % 1 + 1) % 1;

            double yPos = Math.abs(Math.sin(t * Math.TAU));
            pose.translate(0, Math.pow(Math.sin(Math.pow(t,0.5) * Math.PI), 4) * 0.0625 * speedMult, l * 0.25);
            mc.getBlockRenderer().getModelRenderer().renderModel(
                    pose.last(),vertexConsumer,entity.getBlockState(),plate,
                    f,f,f,
                    packedLight,packedOverlay, ModelData.EMPTY, RenderType.CUTOUT
            );

            pose.translate(0,0.5f/16f,0);

            ItemStack item = entity.items.get(l);
            RenderHelpers.RenderItemPile(itemRenderer,random,item,item.getCount(),pose,bufferSource,packedLight,packedOverlay);
            pose.popPose();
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
