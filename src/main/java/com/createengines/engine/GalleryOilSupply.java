package com.createengines.engine;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.head.GalleryMember;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** The oil gallery shared by every cylinder head on a crankshaft, which feeds the whole engine. */
public final class GalleryOilSupply extends TankOilSupply {

	public GalleryOilSupply(Level level, List<BlockPos> heads) {
		super(level, heads);
	}

	@Override
	@Nullable FluidTank tankOf(@Nullable BlockEntity part) {
		return part instanceof GalleryMember head ? head.oilTank() : null;
	}
}
