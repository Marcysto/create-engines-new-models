package com.createengines.engine;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.sump.SumpBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** The oil in the pans touching an engine. */
public final class SumpOilSupply extends TankOilSupply {

	public SumpOilSupply(Level level, List<BlockPos> sumps) {
		super(level, sumps);
	}

	@Override
	@Nullable FluidTank tankOf(@Nullable BlockEntity part) {
		return part instanceof SumpBlockEntity sump ? sump.tank() : null;
	}
}
