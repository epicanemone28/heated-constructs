package asof.heated_constructs.content.machine.generator.coal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.Random;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class CoalPoweredHeatGeneratorRenderer
        implements BlockEntityRenderer<CoalPoweredHeatGeneratorBlockEntity> {

    private final ItemRenderer itemRenderer;

    public CoalPoweredHeatGeneratorRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(
            CoalPoweredHeatGeneratorBlockEntity entity,
            float v,
            PoseStack pose,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {

        pose.pushPose();

        pose.translate(0.5, 16.5 / 16.0, 0.5);
        pose.scale(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.XP.rotationDegrees(-90));

        Random random = new Random();
        random.setSeed(entity.getBlockPos().asLong());

        int packedLightAbove = LevelRenderer.getLightColor(entity.getLevel(), entity.getBlockPos().above());
        ItemStack item = entity.items.get(CoalPoweredHeatGeneratorBlockEntity.cookingSlot);
        for (int i = 0; i < item.getCount(); i++) {
            itemRenderer.renderStatic(
                    item,
                    ItemDisplayContext.FIXED,
                    packedLightAbove,
                    packedOverlay,
                    pose,
                    bufferSource,
                    null,
                    -1);
            pose.translate(0, 0, 0.0625);
            pose.mulPose(Axis.ZP.rotationDegrees(random.nextFloat(360f)));
        }

        pose.popPose();
    }
}
