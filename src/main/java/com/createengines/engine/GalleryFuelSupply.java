package com.createengines.engine;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.head.GalleryMember;
import com.createengines.engine.sim.CylinderSpec;
import com.createengines.engine.sim.FuelSpec;
import com.createengines.engine.sim.FuelSupply;
import com.createengines.engine.sim.Tuning;
import com.createengines.registry.CEDataMaps;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** The fuel gallery shared by every cylinder head on a crankshaft. */
public final class GalleryFuelSupply extends TankSupply implements FuelSupply {

	private @Nullable Fluid drawing;

	public GalleryFuelSupply(Level level, List<BlockPos> heads) {
		super(level, heads);
	}

	@Override
	@Nullable FluidTank tankOf(@Nullable BlockEntity part) {
		return part instanceof GalleryMember head ? head.tank() : null;
	}

	@Override
	boolean gives(FluidStack held) {
		return held.getFluid() == drawing;
	}

	/** The fluid the engine is burning, or would burn next, if any. */
	public @Nullable Fluid fluid() {
		if (hasChange() && drawing != null)
			return drawing;
		FluidStack found = first(CEDataMaps::isFuel);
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
		if (fluid == null)
			return 0;
		if (drawing != fluid) {
			dropChange();
			drawing = fluid;
		}
		// The server can make an engine thirstier or thriftier: the tanks pay this much per unit the engine burns
		// Each mB burned costs the tanks less, by as much as engines turn faster, so fuel per SU is what it was
		double consumption = Math.max(Tuning.fuelConsumption, 1e-6) / CylinderSpec.SPEED_GAIN;
		return take(mb * consumption) / consumption;
	}
}
