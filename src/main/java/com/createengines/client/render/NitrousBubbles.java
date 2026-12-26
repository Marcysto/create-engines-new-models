package com.createengines.client.render;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.registry.CEFluids;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.client.Camera;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Boiling bubbles in the liquid nitrous oxide of Create fluid tanks, seen through the tank's window. Cosmetic only: it reads
 * the tank and changes nothing, and no mixin touches Create. A scan every second finds the nearest nitrous tanks with a window
 * (at most {@link #MAX_TANKS}); each frame the bubbles of those are placed by {@link BubbleField}, from the game clock and the
 * liquid level Create is drawing, and drawn as small see-through 3D balls. Bubbles are inside the casing, so the casing hides
 * them where it has no window. Another fluid, or a tank with no window, shows none.
 */
public final class NitrousBubbles {

	/** Most tanks bubbling at once, so a huge tank bank cannot slow the frame. */
	public static final int MAX_TANKS = 12;
	/** Tanks further from the player than this many chunks are not looked at. */
	private static final int SCAN_CHUNKS = 3;
	private static final int SCAN_EVERY = 20;
	/** A bubble is see-through even at its most opaque, so the liquid reads through it. */
	private static final float OPACITY = 0.7f;
	private static final ResourceLocation TEXTURE = CreateEngines.asResource("textures/block/nitrous_bubble.png");

	private static List<FluidTankBlockEntity> tanks = List.of();
	private static int countdown;

	private NitrousBubbles() {
	}

	public static void onClientTick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null || minecraft.player == null) {
			tanks = List.of();
			return;
		}
		if (--countdown > 0)
			return;
		countdown = SCAN_EVERY;
		Vec3 eye = minecraft.player.position();
		List<FluidTankBlockEntity> found = new ArrayList<>();
		ChunkPos centre = new ChunkPos(BlockPos.containing(eye));
		for (int dx = -SCAN_CHUNKS; dx <= SCAN_CHUNKS; dx++)
			for (int dz = -SCAN_CHUNKS; dz <= SCAN_CHUNKS; dz++) {
				LevelChunk chunk = level.getChunkSource()
					.getChunk(centre.x + dx, centre.z + dz, false);
				if (chunk == null)
					continue;
				for (BlockEntity be : chunk.getBlockEntities()
					.values())
					if (be instanceof FluidTankBlockEntity tank && tank.isController() && hasWindow(tank) && holdsNitrous(tank))
						found.add(tank);
			}
		found.sort((a, b) -> Double.compare(a.getBlockPos()
			.distToCenterSqr(eye),
			b.getBlockPos()
				.distToCenterSqr(eye)));
		tanks = List.copyOf(found.subList(0, Math.min(MAX_TANKS, found.size())));
	}

	/** Create only draws a tank's liquid when it has a window, and a window shows in the block's shape. */
	private static boolean hasWindow(FluidTankBlockEntity tank) {
		BlockState state = tank.getBlockState();
		return state.hasProperty(FluidTankBlock.SHAPE) && state.getValue(FluidTankBlock.SHAPE) != FluidTankBlock.Shape.PLAIN;
	}

	private static boolean holdsNitrous(FluidTankBlockEntity tank) {
		return CEFluids.isNitrous(tank.getTankInventory()
			.getFluid());
	}

	public static void onRender(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || tanks.isEmpty())
			return;
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null)
			return;
		float partial = event.getPartialTick()
			.getGameTimeDeltaPartialTick(false);
		double seconds = (level.getGameTime() + partial) / 20.0;
		Camera camera = event.getCamera();
		Vec3 eye = camera.getPosition();
		PoseStack.Pose pose = event.getPoseStack()
			.last();
		MultiBufferSource.BufferSource buffers = minecraft.renderBuffers()
			.bufferSource();
		RenderType type = RenderType.entityTranslucentCull(TEXTURE);
		VertexConsumer out = null;
		BubbleField.Bubble bubble = new BubbleField.Bubble();
		for (FluidTankBlockEntity tank : tanks) {
			// The last world's tanks are still here until the next scan after a dimension change
			if (tank.isRemoved() || tank.getLevel() != level || tank.getFluidLevel() == null || !holdsNitrous(tank))
				continue;
			BubbleField.Liquid liquid = BubbleField.Liquid.of(tank.getWidth(), tank.getHeight(), tank.getFluidLevel()
				.getValue(partial));
			BlockPos at = tank.getBlockPos();
			int seed = at.hashCode();
			int light = LightTexture.pack(Math.max(8, level.getBrightness(LightLayer.BLOCK, at)), level.getBrightness(LightLayer.SKY, at));
			for (int i = 0, n = BubbleField.count(liquid); i < n; i++) {
				if (!BubbleField.at(i, seed, seconds, liquid, bubble))
					continue;
				if (out == null)
					out = buffers.getBuffer(type);
				float cx = (float) (at.getX() + bubble.x - eye.x), cy = (float) (at.getY() + bubble.y - eye.y),
					cz = (float) (at.getZ() + bubble.z - eye.z);
				sphere(out, pose, cx, cy, cz, bubble.size, bubble.alpha * OPACITY, light);
			}
		}
		if (out != null)
			buffers.endBatch(type);
	}

	/** Sphere corners on the unit ball: rings from the bottom pole to the top, each with {@code SEGMENTS} points round it. */
	private static final int SEGMENTS = 7, RINGS = 5;
	private static final float[][] BALL = new float[(RINGS + 1) * (SEGMENTS + 1)][3];
	static {
		for (int r = 0; r <= RINGS; r++) {
			double lat = Math.PI * (r / (double) RINGS - 0.5);
			for (int s = 0; s <= SEGMENTS; s++) {
				double lon = 2 * Math.PI * s / SEGMENTS;
				float[] p = BALL[r * (SEGMENTS + 1) + s];
				p[0] = (float) (Math.cos(lat) * Math.cos(lon));
				p[1] = (float) Math.sin(lat);
				p[2] = (float) (Math.cos(lat) * Math.sin(lon));
			}
		}
	}

	/** One bubble: a small low-poly ball of radius {@code size} around its centre, shaded by the world's light like any solid. */
	private static void sphere(VertexConsumer out, PoseStack.Pose pose, float cx, float cy, float cz, float size, float alpha,
		int light) {
		for (int r = 0; r < RINGS; r++)
			for (int s = 0; s < SEGMENTS; s++) {
				int i = r * (SEGMENTS + 1) + s, j = i + SEGMENTS + 1;
				// Counter-clockwise seen from outside
				corner(out, pose, BALL[i], cx, cy, cz, size, alpha, light);
				corner(out, pose, BALL[i + 1], cx, cy, cz, size, alpha, light);
				corner(out, pose, BALL[j + 1], cx, cy, cz, size, alpha, light);
				corner(out, pose, BALL[j], cx, cy, cz, size, alpha, light);
			}
	}

	private static void corner(VertexConsumer out, PoseStack.Pose pose, float[] p, float cx, float cy, float cz, float size,
		float alpha, int light) {
		out.addVertex(pose, cx + p[0] * size, cy + p[1] * size, cz + p[2] * size)
			.setColor(1f, 1f, 1f, alpha)
			.setUv(0.5f, 0.5f)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(light)
			.setNormal(pose, p[0], p[1], p[2]);
	}
}
