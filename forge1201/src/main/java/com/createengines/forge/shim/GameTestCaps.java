package com.createengines.forge.shim;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;

/**
 * 1.21's {@code level.getCapability(capability, pos, side)}, as the GameTests ask it: 1.20.1 asks the block entity, and an
 * absent one or an absent capability is null, as on 1.21.
 */
public final class GameTestCaps {

	private GameTestCaps() {
	}

	public static <T> @Nullable T block(Level level, Capability<T> capability, BlockPos pos, @Nullable Direction side) {
		BlockEntity be = level.getBlockEntity(pos);
		return be == null ? null
			: be.getCapability(capability, side)
				.orElse(null);
	}
}
