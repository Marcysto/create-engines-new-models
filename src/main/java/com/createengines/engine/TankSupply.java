package com.createengines.engine;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Something an engine draws on that is held in the tanks of some of its blocks. An engine uses fractions of a millibucket and
 * a tank gives whole ones, so a draw takes what is still needed from the tanks in turn and keeps the change for the next. A
 * block that is gone or not loaded gives nothing.
 */
abstract class TankSupply {

	private final Level level;
	private final List<BlockPos> parts;
	private double change;

	TankSupply(Level level, List<BlockPos> parts) {
		this.level = level;
		this.parts = parts;
	}

	/** The tank of {@code part}, the block entity of one of the blocks, or null if it has none of this kind. */
	abstract @Nullable FluidTank tankOf(@Nullable BlockEntity part);

	/** Whether a tank holding {@code held} gives to the draw being made. */
	boolean gives(FluidStack held) {
		return true;
	}

	/** Told of each amount a tank gave. */
	void given(FluidStack taken) {
	}

	/** The contents of the first tank that {@code wanted} says yes to, or empty. */
	final FluidStack first(java.util.function.Predicate<FluidStack> wanted) {
		for (int i = 0, n = parts.size(); i < n; i++) {
			FluidTank tank = tank(i);
			if (tank != null && wanted.test(tank.getFluid()))
				return tank.getFluid();
		}
		return FluidStack.EMPTY;
	}

	/** Whether there is change left over from the last draw. */
	final boolean hasChange() {
		return change > 0;
	}

	/** Throws the change away, when what is drawn next is another fluid. */
	final void dropChange() {
		change = 0;
	}

	/** Takes {@code mb} out of the tanks, as far as they have it, and returns how much that was. */
	final double take(double mb) {
		int needed = (int) Math.ceil(mb - change);
		for (int i = 0, n = parts.size(); i < n && needed > 0; i++) {
			FluidTank tank = tank(i);
			if (tank == null || !gives(tank.getFluid()))
				continue;
			FluidStack taken = tank.drain(needed, FluidAction.EXECUTE);
			change += taken.getAmount();
			needed -= taken.getAmount();
			if (!taken.isEmpty())
				given(taken);
		}
		double delivered = Math.min(mb, change);
		change -= delivered;
		return delivered;
	}

	private @Nullable FluidTank tank(int i) {
		return tankOf(LoadedBlocks.blockEntity(level, parts.get(i)));
	}
}
