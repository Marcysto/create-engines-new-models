package com.createengines.forge.shim;

import net.minecraftforge.fluids.FluidStack;

/** 1.21's fluid stack comparisons. */
public final class FluidStacks {

	private FluidStacks() {
	}

	public static boolean isSameFluid(FluidStack a, FluidStack b) {
		return a.getFluid() == b.getFluid();
	}

	public static boolean isSameFluidSameComponents(FluidStack a, FluidStack b) {
		return a.isFluidEqual(b);
	}
}
