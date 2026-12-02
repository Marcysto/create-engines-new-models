package com.createengines.client.render;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.createengines.CreateEngines;
import com.createengines.registry.CEFluids;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.PipeConnection;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * Frost on the outside of Create fluid tanks and pipes that hold liquid nitrous oxide. Cosmetic only: it reads them and changes
 * nothing, and no mixin touches Create. A scan every second finds the cold tanks and pipes near the player (at most
 * {@link #MAX_TANKS} tanks and {@link #MAX_PIPES} pipes, nearest first) and each is drawn with a translucent rime: a tank over
 * its sides and top up to the liquid's level, a pipe over its body and arms ({@link FrostShape}). Frost builds up and melts back
 * over a few seconds ({@link FrostLevel}). Anything holding another fluid is never drawn on.
 */
public final class ColdFrost {

	/** Most tanks wearing frost at once, so a huge tank bank cannot slow the frame. */
	public static final int MAX_TANKS = 24;
	/** Most pipe blocks wearing frost at once. */
	public static final int MAX_PIPES = 128;
	/** How far from the player, in chunks, tanks and pipes are looked for. */
	private static final int SCAN_CHUNKS = 5;
	private static final int SCAN_EVERY = 20;
	private static final ResourceLocation TEXTURE = CreateEngines.asResource("textures/block/frost.png");

	private record Cold(BlockPos pos, List<FrostShape.Box> boxes) {
	}

	/** One block's frost: its level, the game time it was last stepped, and what it covers. */
	private static final class Rime {
		float level;
		float stamp = -1;
		boolean cold;
		List<FrostShape.Box> boxes = List.of();
	}

	private static final Map<BlockPos, Rime> RIME = new HashMap<>();
	private static int countdown;

	private ColdFrost() {
	}

	private static boolean isNitrous(FluidStack stack) {
		return CEFluids.isNitrous(stack);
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
		List<Cold> tanks = new ArrayList<>();
		List<Cold> pipes = new ArrayList<>();
		ChunkPos centre = new ChunkPos(BlockPos.containing(eye));
		for (int dx = -SCAN_CHUNKS; dx <= SCAN_CHUNKS; dx++)
			for (int dz = -SCAN_CHUNKS; dz <= SCAN_CHUNKS; dz++) {
				LevelChunk chunk = level.getChunkSource()
					.getChunk(centre.x + dx, centre.z + dz, false);
				if (chunk == null)
					continue;
				for (BlockEntity be : chunk.getBlockEntities()
					.values()) {
					if (be instanceof FluidTankBlockEntity tank) {
						if (tank.isController() && isNitrous(tank.getTankInventory()
							.getFluid()))
							tanks.add(new Cold(tank.getBlockPos(),
								List.of(FrostShape.tank(tank.getWidth(), tank.getHeight(), tank.getFillState()))));
					} else if (be instanceof FluidPipeBlockEntity || be instanceof StraightPipeBlockEntity) {
						Set<FrostShape.Face> arms = coldArms(be);
						if (arms != null)
							pipes.add(new Cold(be.getBlockPos(), FrostShape.pipe(arms)));
					}
				}
			}
		for (Rime rime : RIME.values())
			rime.cold = false;
		keep(tanks, MAX_TANKS, eye);
		keep(pipes, MAX_PIPES, eye);
	}

	/** The sides a pipe connects on if nitrous flows in it anywhere, or null if it carries none. */
	private static Set<FrostShape.Face> coldArms(BlockEntity pipe) {
		FluidTransportBehaviour transport = BlockEntityBehaviour.get(pipe, FluidTransportBehaviour.TYPE);
		if (transport == null || transport.interfaces == null)
			return null;
		boolean cold = false;
		Set<FrostShape.Face> arms = EnumSet.noneOf(FrostShape.Face.class);
		for (Map.Entry<Direction, PipeConnection> side : transport.interfaces.entrySet()) {
			arms.add(FrostShape.Face.values()[side.getKey()
				.ordinal()]);
			PipeConnection.Flow flow = transport.getFlow(side.getKey());
			if (flow != null && isNitrous(flow.fluid))
				cold = true;
		}
		return cold ? arms : null;
	}

	private static void keep(List<Cold> found, int most, Vec3 eye) {
		found.sort((a, b) -> Double.compare(a.pos.distToCenterSqr(eye), b.pos.distToCenterSqr(eye)));
		for (Cold cold : found.subList(0, Math.min(most, found.size()))) {
			Rime rime = RIME.computeIfAbsent(cold.pos, k -> new Rime());
			rime.cold = true;
			rime.boxes = cold.boxes;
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
			if (alpha <= 0.01f)
				continue;
			if (out == null)
				out = buffers.getBuffer(type);
			BlockPos at = entry.getKey();
			int light = LightTexture.pack(level.getBrightness(LightLayer.BLOCK, at), level.getBrightness(LightLayer.SKY, at));
			double ox = at.getX() - camera.x, oy = at.getY() - camera.y, oz = at.getZ() - camera.z;
			for (FrostShape.Box box : rime.boxes)
				if (box.y1() - box.y0() > 2 * FrostShape.LIFT + 0.01)
					draw(pose.last(), out, box, ox, oy, oz, alpha, light);
		}
		gone.forEach(RIME::remove);
		if (out != null)
			buffers.endBatch(type);
	}

	/** The box's drawn faces, a texture tile to every block, facing outward. */
	private static void draw(PoseStack.Pose m, VertexConsumer out, FrostShape.Box b, double ox, double oy, double oz, float alpha,
		int light) {
		float x0 = (float) (b.x0() + ox), y0 = (float) (b.y0() + oy), z0 = (float) (b.z0() + oz);
		float x1 = (float) (b.x1() + ox), y1 = (float) (b.y1() + oy), z1 = (float) (b.z1() + oz);
		// UVs are world-sized, so a tile is one block whatever the box's size
		float u0x = (float) b.x0(), u1x = (float) b.x1(), u0y = (float) b.y0(), u1y = (float) b.y1(), u0z = (float) b.z0(),
			u1z = (float) b.z1();
		if (b.draws(FrostShape.Face.NORTH))
			quad(m, out, alpha, light, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, u0x, u1x, u0y, u1y, 0, 0, -1);
		if (b.draws(FrostShape.Face.SOUTH))
			quad(m, out, alpha, light, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, u0x, u1x, u0y, u1y, 0, 0, 1);
		if (b.draws(FrostShape.Face.WEST))
			quad(m, out, alpha, light, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, u0z, u1z, u0y, u1y, -1, 0, 0);
		if (b.draws(FrostShape.Face.EAST))
			quad(m, out, alpha, light, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, u0z, u1z, u0y, u1y, 1, 0, 0);
		if (b.draws(FrostShape.Face.UP))
			quad(m, out, alpha, light, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, u0x, u1x, u0z, u1z, 0, 1, 0);
		if (b.draws(FrostShape.Face.DOWN))
			quad(m, out, alpha, light, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, u0x, u1x, u0z, u1z, 0, -1, 0);
	}

	private static void quad(PoseStack.Pose m, VertexConsumer out, float alpha, int light, float ax, float ay, float az, float bx,
		float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float u0, float u1, float v0, float v1,
		float nx, float ny, float nz) {
		vertex(m, out, alpha, light, ax, ay, az, u0, v1, nx, ny, nz);
		vertex(m, out, alpha, light, bx, by, bz, u1, v1, nx, ny, nz);
		vertex(m, out, alpha, light, cx, cy, cz, u1, v0, nx, ny, nz);
		vertex(m, out, alpha, light, dx, dy, dz, u0, v0, nx, ny, nz);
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
}
