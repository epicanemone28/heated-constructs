package asof.heated_constructs.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.Random;

public class RenderHelpers {
    public static void RenderItemPile(ItemRenderer itemRenderer, Random random, ItemStack item, int count, PoseStack pose, MultiBufferSource bufferSource, int packedLight, int packedOverlay){
        pose.pushPose();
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
        pose.popPose();
    }
}
