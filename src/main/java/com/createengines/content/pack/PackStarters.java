package com.createengines.content.pack;

import java.util.ArrayList;
import java.util.List;

import com.createengines.content.starter.StarterBlock;
import com.createengines.content.starter.StarterBlockEntity;
import com.createengines.engine.EngineMount;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * The starters standing against a pack's casing: a Starter or Heavy Starter at any side of any cell, its pinion towards that
 * cell. They crank the engine inside as they would a crankshaft, and are the only way to start a pack: a pack that has stopped
 * stays stopped until one of them, powered, turns it over.
 */
final class PackStarters implements EngineMount {

	/** Ticks from one search round the casing to the next: a starter just put down engages within half a second. */
	private static final int LOOK_EVERY = 10;

	private final PackedEngineBlockEntity pack;
	private List<StarterBlockEntity> found = new ArrayList<>();
	private List<StarterBlockEntity> before = new ArrayList<>();
	private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
	private int wait;

	PackStarters(PackedEngineBlockEntity pack) {
		this.pack = pack;
	}

	@Override
	public List<StarterBlockEntity> starters() {
		return found;
	}

	@Override
	public KineticBlockEntity shaft() {
		return pack;
	}

	/** Each server tick, before the engine's: drops what has gone or been turned away, and now and then searches again. */
	void look() {
		for (int i = found.size() - 1; i >= 0; i--) {
			StarterBlockEntity starter = found.get(i);
			if (starter.isRemoved())
				found.remove(i);
			else if (!engages(starter)) {
				found.remove(i);
				starter.detachFromEngine();
			}
		}
		if (--wait > 0)
			return;
		wait = LOOK_EVERY;
		search();
	}

	/** Lets every starter go, as the engine stops: none is left drawing on its input for an engine that is not there. */
	void release() {
		for (StarterBlockEntity starter : found)
			if (!starter.isRemoved())
				starter.detachFromEngine();
		found.clear();
		wait = 0;
	}

	/**
	 * Whether what stands at {@code pos} is a starter's: the starter, or anything against it. On a casing of several cells a lever
	 * or redstone block beside a starter also touches the casing, and powering the starter must not work the design's face too.
	 */
	boolean claims(BlockPos pos) {
		for (int i = 0; i < found.size(); i++)
			if (found.get(i)
				.getBlockPos()
				.distManhattan(pos) <= 1)
				return true;
		return false;
	}

	private boolean engages(StarterBlockEntity starter) {
		PackCasing casing = pack.casing();
		if (casing == null)
			return false;
		BlockPos into = starter.getBlockPos()
			.relative(starter.getBlockState()
				.getValue(StarterBlock.FACING));
		return inside(casing.corner(pack.getBlockPos()), casing.cells(), into);
	}

	private static boolean inside(BlockPos corner, BlockPos cells, BlockPos pos) {
		return pos.getX() >= corner.getX() && pos.getY() >= corner.getY() && pos.getZ() >= corner.getZ()
			&& pos.getX() < corner.getX() + cells.getX() && pos.getY() < corner.getY() + cells.getY()
			&& pos.getZ() < corner.getZ() + cells.getZ();
	}

	/** Looks at the layer of cells outside each face of the casing for starters pointing in. */
	private void search() {
		PackCasing casing = pack.casing();
		Level level = pack.getLevel();
		if (casing == null || level == null || casing.volume() > PackSize.MAX_CELLS)
			return;
		List<StarterBlockEntity> old = found;
		found = before;
		found.clear();
		before = old;
		BlockPos corner = casing.corner(pack.getBlockPos());
		BlockPos cells = casing.cells();
		for (Direction face : Direction.values()) {
			Direction.Axis axis = face.getAxis();
			int out = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? axis.choose(cells.getX(), cells.getY(), cells.getZ())
				: -1;
			int wide = axis == Direction.Axis.X ? 1 : cells.getX();
			int tall = axis == Direction.Axis.Y ? 1 : cells.getY();
			int deep = axis == Direction.Axis.Z ? 1 : cells.getZ();
			for (int x = 0; x < wide; x++)
				for (int y = 0; y < tall; y++)
					for (int z = 0; z < deep; z++) {
						at.set(corner.getX() + (axis == Direction.Axis.X ? out : x), corner.getY() + (axis == Direction.Axis.Y ? out : y),
							corner.getZ() + (axis == Direction.Axis.Z ? out : z));
						if (level.isLoaded(at) && level.getBlockEntity(at) instanceof StarterBlockEntity starter
							&& starter.getBlockState()
								.getValue(StarterBlock.FACING) == face.getOpposite())
							found.add(starter);
					}
		}
		for (StarterBlockEntity starter : old)
			if (!starter.isRemoved() && !found.contains(starter))
				starter.detachFromEngine();
	}
}
