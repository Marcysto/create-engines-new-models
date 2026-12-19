package com.createengines.engine;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.sim.CylinderSpec;
import com.createengines.engine.sim.FuelSpec;
import com.createengines.engine.sim.Tuning;
import com.createengines.registry.CEDataMaps;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * Fuel from the fluid handler of one block that an addon's provider named (API 1.5). It takes only fluids the fuel data map
 * knows, one at a time, and keeps the fraction of a millibucket a tank cannot give, as {@link GalleryFuelSupply} does. A block that
 * is gone or not loaded gives nothing.
 */
final class BlockFuelSupply implements ProvidedFuelFeed.Source {

	private final Level level;
	private final BlockPos pos;
	private @Nullable Fluid drawing;
	private double change;

	BlockFuelSupply(Level level, BlockPos pos) {
		this.level = level;
		this.pos = pos;
	}

	private @Nullable IFluidHandler handler() {
		return level.isLoaded(pos) ? level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null) : null;
	}

	private static FluidStack firstFuel(IFluidHandler handler) {
		for (int i = 0, n = handler.getTanks(); i < n; i++) {
			FluidStack held = handler.getFluidInTank(i);
			if (!held.isEmpty() && CEDataMaps.isFuel(held))
				return held;
		}
		return FluidStack.EMPTY;
	}

	@Override
	public @Nullable Fluid fluid() {
		if (change > 0 && drawing != null)
			return drawing;
		IFluidHandler handler = handler();
		if (handler == null)
			return null;
		FluidStack found = firstFuel(handler);
		return found.isEmpty() ? null : found.getFluid();
	}

	@Override
	public @Nullable FuelSpec fuel() {
		Fluid fluid = fluid();
		return fluid == null ? null : CEDataMaps.fuel(fluid);
	}

	@Override
	public double draw(double mb) {
		Fluid fluid = fluid();
		IFluidHandler handler = handler();
		if (fluid == null || handler == null)
			return 0;
		if (drawing != fluid) {
			change = 0;
			drawing = fluid;
		}
		// The same price per unit burned as the gallery asks, so an addon's engine and the mod's cost alike
		double consumption = Math.max(Tuning.fuelConsumption, 1e-6) / CylinderSpec.SPEED_GAIN;
		int needed = (int) Math.ceil(mb * consumption - change);
		if (needed > 0) {
			FluidStack taken = handler.drain(new FluidStack(fluid, needed), FluidAction.EXECUTE);
			change += taken.getAmount();
		}
		double delivered = Math.min(mb * consumption, change);
		change -= delivered;
		return delivered / consumption;
	}
}
