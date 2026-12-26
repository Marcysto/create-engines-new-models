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

/**
 * Frost on the outside of fluid tanks (Create's and other mods') and Create pipes that hold liquid nitrous oxide. Cosmetic only:
 * it reads them and changes nothing, and no mixin touches Create. A scan five times a second finds the cold tanks
 * ({@link ColdTanks}) and pipes near the player (at most
 * {@link #MAX_TANKS} tanks and {@link #MAX_PIPES} pipes, nearest first) and each grows a see-through rime: a soft white
 * haze with crystal glints a hair above it ({@link FrostTexture}), over a tank's sides and top, strongest at the liquid, and
 * over a pipe's body and arms ({@link FrostShape}). Frost builds up from the bottom and melts back over a few seconds
 * ({@link FrostLevel}), with its opacity set at every strip edge so the front and the fade are smooth. {@code block/frost}
 * has LabPBR normal and specular maps beside it for shader packs. Anything holding another fluid is never drawn on.
 */
public final class ColdFrost {

	/** Most tanks wearing frost at once, so a huge tank bank cannot slow the frame. */
	public static final int MAX_TANKS = 24;
	/** Most pipe blocks wearing frost at once. */
	public static final int MAX_PIPES = 128;
	/** How far from the player, in chunks, tanks and pipes are looked for. */
	private static final int SCAN_CHUNKS = 5;
	private static final int SCAN_EVERY = 4;
	/** Ticks the liquid line takes to close most of the way to a new level. */
	private static final float FILL_EASE = 3;
	private static final ResourceLocation TEXTURE = CreateEngines.asResource("textures/block/frost.png");

	/**
	 * A cold block found by a scan: what is frosted, how many blocks that rises, and how full it is (negative for a pipe, which
	 * has no liquid line).
	 */
	record Cold(BlockPos pos, List<FrostShape.Box> boxes, float span, float fill) {
	}

	/** One block's frost: its level, the game time it was last stepped, and what it covers. */
	private static final class Rime {
		float level;
		double stamp = -1;
		boolean cold;
		List<FrostShape.Box> boxes = List.of();
		/** The kind of block entity frosted, so another block put in its place takes no frost from it. */
		Class<?> kind;
		float span = 1;
		float fill = -1, shownFill;
	}

	private static final Map<BlockPos, Rime> RIME = new HashMap<>();
	private static int countdown;

	private ColdFrost() {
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
		List<ColdTanks.Store> others = new ArrayList<>();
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
						Cold cold = ColdTanks.tank(tank);
						if (cold != null)
							tanks.add(cold);
					} else if (be instanceof FluidPipeBlockEntity || be instanceof StraightPipeBlockEntity) {
						Set<FrostShape.Face> arms = coldArms(be);
						if (arms != null)
							pipes.add(new Cold(be.getBlockPos(), FrostShape.pipe(arms), 1, -1));
					} else {
						ColdTanks.Store store = ColdTanks.other(level, be);
						if (store != null)
							others.add(store);
					}
				}
			}
		for (Rime rime : RIME.values())
			rime.cold = false;
		tanks.addAll(ColdTanks.join(others));
		keep(level, tanks, MAX_TANKS, eye);
		keep(level, pipes, MAX_PIPES, eye);
	}

	/** The sides a pipe connects on if nitrous flows in it anywhere, or null if it carries none. */
	private static Set<FrostShape.Face> coldArms(BlockEntity pipe) {
		FluidTransportBehaviour transport = BlockEntityBehaviour.get(pipe, FluidTransportBehaviour.TYPE);
		if (transport == null || transport.interfaces == null)
			return null;
		boolean cold = false;
		Set<FrostShape.Face> arms = EnumSet.noneOf(FrostShape.Face.class);
		for (Map.Entry<Direction, PipeConnection> side : transport.interfaces.entrySet()) {
			// Only the sides the pipe's shape really opens on are arms; the map can hold more, which drew a corner as a T
			if (!transport.canHaveFlowToward(pipe.getBlockState(), side.getKey()))
				continue;
			arms.add(FrostShape.Face.values()[side.getKey()
				.ordinal()]);
			PipeConnection.Flow flow = transport.getFlow(side.getKey());
			if (flow != null && CEFluids.isNitrous(flow.fluid))
				cold = true;
		}
		return cold ? arms : null;
	}

	private static void keep(ClientLevel level, List<Cold> found, int most, Vec3 eye) {
		found.sort((a, b) -> Double.compare(a.pos.distToCenterSqr(eye), b.pos.distToCenterSqr(eye)));
		for (Cold cold : found.subList(0, Math.min(most, found.size()))) {
			Rime rime = RIME.computeIfAbsent(cold.pos, k -> new Rime());
			rime.cold = true;
			rime.boxes = cold.boxes;
			rime.span = cold.span;
			BlockEntity there = level.getBlockEntity(cold.pos);
			rime.kind = there == null ? null : there.getClass();
			if (rime.fill < 0)
				rime.shownFill = cold.fill;
			rime.fill = cold.fill;
		}
	}

	public static void onRender(RenderLevelStageEvent event) {
		// Drawn with the solid world, not after the translucent blocks: a shader pack then lights the frost with the surface
		// under it, as it looks without one, where in its translucent pass Complementary drew the haze nearly solid white
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || RIME.isEmpty())
			return;
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null)
			return;
		// A double: in a world played for a week or two a float of the clock moves in steps of two ticks and more
		double now = level.getGameTime() + (double) event.getPartialTick()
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
			float dt = rime.stamp < 0 ? 0 : (float) (now - rime.stamp);
			rime.level = FrostLevel.step(rime.level, rime.cold, dt);
			rime.stamp = now;
			// The liquid's level is only read at each scan, so the frost line eases to it rather than jumping
			if (rime.fill >= 0)
				rime.shownFill += (rime.fill - rime.shownFill) * (1 - (float) Math.exp(-dt / FILL_EASE));
			// A broken tank or pipe, or one that joined another tank, takes its frost with it at once; only an emptied one melts
			BlockEntity there = level.getBlockEntity(entry.getKey());
			if (there == null || there.getClass() != rime.kind
				|| there instanceof FluidTankBlockEntity part && !part.isController()) {
				gone.add(entry.getKey());
				continue;
			}
			if (rime.level <= 0 && !rime.cold) {
				gone.add(entry.getKey());
				continue;
			}
			if (rime.level <= 0.01f)
				continue;
			if (out == null)
				out = buffers.getBuffer(type);
			BlockPos at = entry.getKey();
			int light = LightTexture.pack(level.getBrightness(LightLayer.BLOCK, at), level.getBrightness(LightLayer.SKY, at));
			Painter painter = new Painter(pose.last(), out, at, camera, light);
			// A tank is frosted over its whole height, strongest where the liquid is and fading out above it
			boolean tank = rime.fill >= 0;
			painter.level = rime.level;
			painter.fill = tank ? FrostLevel.plateau(rime.shownFill, rime.span) : -1f;
			painter.band = tank ? FrostLevel.fade(rime.span) : 1f;
			painter.span = rime.span;
			// The haze first, then the glints a hair above it, so from outside the glints are drawn over the haze
			for (int layer = 0; layer < FrostTexture.LAYERS; layer++)
				for (FrostShape.Box box : rime.boxes)
					if (box.y1() - box.y0() > 2 * FrostShape.LIFT + 0.01)
						painter.draw(layer == FrostTexture.GLINT ? box.grow(FrostTexture.GLINT_LIFT) : box, layer);
		}
		gone.forEach(RIME::remove);
		if (out != null)
			buffers.endBatch(type);
	}

	/** Strips to every block of height, so the frost's growth front and its fade above a tank's liquid are smooth gradients. */
	private static final int STRIPS = 8;

	/**
	 * Draws one frosted block or tank, one layer at a time. Each face is cut at block edges (a tile covers one block, and the
	 * strip cannot repeat inside a quad) and, up the sides, into strips, and the frost's opacity is set at every strip edge, so
	 * it fades smoothly from strip to strip.
	 */
	private static final class Painter {
		final PoseStack.Pose m;
		final VertexConsumer out;
		final double ox, oy, oz;
		final int bx, by, bz;
		final int light;
		float level, fill, band, span;
		int layer;

		Painter(PoseStack.Pose m, VertexConsumer out, BlockPos at, Vec3 camera, int light) {
			this.m = m;
			this.out = out;
			bx = at.getX();
			by = at.getY();
			bz = at.getZ();
			this.ox = bx - camera.x;
			this.oy = by - camera.y;
			this.oz = bz - camera.z;
			this.light = light;
		}

		void draw(FrostShape.Box box, int layer) {
			this.layer = layer;
			if (box.draws(FrostShape.Face.NORTH))
				side(box.x0(), box.x1(), box.y0(), box.y1(), box.z0(), 0, 0, -1, true);
			if (box.draws(FrostShape.Face.SOUTH))
				side(box.x0(), box.x1(), box.y0(), box.y1(), box.z1(), 0, 0, 1, true);
			if (box.draws(FrostShape.Face.WEST))
				side(box.z0(), box.z1(), box.y0(), box.y1(), box.x0(), -1, 0, 0, false);
			if (box.draws(FrostShape.Face.EAST))
				side(box.z0(), box.z1(), box.y0(), box.y1(), box.x1(), 1, 0, 0, false);
			if (box.draws(FrostShape.Face.UP))
				flat(box, box.y1(), 1);
			if (box.draws(FrostShape.Face.DOWN))
				flat(box, box.y0(), -1);
		}

		/** A side face across {@code a0..a1} (x, or z when {@code alongX} is false) and up {@code y0..y1}, at {@code depth}. */
		private void side(double a0, double a1, double y0, double y1, double depth, float nx, float ny, float nz, boolean alongX) {
			for (double ya = y0; ya < y1;) {
				double yb = next(ya, y1, 1.0 / STRIPS);
				float alphaLow = opacity(ya), alphaHigh = opacity(yb);
				if (alphaLow > 0.003f || alphaHigh > 0.003f) {
					int vcell = (int) Math.floor((ya + yb) / 2);
					for (double aa = a0; aa < a1;) {
						double ab = next(aa, a1, 1);
						int cell = (int) Math.floor((aa + ab) / 2);
						int variant = FrostTexture.variant(alongX ? bx + cell : (int) Math.floor(bx + depth), by + vcell,
							alongX ? (int) Math.floor(bz + depth) : bz + cell, (int) (3 * nx + nz + 3));
						float ua = FrostTexture.u(layer, FrostTexture.mirror(variant, 1, (float) (aa - cell))),
							ub = FrostTexture.u(layer, FrostTexture.mirror(variant, 1, (float) (ab - cell)));
						float va = FrostTexture.v(FrostTexture.mirror(variant, 2, (float) (ya - vcell))),
							vb = FrostTexture.v(FrostTexture.mirror(variant, 2, (float) (yb - vcell)));
						// Wound so the face looks outward: a face on the low side runs the other way round
						boolean flip = (nx + nz < 0) == alongX;
						double s0 = flip ? ab : aa, s1 = flip ? aa : ab;
						float t0 = flip ? ub : ua, t1 = flip ? ua : ub;
						if (alongX)
							quad(s0, ya, depth, s1, ya, depth, s1, yb, depth, s0, yb, depth, t0, t1, va, vb, alphaLow, alphaHigh, nx, ny, nz);
						else
							quad(depth, ya, s0, depth, ya, s1, depth, yb, s1, depth, yb, s0, t0, t1, va, vb, alphaLow, alphaHigh, nx, ny,
								nz);
						aa = ab;
					}
				}
				ya = yb;
			}
		}

		/** A top ({@code ny} 1) or bottom face at height {@code y}, cut at block edges. */
		private void flat(FrostShape.Box box, double y, float ny) {
			float alpha = opacity(y);
			if (alpha <= 0.003f)
				return;
			for (double xa = box.x0(); xa < box.x1();) {
				double xb = next(xa, box.x1(), 1);
				int xc = (int) Math.floor((xa + xb) / 2);
				for (double za = box.z0(); za < box.z1();) {
					double zb = next(za, box.z1(), 1);
					int zc = (int) Math.floor((za + zb) / 2);
					int variant = FrostTexture.variant(bx + xc, (int) Math.floor(by + y), bz + zc, ny > 0 ? 7 : 8);
					float ua = FrostTexture.u(layer, FrostTexture.mirror(variant, 1, (float) (xa - xc))),
						ub = FrostTexture.u(layer, FrostTexture.mirror(variant, 1, (float) (xb - xc)));
					float va = FrostTexture.v(FrostTexture.mirror(variant, 2, (float) (za - zc))),
						vb = FrostTexture.v(FrostTexture.mirror(variant, 2, (float) (zb - zc)));
					if (ny > 0)
						quad(xa, y, zb, xb, y, zb, xb, y, za, xa, y, za, ua, ub, vb, va, alpha, alpha, 0, 1, 0);
					else
						quad(xa, y, za, xb, y, za, xb, y, zb, xa, y, zb, ua, ub, va, vb, alpha, alpha, 0, -1, 0);
					za = zb;
				}
				xa = xb;
			}
		}

		/** How opaque this layer is at height {@code y} of the block or tank: the climbing front, fading above the liquid. */
		private float opacity(double y) {
			float frac = (float) (y / span);
			float coverage = FrostLevel.creep(level, frac) * FrostLevel.reach(frac, fill, band);
			return layer == FrostTexture.GLINT ? FrostTexture.glint(coverage) : coverage;
		}

		/** The first value after {@code from} that is a multiple of {@code step}, or {@code to} if that comes first. */
		private static double next(double from, double to, double step) {
			double cut = (Math.floor(from / step + 1e-6) + 1) * step;
			return Math.min(to, cut);
		}

		/** Corners a, b, c, d counter-clockwise from the low left, seen from outside; u runs a to b, v and alpha low to high. */
		private void quad(double ax, double ay, double az, double bx, double by, double bz, double cx, double cy, double cz,
			double dx, double dy, double dz, float u0, float u1, float v0, float v1, float alphaLow, float alphaHigh, float nx,
			float ny, float nz) {
			vertex(ax, ay, az, u0, v0, alphaLow, nx, ny, nz);
			vertex(bx, by, bz, u1, v0, alphaLow, nx, ny, nz);
			vertex(cx, cy, cz, u1, v1, alphaHigh, nx, ny, nz);
			vertex(dx, dy, dz, u0, v1, alphaHigh, nx, ny, nz);
		}

		private void vertex(double x, double y, double z, float u, float v, float alpha, float nx, float ny, float nz) {
			out.addVertex(m, (float) (x + ox), (float) (y + oy), (float) (z + oz))
				.setColor(1f, 1f, 1f, alpha)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(m, nx, ny, nz);
		}
	}
}
