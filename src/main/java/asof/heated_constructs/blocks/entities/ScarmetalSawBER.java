package asof.heated_constructs.blocks.entities;

import asof.heated_constructs.HeatLevel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.ParametersAreNonnullByDefault;

import java.util.ArrayList;
import java.util.HashMap;

import static asof.heated_constructs.HeatedConstructs.MODID;
import static asof.heated_constructs.RegisterMisc.heatLevelProperty;

@ParametersAreNonnullByDefault
public class ScarmetalSawBER implements BlockEntityRenderer<ScarmetalSawBlockEntity> {


    private final ItemRenderer itemRenderer;
    public ScarmetalSawBER(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    static HashMap<HeatLevel, ModelResourceLocation> sawModels = HeatLevel.getVariants(ResourceLocation.fromNamespaceAndPath(MODID,"block/saw"));

    public static void collectModels(ArrayList<ModelResourceLocation> list){
        list.addAll(sawModels.values());
    }

    @Override
    public void render(ScarmetalSawBlockEntity entity, float v, PoseStack pose, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();

        HeatLevel heatLevel = entity.getBlockState().getValue(heatLevelProperty);
        BakedModel saw = Minecraft.getInstance().getModelManager().getModel(sawModels.get(heatLevel));

        Level level = entity.getLevel();
        BlockPos pos = entity.getBlockPos();
        Vec3 flingDir = entity.getFlingDirection();
        ItemStack item = entity.items.get(0);

        if(!item.isEmpty()){
            ItemParticleOption particleOption = new ItemParticleOption(ParticleTypes.ITEM,item);

            level.addParticle(particleOption,
                    pos.getX()+0.5,pos.getY()+1,pos.getZ()+0.5,
                    0 + flingDir.x*0.3 + level.random.nextDouble()*0.1-0.05,
                    level.random.nextDouble()*0.3+0.1,
                    0 + flingDir.z*0.3 + level.random.nextDouble()*0.1-0.05
            );
        }

        int speedMult = switch(heatLevel){
            case UNHEATED -> 0;
            case HEATED -> 2;
            case SMOLDERING -> 6;
            case GLOWING -> 16;
        };

        pose.pushPose();

        pose.translate(0.0, 5f/16f, 0.0);
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(switch (entity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)){
            case NORTH ->0;
            case WEST -> 90;
            case SOUTH -> 180;
            case EAST -> 270;
            default -> 45;
        }));
        pose.mulPose(Axis.XP.rotationDegrees(entity.getLevel().getDayTime() * speedMult));
        pose.translate(-0.5, -0.5, -0.5);
        VertexConsumer vertexConsumer = bufferSource.getBuffer(RenderType.CUTOUT);
        float f = 1.0f;
        mc.getBlockRenderer().getModelRenderer().renderModel(
                pose.last(),vertexConsumer,null,saw,
                f,f,f,
                packedLight,packedOverlay, ModelData.EMPTY, RenderType.CUTOUT
        );

        pose.popPose();

        pose.pushPose();

        pose.translate(0.5, 0.9, 0.5);

        for (int i = 0; i < Math.ceil(Math.log(item.getCount())+1); i++) {
            itemRenderer.renderStatic(
                    item,ItemDisplayContext.GROUND,packedLight,packedOverlay,
                    pose,bufferSource,null,-1
            );
            pose.translate(0, 0.15, 0.0);
        }


        pose.popPose();
    }
}
