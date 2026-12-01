package com.createengines.engine;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.engine.sim.CoolantSupply;
import com.createengines.registry.CEFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * The coolant in the oil pans touching an engine. The coolant on hand is the first pan's that has any, and only pans holding
 * the same fluid are drawn on with it, so water and proper coolant are never mixed up.
 */
public final class SumpCoolantSupply extends TankSupply implements CoolantSupply {

	/** The coolant of the draw being made. */
	private @Nullable Fluid drawing;

	public SumpCoolantSupply(Level level, List<BlockPos> sumps) {
		super(level, sumps);
	}

	@Override
	@Nullable FluidTank tankOf(@Nullable BlockEntity part) {
		return part instanceof SumpBlockEntity sump ? sump.coolantTank() : null;
	}

	@Override
	boolean gives(FluidStack held) {
		return held.getFluid() == drawing;
	}

	private FluidStack available() {
		return first(CEFluids::isCoolant);
	}

	@Override
	public double quality() {
		return CEFluids.coolingQuality(available());
	}

	@Override
	public double draw(double mb) {
		FluidStack fluid = available();
		if (fluid.isEmpty())
			return 0;
		drawing = fluid.getFluid();
		return take(mb);
	}
}
