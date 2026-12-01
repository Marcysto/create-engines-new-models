package com.createengines.engine;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.engine.sim.FuelSpec;
import com.createengines.engine.sim.FuelSupply;
import com.createengines.registry.CEDataMaps;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * The pilot fuel in the oil pans touching an engine, for cylinders that light a main fuel with a pilot shot (a few hundredths
 * of a millibucket).
 */
public final class SumpPilotSupply extends TankSupply implements FuelSupply {

	private final Level level;
	private @Nullable Fluid drawing;
	/** The pans are looked at once a tick: a tick is many simulation steps, and a cylinder asks on every one. */
	private long scannedTick = Long.MIN_VALUE;
	private @Nullable Fluid scanned;

	public SumpPilotSupply(Level level, List<BlockPos> sumps) {
		super(level, sumps);
		this.level = level;
	}

	@Override
	@Nullable FluidTank tankOf(@Nullable BlockEntity part) {
		return part instanceof SumpBlockEntity sump ? sump.pilotTank() : null;
	}

	@Override
	boolean gives(FluidStack held) {
		return held.getFluid() == drawing;
	}

	/** The fluid the pilot would burn next, if any. */
	public @Nullable Fluid fluid() {
		if (hasChange() && drawing != null)
			return drawing;
		long now = level.getGameTime();
		if (now != scannedTick) {
			scannedTick = now;
			FluidStack found = first(CEDataMaps::isPilotFuel);
			scanned = found.isEmpty() ? null : found.getFluid();
		}
		return scanned;
	}

	@Override
	public @Nullable FuelSpec fuel() {
		Fluid fluid = fluid();
		return fluid == null ? null : CEDataMaps.fuel(fluid);
	}

	@Override
	public double draw(double mb) {
		Fluid fluid = fluid();
		if (fluid == null)
			return 0;
		if (drawing != fluid) {
			dropChange();
			drawing = fluid;
		}
		return take(mb);
	}
}
