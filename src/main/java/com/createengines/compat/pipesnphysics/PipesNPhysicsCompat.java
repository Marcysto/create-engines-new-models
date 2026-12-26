package com.createengines.compat.pipesnphysics;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Direction;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Create: Pipes'n Physics moves fluid through Create's pipes by gravity, levelling one vessel against another. To it a packed
 * engine is one vessel holding its fuel, oil and coolant together, and a face that offers anything back is a source. So a pack's
 * blocks carry that mod's {@code relay_endpoint} tag (data/pipesnphysics/tags/block/relay_endpoint.json): a relay with nothing
 * to give is, to it, a plain inlet at the floor of the cell, which every tank above that and every pump can fill, however full
 * the pack's other tanks are. A pack only ever gives its used oil ({@code PackStores}), and with the mod loaded only its
 * underside and a hand get it: from any other face, used oil in the pan would stop a fuel line filling the pack and would sit in
 * that line. A cylinder head or rotor housing standing in the world carries the same tag and, with the mod loaded, gives a
 * pipe nothing from any face, or its oil runs down the fuel line into an emptier tank. Nothing of that mod is named in code,
 * so this compiles and runs without it.
 */
public final class PipesNPhysicsCompat {

	private static final String MOD_ID = "pipesnphysics";

	private PipesNPhysicsCompat() {}

	/** Whether a pack's used oil can be drawn through {@code side}; null is a hand, or anything that names no side. */
	public static boolean drawsOn(@Nullable Direction side) {
		return side == null || side == Direction.DOWN || !loaded();
	}

	/** A head's or rotor housing's fuel and oil tanks as {@code side} gets them: under the mod a pipe only fills them. */
	public static IFluidHandler gallery(IFluidHandler tanks, @Nullable Direction side) {
		return side == null || !loaded() ? tanks : new FillOnly(tanks);
	}

	private static boolean loaded() {
		return ModList.get() != null && ModList.get()
			.isLoaded(MOD_ID);
	}

	private record FillOnly(IFluidHandler tanks) implements IFluidHandler {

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
			return FluidStack.EMPTY;
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			return FluidStack.EMPTY;
		}
	}
}
