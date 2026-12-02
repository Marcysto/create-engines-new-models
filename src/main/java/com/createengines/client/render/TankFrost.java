package com.createengines.client.render;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.createengines.CreateEngines;
import com.createengines.registry.CEFluids;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Frost on the outside of a Create fluid tank that holds liquid nitrous oxide. Cosmetic only: it reads the tank and changes
 * nothing, and no mixin touches Create. A scan every second finds the cold tanks near the camera (at most {@link #MAX_TANKS}),
 * and each is drawn as a translucent rime over its outside up to the liquid's level. Frost builds up and melts back over a few
 * seconds ({@link FrostLevel}). A tank that holds any other fluid is never drawn on.
 */
public final class TankFrost {

	/** Most tanks wearing frost at once, so a huge tank bank cannot slow the frame. The nearest are kept. */
	public static final int MAX_TANKS = 24;
	/** How far from the camera, in chunks, tanks are looked for. */
	private static final int SCAN_CHUNKS = 5;
	private static final int SCAN_EVERY = 20;
	private static final ResourceLocation TEXTURE = CreateEngines.asResource("textures/block/frost.png");
	/** Frost stands this far off the tank, so it does not fight its faces. */
	private static final double LIFT = 0.012;

	private record Cold(BlockPos controller, int width, int height, float fill) {
	}

	/** One tank's frost: its level and the game time it was last stepped. */
	private static final class Rime {
		float level;
		float stamp = -1;
		boolean cold;
		int width = 1, height = 1;
		float fill;
	}

	private static final Map<BlockPos, Rime> RIME = new HashMap<>();
	private static int countdown;

	/** Whether a tank's contents are liquid nitrous oxide (and only that). */
	public static boolean isNitrous(FluidStack stack) {
		return !stack.isEmpty() && stack.getFluid()
			.isSame(CEFluids.NITROUS_OXIDE.get());
	}

	public static void onClientTick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null || minecraft.player == null) {
			RIME.clear();
			return;
		}
		if (--countdown > 0)
			return;
		countdown = SCAN_EVERY;
		scan(level, minecraft.player.position());
	}

	private static void scan(ClientLevel level, Vec3 eye) {
		List<Cold> found = new ArrayList<>();
		ChunkPos centre = new ChunkPos(BlockPos.containing(eye));
		for (int dx = -SCAN_CHUNKS; dx <= SCAN_CHUNKS; dx++)
			for (int dz = -SCAN_CHUNKS; dz <= SCAN_CHUNKS; dz++) {
				LevelChunk chunk = level.getChunkSource()
					.getChunk(centre.x + dx, centre.z + dz, false);
				if (chunk == null)
					continue;
				for (BlockEntity be : chunk.getBlockEntities()
					.values())
					if (be instanceof FluidTankBlockEntity tank && tank.isController() && isNitrous(tank.getTankInventory()
						.getFluid()))
						found.add(new Cold(tank.getBlockPos(), tank.getWidth(), tank.getHeight(), tank.getFillState()));
			}
		found.sort((a, b) -> Double.compare(a.controller.distToCenterSqr(eye), b.controller.distToCenterSqr(eye)));
		for (Rime rime : RIME.values())
			rime.cold = false;
		for (Cold cold : found.subList(0, Math.min(MAX_TANKS, found.size()))) {
			Rime rime = RIME.computeIfAbsent(cold.controller, k -> new Rime());
			rime.cold = true;
			rime.width = cold.width;
			rime.height = cold.height;
			rime.fill = cold.fill;
		}
	}

	public static void onRender(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || RIME.isEmpty())
			return;
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null)
			return;
		float now = level.getGameTime() + event.getPartialTick()
			.getGameTimeDeltaPartialTick(false);
		Vec3 camera = event.getCamera()
			.getPosition();
		PoseStack pose = event.getPoseStack();
		MultiBufferSource.BufferSource buffers = minecraft.renderBuffers()
			.bufferSource();
		RenderType type = RenderType.entityTranslucentCull(TEXTURE);
		VertexConsumer out = null;
		List<BlockPos> gone = new ArrayList<>();
		for (var entry : RIME.entrySet()) {
			Rime rime = entry.getValue();
			rime.level = FrostLevel.step(rime.level, rime.cold, rime.stamp < 0 ? 0 : now - rime.stamp);
			rime.stamp = now;
			if (rime.level <= 0 && !rime.cold) {
				gone.add(entry.getKey());
				continue;
			}
			float alpha = FrostLevel.alpha(rime.level);
			if (alpha <= 0.01f || rime.fill <= 0.01f)
				continue;
			if (out == null)
				out = buffers.getBuffer(type);
			BlockPos at = entry.getKey();
			BlockPos mid = at.above(rime.height / 2);
			int light = LightTexture.pack(level.getBrightness(LightLayer.BLOCK, mid), level.getBrightness(LightLayer.SKY, mid));
			box(pose, out, at.getX() - camera.x - LIFT, at.getY() - camera.y - LIFT, at.getZ() - camera.z - LIFT,
				rime.width + 2 * LIFT, rime.height * Math.min(1, rime.fill) + 2 * LIFT, rime.width + 2 * LIFT, alpha, light);
		}
		gone.forEach(RIME::remove);
		if (out != null)
			buffers.endBatch(type);
	}

	/** The side faces and the top of a box, a texture tile to every block, facing outward. */
	private static void box(PoseStack pose, VertexConsumer out, double x, double y, double z, double w, double h, double d,
		float alpha, int light) {
		PoseStack.Pose m = pose.last();
		float x0 = (float) x, y0 = (float) y, z0 = (float) z, x1 = (float) (x + w), y1 = (float) (y + h), z1 = (float) (z + d);
		float tw = (float) w, th = (float) h, td = (float) d;
		// north, south, west, east, top
		quad(m, out, alpha, light, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, tw, th, 0, 0, -1);
		quad(m, out, alpha, light, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, tw, th, 0, 0, 1);
		quad(m, out, alpha, light, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, td, th, -1, 0, 0);
		quad(m, out, alpha, light, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, td, th, 1, 0, 0);
		quad(m, out, alpha, light, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, tw, td, 0, 1, 0);
	}

	private static void quad(PoseStack.Pose m, VertexConsumer out, float alpha, int light, float ax, float ay, float az, float bx,
		float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float uSpan, float vSpan, float nx, float ny,
		float nz) {
		vertex(m, out, alpha, light, ax, ay, az, 0, vSpan, nx, ny, nz);
		vertex(m, out, alpha, light, bx, by, bz, uSpan, vSpan, nx, ny, nz);
		vertex(m, out, alpha, light, cx, cy, cz, uSpan, 0, nx, ny, nz);
		vertex(m, out, alpha, light, dx, dy, dz, 0, 0, nx, ny, nz);
	}

	private static void vertex(PoseStack.Pose m, VertexConsumer out, float alpha, int light, float x, float y, float z, float u,
		float v, float nx, float ny, float nz) {
		out.addVertex(m, x, y, z)
			.setColor(1f, 1f, 1f, alpha)
			.setUv(u, v)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(light)
			.setNormal(m, nx, ny, nz);
	}

	private TankFrost() {
	}
}
