package com.createengines.content.crankshaft;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.cylinder.CylinderSeat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Which rod rides which pin of a throw with a split pin. The throw has two pins, set round from each other by its split
 * angle and centred on its throw angle: one a half split angle ahead of the throw angle, the other as far behind. Of the
 * two cylinders on the throw, the one whose bank is ahead of the other's (by less than half a turn, in the crankshaft's own
 * frame) rides the first. A throw with one cylinder, or three or more, or two straight across from each other, has no
 * ahead and behind, so every rod rides the centre and the pin does nothing to them.
 * <p>
 * Reading the pair from where the cylinders stand, and not from a flag on them, is what lets a blueprint turned or
 * mirrored keep its engine: the same two pins, and the throw angle read in the new frame, are the same engine.
 */
public final class SplitPins {

	private SplitPins() {
	}

	/**
	 * The share of the throw's split angle that the rod of the cylinder at {@code cylinder} adds to the throw angle: +0.5 on
	 * the pin ahead, -0.5 on the pin behind, 0 where there is no pair or no split pin.
	 *
	 * @param world the block state at a position, air for one that may not be looked at
	 */
	public static double share(Function<BlockPos, BlockState> world, BlockPos crank, BlockPos cylinder) {
		BlockState throwState = world.apply(crank);
		if (!(throwState.getBlock() instanceof CrankThrowBlock) || !throwState.getValue(CrankThrowBlock.SPLIT_PIN))
			return 0;
		Axis axis = throwState.getValue(BlockStateProperties.AXIS);
		List<BlockPos> found = new ArrayList<>(2);
		List<Double> banks = new ArrayList<>(2);
		for (Direction bore : Direction.values()) {
			if (bore.getAxis() == axis)
				continue;
			BlockPos at = crank.relative(bore);
			BlockState state = world.apply(at);
			if (CylinderSeat.straight(state, bore)) {
				found.add(at);
				banks.add(bank(axis, crank, at, state));
			}
		}
		CylinderSeat.forEachOffset(world, crank, axis, (bore, at) -> {
			found.add(at);
			banks.add(bank(axis, crank, at, world.apply(at)));
		});
		if (found.size() != 2)
			return 0;
		int mine = found.indexOf(cylinder);
		if (mine < 0)
			return 0;
		double ahead = wrap(banks.get(mine) - banks.get(1 - mine));
		if (ahead > 1e-6 && ahead < 180 - 1e-6)
			return 0.5;
		return ahead > 180 + 1e-6 && ahead < 360 - 1e-6 ? -0.5 : 0;
	}

	/** Whether any cylinder on the throw at {@code crank} has a rod on one of the two pins, and so is moved by the split angle. */
	public static boolean moves(Function<BlockPos, BlockState> world, BlockPos crank) {
		BlockState throwState = world.apply(crank);
		if (!(throwState.getBlock() instanceof CrankThrowBlock) || !throwState.getValue(CrankThrowBlock.SPLIT_PIN))
			return false;
		Axis axis = throwState.getValue(BlockStateProperties.AXIS);
		for (Direction bore : Direction.values())
			if (bore.getAxis() != axis && world.apply(crank.relative(bore))
				.getBlock() instanceof CylinderBlock && share(world, crank, crank.relative(bore)) != 0)
				return true;
		boolean[] any = new boolean[1];
		CylinderSeat.forEachOffset(world, crank, axis, (bore, at) -> any[0] |= share(world, crank, at) != 0);
		return any[0];
	}

	private static double bank(Axis axis, BlockPos crank, BlockPos at, BlockState state) {
		return wrap(CylinderSeat.topDeadCentre(axis, 0, crank, at, state));
	}

	private static double wrap(double degrees) {
		return ((degrees % 360) + 360) % 360;
	}
}
