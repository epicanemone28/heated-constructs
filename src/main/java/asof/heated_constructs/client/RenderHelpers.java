package asof.heated_constructs.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.Random;

public class RenderHelpers {
    public static void RenderItemPile(ItemRenderer itemRenderer, Random random, ItemStack item, int count, PoseStack pose, MultiBufferSource bufferSource, int packedLight, int packedOverlay){
        pose.pushPose();

        if(item.getItem() instanceof BlockItem blockItem){
            pose.translate(0, 1.0/16, 0);
            pose.scale(0.25f,0.25f,0.25f);
            AABB bounds =  blockItem.getBlock().defaultBlockState().getShape(Minecraft.getInstance().level, BlockPos.ZERO).bounds();
            pose.translate(0,-bounds.minY, 0);
            double stepSize = bounds.maxY - bounds.minY;
            for (int i = 0; i < count; i++) {
                itemRenderer.renderStatic(
                        item, ItemDisplayContext.NONE,packedLight,packedOverlay,
                        pose,bufferSource,null,-1
                );

                pose.translate(0, stepSize, 0);
                pose.mulPose(Axis.YP.rotationDegrees(random.nextFloat(360)));
            }
        }else{
            pose.scale(0.5f,0.5f,0.5f);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            for (int i = 0; i < count; i++) {
                itemRenderer.renderStatic(
                        item, ItemDisplayContext.FIXED,packedLight,packedOverlay,
                        pose,bufferSource,null,-1
                );
                pose.translate(0, 0, 1.0/16);
                pose.mulPose(Axis.ZP.rotationDegrees(random.nextFloat(360)));
            }
        }


        pose.popPose();
    }
}
