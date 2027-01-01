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
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.textures.FluidSpriteCache;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import org.joml.Matrix4f;

import java.util.Random;

public class RenderHelpers {
	// assuming that it is currently pointed towards +Z, rotates the context such that it points in the given axis
	public static void rotateToAxis(PoseStack pose, Direction.Axis axis) {
		pose.translate(0.5, 0.5, 0.5);
		switch (axis) {
			case X -> pose.mulPose(Axis.YP.rotationDegrees(90));
			case Y -> pose.mulPose(Axis.XN.rotationDegrees(90));
			case Z -> {
			}
		}
		pose.translate(-0.5, -0.5, -0.5);
	}

	// assuming that it is currently pointed towards north, rotates the context such that it points in the given direction
	public static void rotateToDir(PoseStack pose, Direction facing) {
		pose.translate(0.5, 0.5, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(switch (facing) {
			case NORTH -> 0;
			case WEST -> 90;
			case SOUTH -> 180;
			case EAST -> 270;
			default -> 45;
		}));
		pose.translate(-0.5, -0.5, -0.5);
	}

	public static void rotateToCameraFromAxis(PoseStack pose, Camera camera, Direction.Axis axis, Vec3 center) {
		Vec3 cam = camera.getPosition();
		double angle = switch (axis) {
			case X -> -Math.atan2(cam.y - center.y, cam.z - center.z);
			case Y -> Math.PI - Math.atan2(cam.z - center.z, cam.x - center.x);
			case Z -> Math.PI + Math.atan2(cam.y - center.y, cam.x - center.x);
		};
		pose.translate(0.5, 0.5, 0.5);
		pose.mulPose(Axis.ZP.rotation((float) angle));
		pose.translate(-0.5, -0.5, -0.5);
	}

	public static void rotateToCameraFromDir(PoseStack pose, Camera camera, Direction facing, Vec3 center) {
		Vec3 cam = camera.getPosition();
		double angle = switch (facing) {
			case DOWN, UP -> 0.0;

			case NORTH -> Math.PI - Math.atan2(cam.y - center.y, cam.z - center.z);
			case SOUTH -> Math.atan2(cam.y - center.y, cam.z - center.z);
			case WEST -> Math.PI - Math.atan2(cam.y - center.y, cam.x - center.x);
			case EAST -> Math.atan2(cam.y - center.y, cam.x - center.x);
		};
		pose.translate(0.5, 0.5, 0.5);
		pose.mulPose(Axis.XP.rotation((float) angle));
		pose.translate(-0.5, -0.5, -0.5);
	}

	public static void RenderItemPile(ItemRenderer itemRenderer, Random random, ItemStack item, int count, PoseStack pose, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
		pose.pushPose();

		if (item.getItem() instanceof BlockItem blockItem) {
			pose.translate(0, 1.0 / 16, 0);
			pose.scale(0.25f, 0.25f, 0.25f);
			AABB bounds = blockItem.getBlock().defaultBlockState().getShape(Minecraft.getInstance().level, BlockPos.ZERO).bounds();
			pose.translate(0, -bounds.minY, 0);
			double stepSize = bounds.maxY - bounds.minY;
			for (int i = 0; i < count; i++) {
				itemRenderer.renderStatic(
						item, ItemDisplayContext.NONE, packedLight, packedOverlay,
						pose, bufferSource, null, -1
				);

				pose.translate(0, stepSize, 0);
				pose.mulPose(Axis.YP.rotationDegrees(random.nextFloat(360)));
			}
		} else {
			pose.scale(0.5f, 0.5f, 0.5f);
			pose.mulPose(Axis.XP.rotationDegrees(-90));
			for (int i = 0; i < count; i++) {
				itemRenderer.renderStatic(
						item, ItemDisplayContext.FIXED, packedLight, packedOverlay,
						pose, bufferSource, null, -1
				);
				pose.translate(0, 0, 1.0 / 16);
				pose.mulPose(Axis.ZP.rotationDegrees(random.nextFloat(360)));
			}
		}


		pose.popPose();
	}


	// TODO: reimplement awesome billboarded fluids!! they already worked and it looked nice.. i think there's something you could do with the glass to improve visibility tbh
	public static void drawFluidTube(VertexConsumer builder, PoseStack pose, int overlay, int light, BlockEntity entity, Fluid fluid, FlowDirection flowDirection, float radius) {
		if (fluid == Fluids.EMPTY) {
			return;
		}

		var state = fluid.defaultFluidState();
		var sprites = FluidSpriteCache.getFluidSprites(entity.getLevel(), entity.getBlockPos(), state);
		boolean moving = flowDirection == FlowDirection.POSITIVE || flowDirection == FlowDirection.NEGATIVE;
		var sprite = moving && sprites[1] != null ? sprites[1] : sprites[0];
		int color = IClientFluidTypeExtensions.of(fluid).getTintColor(state, entity.getLevel(), entity.getBlockPos());
		float scale = moving ? 0.5f : 1f;
		float u0 = sprite.getU(0), u1 = sprite.getU(scale * radius * 2);
		float v0 = sprite.getV(0), v1 = sprite.getV(scale);

		pose.pushPose();
		pose.translate(0.5, 0.5, 0.5);
		if (flowDirection == FlowDirection.NEGATIVE) pose.mulPose(Axis.XP.rotationDegrees(180));
		for (int side = 0; side < 4; side++) {
			var face = pose.last();
			builder.addVertex(face, radius, -radius, -0.5f).setColor(color).setUv(u0, v0).setLight(light).setNormal(face, 1, 0, 0);
			builder.addVertex(face, radius, radius, -0.5f).setColor(color).setUv(u1, v0).setLight(light).setNormal(face, 1, 0, 0);
			builder.addVertex(face, radius, radius, 0.5f).setColor(color).setUv(u1, v1).setLight(light).setNormal(face, 1, 0, 0);
			builder.addVertex(face, radius, -radius, 0.5f).setColor(color).setUv(u0, v1).setLight(light).setNormal(face, 1, 0, 0);
			pose.mulPose(Axis.ZP.rotationDegrees(90));
		}
		pose.popPose();
	}

	public static void drawFluidCube(VertexConsumer builder, PoseStack pose, int overlay, int light, BlockEntity entity, Fluid fluid, float fill, AABB area) {
		if (fluid == Fluids.EMPTY) {
			return;
		}

		TextureAtlasSprite[] sprites = FluidSpriteCache.getFluidSprites(entity.getLevel(), entity.getBlockPos(), fluid.defaultFluidState());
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

		Matrix4f matrix = pose.last().pose();
		builder.addVertex(matrix, maxX, surfaceY, minZ).setUv(minU, minV).setOverlay(overlay).setLight(light).setNormal(0, 1, 0).setColor(color);
		builder.addVertex(matrix, minX, surfaceY, minZ).setUv(maxU, minV).setOverlay(overlay).setLight(light).setNormal(0, 1, 0).setColor(color);
		builder.addVertex(matrix, minX, surfaceY, maxZ).setUv(maxU, maxV).setOverlay(overlay).setLight(light).setNormal(0, 1, 0).setColor(color);
		builder.addVertex(matrix, maxX, surfaceY, maxZ).setUv(minU, maxV).setOverlay(overlay).setLight(light).setNormal(0, 1, 0).setColor(color);

		for (float[] c : new float[][]{
				{maxX, minZ, minX, minZ, 1, 0},
				{minX, minZ, minX, maxZ, 0, 1},
				{minX, maxZ, maxX, maxZ, -1, 0},
				{maxX, maxZ, maxX, minZ, 0, -1}
		}) {
			minU = flowing.getU(c[0] == c[2] ? c[1] / 2 : c[0] / 2);
			maxU = flowing.getU(c[0] == c[2] ? c[3] / 2 : c[2] / 2);
			minV = flowing.getV(minY / 2);
			maxV = flowing.getV(surfaceY / 2);

			builder.addVertex(matrix, c[2], surfaceY, c[3]).setUv(minU, minV).setOverlay(overlay).setLight(light).setNormal(c[4], 0, c[5]).setColor(color);
			builder.addVertex(matrix, c[0], surfaceY, c[1]).setUv(maxU, minV).setOverlay(overlay).setLight(light).setNormal(c[4], 0, c[5]).setColor(color);
			builder.addVertex(matrix, c[0], minY, c[1]).setUv(maxU, maxV).setOverlay(overlay).setLight(light).setNormal(c[4], 0, c[5]).setColor(color);
			builder.addVertex(matrix, c[2], minY, c[3]).setUv(minU, maxV).setOverlay(overlay).setLight(light).setNormal(c[4], 0, c[5]).setColor(color);
		}

	}
}
