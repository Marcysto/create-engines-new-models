package com.createengines.content;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import com.createengines.content.blueprint.FramedBlueprintBlock;
import com.createengines.engine.blueprint.FrameSheet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Flat blocks fixed to a face that join with their neighbours into one bigger sheet: the Framed Blueprint and the Maker's
 * Plate. Both are modelled facing up and turned onto the face they are fixed to the same way, so the paper's right and down
 * are the same for both, and {@link FrameSheet} decides which of them make one sheet. Each block of a kind joins only its own
 * kind, on the same face, facing the same way.
 */
public final class WallSheetJoins {

	/** Joined on the paper's far side down, to the left, up and to the right: the sheet runs on into that neighbour. */
	public static final BooleanProperty JOIN_DOWN = FramedBlueprintBlock.JOIN_DOWN;
	public static final BooleanProperty JOIN_LEFT = FramedBlueprintBlock.JOIN_LEFT;
	public static final BooleanProperty JOIN_UP = FramedBlueprintBlock.JOIN_UP;
	public static final BooleanProperty JOIN_RIGHT = FramedBlueprintBlock.JOIN_RIGHT;

	/** Blocks further than this from the one that changed cannot be in its sheet (a sheet is at most 8 by 8). */
	private static final int GROUP_LIMIT = FrameSheet.MAX_SIDE * FrameSheet.MAX_SIDE + 1;

	private WallSheetJoins() {
	}

	/** The joined sides as the models number them: bit 0 down, 1 left, 2 up, 3 right on the paper. */
	public static int mask(BlockState state) {
		return (state.getValue(JOIN_DOWN) ? 1 : 0) | (state.getValue(JOIN_LEFT) ? 2 : 0) | (state.getValue(JOIN_UP) ? 4 : 0)
			| (state.getValue(JOIN_RIGHT) ? 8 : 0);
	}

	/** The state with no side joined: a block on its own. */
	public static BlockState alone(BlockState state) {
		return state.setValue(JOIN_DOWN, false)
			.setValue(JOIN_LEFT, false)
			.setValue(JOIN_UP, false)
			.setValue(JOIN_RIGHT, false);
	}

	/** The blockstate's x turn for a block facing {@code facing}: the turn the model, outline and renderer all share. */
	public static int turnX(Direction facing) {
		return facing == Direction.UP ? 0 : facing == Direction.DOWN ? 180 : 90;
	}

	/** The blockstate's y turn for a block facing {@code facing}. */
	public static int turnY(Direction facing) {
		return facing.getAxis()
			.isVertical() ? 0 : ((int) facing.toYRot() + 180) % 360;
	}

	/** A box given for a block facing up, turned onto {@code facing} exactly as the blockstate turns the model. */
	public static VoxelShape turnedBox(Direction facing, float x0, float y0, float z0, float x1, float y1, float z1) {
		int turnX = turnX(facing);
		int turnY = turnY(facing);
		org.joml.Vector3f a = new org.joml.Vector3f(x0 - 8, y0 - 8, z0 - 8).rotateX((float) -Math.toRadians(turnX))
			.rotateY((float) -Math.toRadians(turnY));
		org.joml.Vector3f b = new org.joml.Vector3f(x1 - 8, y1 - 8, z1 - 8).rotateX((float) -Math.toRadians(turnX))
			.rotateY((float) -Math.toRadians(turnY));
		return Block.box(Math.min(a.x, b.x) + 8, Math.min(a.y, b.y) + 8, Math.min(a.z, b.z) + 8, Math.max(a.x, b.x) + 8,
			Math.max(a.y, b.y) + 8, Math.max(a.z, b.z) + 8);
	}

	/**
	 * The way the paper reads to the right, in the world, for a block facing {@code facing}: the same turn the blockstate and
	 * the renderers give the face (the paper's x runs to the model's west).
	 */
	public static Direction paperRight(Direction facing) {
		return turned(facing, -1, 0, 0);
	}

	/** The way the paper reads downward, in the world. */
	public static Direction paperDown(Direction facing) {
		return turned(facing, 0, 0, -1);
	}

	private static Direction turned(Direction facing, float x, float y, float z) {
		org.joml.Vector3f v = new org.joml.Vector3f(x, y, z).rotateX((float) -Math.toRadians(turnX(facing)))
			.rotateY((float) -Math.toRadians(turnY(facing)));
		return Direction.getNearest(v.x, v.y, v.z);
	}

	/** The block {@code cell} places to the right of and below {@code origin} on the paper's own axes. */
	public static BlockPos cell(BlockPos origin, Direction right, Direction down, FrameSheet.Cell cell) {
		return origin.relative(right, cell.u())
			.relative(down, cell.v());
	}

	/** True if the block at {@code at} is of {@code kind}, fixed to the same face, facing the same way. */
	public static boolean sameWall(BlockGetter level, BlockPos at, Class<? extends Block> kind, Direction facing) {
		BlockState there = level.getBlockState(at);
		return kind.isInstance(there.getBlock()) && there.getValue(DirectionalBlock.FACING) == facing;
	}

	/**
	 * The sheet that the block at {@code origin} belongs to; {@code filled} says whether the block at a place on the paper
	 * holds something to show.
	 */
	public static FrameSheet.Sheet sheet(Level level, BlockPos origin, Class<? extends Block> kind,
										 java.util.function.Predicate<BlockPos> filled) {
		BlockState state = level.getBlockState(origin);
		if (!kind.isInstance(state.getBlock()))
			return new FrameSheet.Sheet(0, 0, 1, 1, filled.test(origin) ? new FrameSheet.Cell(0, 0) : null);
		Direction facing = state.getValue(DirectionalBlock.FACING);
		Direction right = paperRight(facing);
		Direction down = paperDown(facing);
		return FrameSheet.find(cell -> sameWall(level, cell(origin, right, down, cell), kind, facing),
			cell -> filled.test(cell(origin, right, down, cell)));
	}

	/** The join property for the side of the paper that faces {@code side} in the world, or null if it is a face or the back. */
	private static BooleanProperty joinFor(Direction facing, Direction side) {
		if (side == paperDown(facing))
			return JOIN_DOWN;
		if (side == paperRight(facing).getOpposite())
			return JOIN_LEFT;
		if (side == paperDown(facing).getOpposite())
			return JOIN_UP;
		if (side == paperRight(facing))
			return JOIN_RIGHT;
		return null;
	}

	/**
	 * Works out which sides of every block in the group around {@code start} run on into a neighbour: exactly the sides the
	 * renderer will draw as one sheet ({@link FrameSheet}), so the model and the picture always agree. Only the client is
	 * told (no further neighbour updates), so this cannot loop.
	 */
	public static void settleGroup(Level level, BlockPos start, Class<? extends Block> kind) {
		BlockState first = level.getBlockState(start);
		if (!kind.isInstance(first.getBlock()))
			return;
		Direction facing = first.getValue(DirectionalBlock.FACING);
		Direction right = paperRight(facing);
		Direction down = paperDown(facing);
		Direction[] sides = { right, right.getOpposite(), down, down.getOpposite() };
		Set<BlockPos> seen = new HashSet<>();
		ArrayDeque<BlockPos> open = new ArrayDeque<>();
		seen.add(start);
		open.add(start);
		// Blocks beside the group that have just been left out of it (a removed one) are settled too
		for (Direction side : sides) {
			BlockPos next = start.relative(side);
			if (sameWall(level, next, kind, facing) && seen.add(next))
				open.add(next);
		}
		int visited = 0;
		while (!open.isEmpty() && visited++ < GROUP_LIMIT) {
			BlockPos at = open.poll();
			for (Direction side : sides) {
				BlockPos next = at.relative(side);
				if (sameWall(level, next, kind, facing) && seen.add(next) && seen.size() <= GROUP_LIMIT * 2)
					open.add(next);
			}
		}
		for (BlockPos at : seen) {
			if (!sameWall(level, at, kind, facing))
				continue;
			FrameSheet.Sheet sheet = FrameSheet.find(cell -> sameWall(level, cell(at, right, down, cell), kind, facing), cell -> false);
			BlockState old = level.getBlockState(at);
			BlockState now = old;
			for (Direction side : sides)
				now = now.setValue(joinFor(facing, side), sheet.joined() && sameWall(level, at.relative(side), kind, facing));
			if (now != old)
				level.setBlock(at, now, Block.UPDATE_CLIENTS);
		}
	}
}
