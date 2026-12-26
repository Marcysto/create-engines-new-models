package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Where a pack's design is set down at full size, for the server that does it and the client that draws it beforehand. The box
 * stands on the casing's floor, holds the casing, and reaches away from the player, as a pack's casing does when it is put down:
 * so a player turns where it goes by walking round the pack. A player looking along south or east has its lowest corner at the
 * casing's.
 *
 * @param corner the box's lowest corner
 * @param size   the design's edges, in blocks
 */
public record PackUnpackPlan(BlockPos corner, BlockPos size) {

	/** How much of a look has to run along an axis for the box to reach that way: looking straight down the other one, it does not. */
	private static final double SIDEWAYS = 1e-3;

	/**
	 * @param casing the pack's casing, or null for a pack that stands in its own cell alone
	 * @param pack   the pack's own block
	 * @param full   the design's edges
	 * @param look   the way the player looks
	 */
	public static PackUnpackPlan of(@Nullable PackCasing casing, BlockPos pack, BlockPos full, Vec3 look) {
		BlockPos low = casing == null ? pack : casing.corner(pack);
		BlockPos cells = casing == null ? new BlockPos(1, 1, 1) : casing.cells();
		int x = look.x < -SIDEWAYS ? low.getX() + cells.getX() - full.getX() : low.getX();
		int z = look.z < -SIDEWAYS ? low.getZ() + cells.getZ() - full.getZ() : low.getZ();
		return new PackUnpackPlan(new BlockPos(x, low.getY(), z), full);
	}

	/** Whether every block of the design lands in a loaded part of the world. */
	public boolean loaded(Level level, PackedDesign design) {
		for (PackedDesign.Entry entry : design.entries()) {
			BlockPos pos = corner.offset(entry.offset());
			if (!level.isLoaded(pos) || level.isOutsideBuildHeight(pos) || !level.getWorldBorder()
				.isWithinBounds(pos))
				return false;
		}
		return true;
	}

	/**
	 * The first {@code most} cells that stop it: a block that cannot be replaced, or a mob, another player or a vehicle where a
	 * solid block would go. The pack and its own casing count as clear, and so does the player who unpacks it.
	 */
	public List<BlockPos> inTheWay(Player player, Level level, PackedEngineBlockEntity pack, PackedDesign design, int most) {
		List<BlockPos> taken = new ArrayList<>();
		for (PackedDesign.Entry entry : design.entries()) {
			if (taken.size() >= most)
				break;
			BlockPos pos = corner.offset(entry.offset());
			if (pos.equals(pack.getBlockPos()) || pack.isPart(pos))
				continue;
			BlockState there = level.getBlockState(pos);
			if (!(there.isAir() || there.canBeReplaced()) || occupied(player, level, entry.state(), pos))
				taken.add(pos);
		}
		return taken;
	}

	private static boolean occupied(Player player, Level level, BlockState state, BlockPos pos) {
		VoxelShape shape = state.getCollisionShape(level, pos);
		return !shape.isEmpty() && !level.isUnobstructed(player, shape.move(pos.getX(), pos.getY(), pos.getZ()));
	}
}
