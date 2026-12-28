package com.createengines.compat.pipesnphysics;

import java.util.function.BooleanSupplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Create: Pipes'n Physics moves fluid through Create's pipes by gravity, levelling one vessel against another. To it a block
 * with several tanks is one vessel holding all their fluids together, and a face that offers anything back is a source. So packed
 * engines, cylinder heads, rotor housings, sumps and radiators carry that mod's {@code relay_endpoint} tag
 * (data/pipesnphysics/tags/block/relay_endpoint.json): a relay with nothing to give is, to it, a plain inlet at the floor of the
 * cell, which every tank above that and every pump can fill, however full the block's other tanks are. What is offered back:
 * <ul>
 * <li>a head, rotor housing or radiator standing in the world gives a pipe nothing from any face, or its oil, fuel or coolant
 * runs out into an emptier tank;</li>
 * <li>a sump or a pack only ever gives its used oil. Its underside and a hand always get it, and any other face only while a
 * turning pump is sucking on the line there ({@link PumpedLine}): else used oil in the pan would stop a line filling it and
 * would sit in that line.</li>
 * </ul>
 * A hand, and anything else that names no side, gets what it gets without the mod. Nothing of that mod is named in code, so this
 * compiles and runs without it.
 */
public final class PipesNPhysicsCompat {

	private static final String MOD_ID = "pipesnphysics";

	private PipesNPhysicsCompat() {}

	/**
	 * Whether the used oil of the pack or sump whose block is at {@code pos} can be drawn through {@code side} now; null is a
	 * hand, or anything that names no side.
	 */
	public static boolean drawsOn(@Nullable Level level, BlockPos pos, @Nullable Direction side) {
		return side == null || side == Direction.DOWN || !loaded()
			|| level != null && PumpedLine.sucksFrom(level, pos, side);
	}

	/** A sump's tanks as {@code side} gets them: a pipe always fills them, and draws where and when {@link #drawsOn} says. */
	public static IFluidHandler pan(IFluidHandler tanks, BlockEntity pan, @Nullable Direction side) {
		if (side == null || side == Direction.DOWN || !loaded())
			return tanks;
		return new Gated(tanks, () -> drawsOn(pan.getLevel(), pan.getBlockPos(), side));
	}

	/** The tanks of a head, rotor housing or radiator as {@code side} gets them: under the mod a pipe only fills them. */
	public static IFluidHandler fillOnly(IFluidHandler tanks, @Nullable Direction side) {
		return side == null || !loaded() ? tanks : new Gated(tanks, () -> false);
	}

	private static boolean loaded() {
		return ModList.get() != null && ModList.get()
			.isLoaded(MOD_ID);
	}

	/** Tanks that fill as ever and give back only while {@code open} says so. */
	private record Gated(IFluidHandler tanks, BooleanSupplier open) implements IFluidHandler {

		@Override
		public int getTanks() {
			return tanks.getTanks();
		}

		@Override
		public FluidStack getFluidInTank(int tank) {
			return tanks.getFluidInTank(tank);
		}

		@Override
		public int getTankCapacity(int tank) {
			return tanks.getTankCapacity(tank);
		}

		@Override
		public boolean isFluidValid(int tank, FluidStack stack) {
			return tanks.isFluidValid(tank, stack);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			return tanks.fill(resource, action);
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			// The line is only walked when there is something to give
			return tanks.drain(resource, FluidAction.SIMULATE)
				.isEmpty() || !open.getAsBoolean() ? FluidStack.EMPTY : tanks.drain(resource, action);
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return tanks.drain(maxDrain, FluidAction.SIMULATE)
				.isEmpty() || !open.getAsBoolean() ? FluidStack.EMPTY : tanks.drain(maxDrain, action);
		}
	}
}
