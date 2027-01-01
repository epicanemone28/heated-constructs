package asof.heated_constructs.client.util;

import asof.heated_constructs.network.fluid.FlowDirection;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.textures.FluidSpriteCache;

import org.joml.Matrix4f;

import java.util.Random;

public class RenderHelpers {
    // assuming that it is currently pointed towards +Z, rotates the context such that it points in
    // the given axis
    public static void rotateToAxis(
            PoseStack poseStack,
            Direction.Axis axis
    ) {
        poseStack.translate(0.5, 0.5, 0.5);
        switch (axis) {
            case X -> poseStack.mulPose(Axis.YP.rotationDegrees(90));
            case Y -> poseStack.mulPose(Axis.XN.rotationDegrees(90));
            case Z -> {}
        }
        poseStack.translate(-0.5, -0.5, -0.5);
    }

    // assuming that it is currently pointed towards north, rotates the context such that it points
    // in the given direction
    public static void rotateToDir(
            PoseStack poseStack,
            Direction facing
    ) {
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(
                Axis.YP.rotationDegrees(
                        switch (facing) {
                            case NORTH -> 0;
                            case WEST -> 90;
                            case SOUTH -> 180;
                            case EAST -> 270;
                            default -> 45;
                        }));
        poseStack.translate(-0.5, -0.5, -0.5);
    }

    public static void rotateToCameraFromAxis(
            PoseStack poseStack,
            Camera camera,
            Direction.Axis axis,
            Vec3 center
    ) {
        // Project the camera into the local XY plane after rotateToAxis. The quad faces +X.
        Vec3 offset = camera.getPosition().subtract(center);
        double angle =
                switch (axis) {
                    case X -> Math.atan2(offset.y, -offset.z);
                    case Y -> Math.atan2(-offset.z, offset.x);
                    case Z -> Math.atan2(offset.y, offset.x);
                };
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(Axis.ZP.rotation((float) angle));
        poseStack.translate(-0.5, -0.5, -0.5);
    }

    public static void rotateToCameraFromDir(
            PoseStack poseStack,
            Camera camera,
            Direction facing,
            Vec3 center
    ) {
        Vec3 cam = camera.getPosition();
        double angle =
                switch (facing) {
                    case DOWN, UP -> 0.0;

                    case NORTH -> Math.PI - Math.atan2(cam.y - center.y, cam.z - center.z);
                    case SOUTH -> Math.atan2(cam.y - center.y, cam.z - center.z);
                    case WEST -> Math.PI - Math.atan2(cam.y - center.y, cam.x - center.x);
                    case EAST -> Math.atan2(cam.y - center.y, cam.x - center.x);
                };
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(Axis.XP.rotation((float) angle));
        poseStack.translate(-0.5, -0.5, -0.5);
    }

    public static void RenderItemPile(
            ItemRenderer itemRenderer,
            Random random,
            ItemStack item,
            int count,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        poseStack.pushPose();

        if (item.getItem() instanceof BlockItem blockItem) {
            poseStack.translate(0, 1.0 / 16, 0);
            poseStack.scale(0.25f, 0.25f, 0.25f);
            AABB bounds =
                    blockItem
                            .getBlock()
                            .defaultBlockState()
                            .getShape(Minecraft.getInstance().level, BlockPos.ZERO)
                            .bounds();
            poseStack.translate(0, -bounds.minY, 0);
            double stepSize = bounds.maxY - bounds.minY;
            for (int i = 0; i < count; i++) {
                itemRenderer.renderStatic(
                        item,
                        ItemDisplayContext.NONE,
                        packedLight,
                        packedOverlay,
                        poseStack,
                        bufferSource,
                        null,
                        -1);

                poseStack.translate(0, stepSize, 0);
                poseStack.mulPose(Axis.YP.rotationDegrees(random.nextFloat(360)));
            }
        } else {
            poseStack.scale(0.5f, 0.5f, 0.5f);
            poseStack.mulPose(Axis.XP.rotationDegrees(-90));
            for (int i = 0; i < count; i++) {
                itemRenderer.renderStatic(
                        item,
                        ItemDisplayContext.FIXED,
                        packedLight,
                        packedOverlay,
                        poseStack,
                        bufferSource,
                        null,
                        -1);
                poseStack.translate(0, 0, 1.0 / 16);
                poseStack.mulPose(Axis.ZP.rotationDegrees(random.nextFloat(360)));
            }
        }

        poseStack.popPose();
    }

    /** Draws a single camera-facing fluid surface in the tube's local coordinate system. */
    public static void drawFluidTube(
            VertexConsumer builder,
            PoseStack poseStack,
            int packedOverlay,
            int packedLight,
            BlockEntity entity,
            Fluid fluid,
            FlowDirection flowDirection,
            float radius
    ) {
        if (fluid == Fluids.EMPTY) {
            return;
        }

        FluidState state = fluid.defaultFluidState();
        TextureAtlasSprite[] sprites = FluidSpriteCache.getFluidSprites(entity.getLevel(), entity.getBlockPos(), state);
        boolean moving = flowDirection == FlowDirection.POSITIVE || flowDirection == FlowDirection.NEGATIVE;
        TextureAtlasSprite sprite = moving && sprites[1] != null ? sprites[1] : sprites[0];
        int color = IClientFluidTypeExtensions.of(fluid).getTintColor(state, entity.getLevel(), entity.getBlockPos());
        float scale = moving ? 0.5f : 1f;
        float u0 = sprite.getU(0), u1 = sprite.getU(scale * radius * 2);
        float v0 = sprite.getV(0), v1 = sprite.getV(scale);

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        if (flowDirection == FlowDirection.NEGATIVE) {
            poseStack.mulPose(Axis.XP.rotationDegrees(180));
        }
        PoseStack.Pose face = poseStack.last();
        builder.addVertex(face, 0, -radius, -0.5f)
                .setColor(color)
                .setUv(u0, v0)
                .setLight(packedLight)
                .setNormal(face, 1, 0, 0);
        builder.addVertex(face, 0, radius, -0.5f)
                .setColor(color)
                .setUv(u1, v0)
                .setLight(packedLight)
                .setNormal(face, 1, 0, 0);
        builder.addVertex(face, 0, radius, 0.5f)
                .setColor(color)
                .setUv(u1, v1)
                .setLight(packedLight)
                .setNormal(face, 1, 0, 0);
        builder.addVertex(face, 0, -radius, 0.5f)
                .setColor(color)
                .setUv(u0, v1)
                .setLight(packedLight)
                .setNormal(face, 1, 0, 0);
        poseStack.popPose();
    }

    public static void drawFluidCube(
            VertexConsumer builder,
            PoseStack poseStack,
            int packedOverlay,
            int packedLight,
            BlockEntity entity,
            Fluid fluid,
            float fill,
            AABB area
    ) {
        if (fluid == Fluids.EMPTY) {
            return;
        }

        TextureAtlasSprite[] sprites =
                FluidSpriteCache.getFluidSprites(
                        entity.getLevel(), entity.getBlockPos(), fluid.defaultFluidState());
        TextureAtlasSprite still = sprites[0];
        TextureAtlasSprite flowing = sprites[1];
        TextureAtlasSprite fluidOverlay = sprites[2];

        int color = -1;

        if (fluid == Fluids.WATER) {
            color = FastColor.ARGB32.opaque(BiomeColors.getAverageWaterColor(entity.getLevel(), entity.getBlockPos()));
        }

        float minX = (float) area.minX / 16f;
        float maxX = (float) area.maxX / 16f;
        float minY = (float) area.minY / 16f;
        float maxY = (float) area.maxY / 16f;
        float minZ = (float) area.minZ / 16f;
        float maxZ = (float) area.maxZ / 16f;

        float minU = still.getU(minX);
        float maxU = still.getU(maxX);
        float minV = still.getV(minZ);
        float maxV = still.getV(maxZ);

        float surfaceY = (minY) + (maxY - minY) * fill;

        Matrix4f matrix = poseStack.last().pose();
        builder.addVertex(matrix, maxX, surfaceY, minZ)
                .setUv(minU, minV)
                .setOverlay(packedOverlay)
                .setLight(packedLight)
                .setNormal(0, 1, 0)
                .setColor(color);
        builder.addVertex(matrix, minX, surfaceY, minZ)
                .setUv(maxU, minV)
                .setOverlay(packedOverlay)
                .setLight(packedLight)
                .setNormal(0, 1, 0)
                .setColor(color);
        builder.addVertex(matrix, minX, surfaceY, maxZ)
                .setUv(maxU, maxV)
                .setOverlay(packedOverlay)
                .setLight(packedLight)
                .setNormal(0, 1, 0)
                .setColor(color);
        builder.addVertex(matrix, maxX, surfaceY, maxZ)
                .setUv(minU, maxV)
                .setOverlay(packedOverlay)
                .setLight(packedLight)
                .setNormal(0, 1, 0)
                .setColor(color);

        for (float[] c :
                new float[][] {
                    {maxX, minZ, minX, minZ, 1, 0},
                    {minX, minZ, minX, maxZ, 0, 1},
                    {minX, maxZ, maxX, maxZ, -1, 0},
                    {maxX, maxZ, maxX, minZ, 0, -1}
                }) {
            minU = flowing.getU(c[0] == c[2] ? c[1] / 2 : c[0] / 2);
            maxU = flowing.getU(c[0] == c[2] ? c[3] / 2 : c[2] / 2);
            minV = flowing.getV(minY / 2);
            maxV = flowing.getV(surfaceY / 2);

            builder.addVertex(matrix, c[2], surfaceY, c[3])
                    .setUv(minU, minV)
                    .setOverlay(packedOverlay)
                    .setLight(packedLight)
                    .setNormal(c[4], 0, c[5])
                    .setColor(color);
            builder.addVertex(matrix, c[0], surfaceY, c[1])
                    .setUv(maxU, minV)
                    .setOverlay(packedOverlay)
                    .setLight(packedLight)
                    .setNormal(c[4], 0, c[5])
                    .setColor(color);
            builder.addVertex(matrix, c[0], minY, c[1])
                    .setUv(maxU, maxV)
                    .setOverlay(packedOverlay)
                    .setLight(packedLight)
                    .setNormal(c[4], 0, c[5])
                    .setColor(color);
            builder.addVertex(matrix, c[2], minY, c[3])
                    .setUv(minU, maxV)
                    .setOverlay(packedOverlay)
                    .setLight(packedLight)
                    .setNormal(c[4], 0, c[5])
                    .setColor(color);
        }
    }
}
