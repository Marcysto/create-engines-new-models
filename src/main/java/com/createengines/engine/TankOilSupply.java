package com.createengines.engine;

import java.util.List;

import com.createengines.engine.sim.OilSupply;
import com.createengines.registry.CEFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

/** Oil out of the tanks of some of an engine's blocks: it lubricates as the last of it drawn does. */
abstract class TankOilSupply extends TankSupply implements OilSupply {

	private double lubricity = 1;

	TankOilSupply(Level level, List<BlockPos> parts) {
		super(level, parts);
	}

	@Override
	void given(FluidStack taken) {
		lubricity = CEFluids.lubricity(taken);
	}

	@Override
	public double draw(double mb) {
		return take(mb);
	}

	@Override
	public double lubricity() {
		return lubricity;
	}

	@Override
	public boolean burnsOff() {
		return lubricity < 1;
	}
}
