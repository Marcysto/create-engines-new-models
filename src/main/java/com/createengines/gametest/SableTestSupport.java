package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3d;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/**
 * Sable's types are named here and in {@link PocketTestSupport} only, so the tests load without the mod. Used by
 * {@link SableGameTests} and {@link PocketCompatGameTests}.
 */
final class SableTestSupport {

	/** A block inside a moving structure, and where the structure is. */
	record Held(BlockPos inPlot, BlockPos plotMax, double structureY) {
	}

	private SableTestSupport() {
	}

	/**
	 * Registers the open cells of a plot box as dry, as a mod that seals a hull does (only the air, never the blocks in it), and
	 * returns what takes that dry space away again.
	 */
	static Runnable keepDry(ServerLevel level, BlockPos min, BlockPos max) {
		var volume = new dev.ryanhcode.sable.util.BoundedBitVolume3i(min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ());
		for (BlockPos pos : BlockPos.betweenClosed(min, max))
			volume.setOccupied(pos.getX(), pos.getY(), pos.getZ(), level.getBlockState(pos)
				.getCollisionShape(level, pos)
				.isEmpty());
		var container = dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer.getContainer(level);
		var region = container.addRegion(volume);
		return () -> container.removeRegion(region);
	}

	/** The mass Sable gives a block, as it would use it for the structure's weight. */
	static double mass(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		return dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyHelper.getMass(level, pos, state);
	}

	/** Lifts every block in the box into a moving structure and puts that structure at {@code worldY}. */
	static Held assemble(ServerLevel level, BlockPos min, BlockPos max, double worldY) {
		List<BlockPos> blocks = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(min, max))
			// Not the test's own structure block, which is in the box and not touching the engine: as the anchor it would be a
			// structure of its own and the engine, joined to nothing, would be split off into another one on the next tick
			if (!level.getBlockState(pos)
				.is(Blocks.AIR) && !level.getBlockState(pos)
					.is(Blocks.STRUCTURE_BLOCK))
				blocks.add(pos.immutable());
		BoundingBox3ic bounds = BoundingBox3i.from(blocks);
		ServerSubLevel sub = SubLevelAssemblyHelper.assembleBlocks(level, blocks.get(0), blocks, bounds);
		sub.logicalPose()
			.position()
			.y = worldY;
		BoundingBox3ic plot = sub.getPlot()
			.getBoundingBox();
		return new Held(new BlockPos(plot.minX(), plot.minY(), plot.minZ()), new BlockPos(plot.maxX(), plot.maxY(), plot.maxZ()), worldY);
	}

	/**
	 * Sets the structure's speed and spin outright (blocks a second; radians a second about the vertical), as asked every tick, so
	 * that gravity builds up nothing between asks.
	 */
	static void drive(ServerLevel level, Held held, double vx, double vy, double vz, double spin) {
		if (!(structure(level, held) instanceof ServerSubLevel sub))
			return;
		RigidBodyHandle body = RigidBodyHandle.of(sub);
		body.addLinearAndAngularVelocity(new Vector3d(vx, vy, vz).sub(body.getLinearVelocity(new Vector3d())),
			new Vector3d(0, spin, 0).sub(body.getAngularVelocity(new Vector3d())));
	}

	/** The structure whose plot holds {@code held}, as Sable's own object, or null once it is gone. */
	static Object structure(ServerLevel level, Held held) {
		return dev.ryanhcode.sable.Sable.HELPER.getContaining(level, held.inPlot());
	}

	/** The id of {@link #structure}, or null once it is gone. */
	static java.util.UUID structureOf(ServerLevel level, Held held) {
		var structure = dev.ryanhcode.sable.Sable.HELPER.getContaining(level, held.inPlot());
		return structure == null ? null : structure.getUniqueId();
	}

	/** The first block of {@code block} in the structure's plot, or null: where an assembled engine's parts ended up. */
	static BlockPos find(ServerLevel level, Held held, net.minecraft.world.level.block.Block block) {
		for (BlockPos pos : BlockPos.betweenClosed(held.inPlot(), held.plotMax()))
			if (level.getBlockState(pos)
				.is(block))
				return pos.immutable();
		return null;
	}

	/** What the plot holds, block by block, for a failure message: a structure that came out empty says so. */
	static String contents(ServerLevel level, Held held) {
		java.util.Map<String, Integer> counts = new java.util.TreeMap<>();
		for (BlockPos pos : BlockPos.betweenClosed(held.inPlot(), held.plotMax())) {
			var state = level.getBlockState(pos);
			if (!state.isAir())
				counts.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock())
					.toString(), 1, Integer::sum);
		}
		return counts + " between " + held.inPlot() + " and " + held.plotMax();
	}
}
