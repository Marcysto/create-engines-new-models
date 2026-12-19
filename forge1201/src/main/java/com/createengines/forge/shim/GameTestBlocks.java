package com.createengines.forge.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertPosException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 1.21's {@code GameTestHelper.getBlockEntity} is generic and fails the test when there is no block entity; 1.20.1's
 * returns a plain {@link BlockEntity}, or null. This is the 1.21 one, so the mod's GameTests read the same on both.
 */
public final class GameTestBlocks {

	private GameTestBlocks() {
	}

	@SuppressWarnings("unchecked")
	public static <T extends BlockEntity> T at(GameTestHelper helper, BlockPos pos) {
		BlockPos absolute = helper.absolutePos(pos);
		BlockEntity be = helper.getLevel()
			.getBlockEntity(absolute);
		if (be == null)
			throw new GameTestAssertPosException("Missing block entity", absolute, pos, helper.getTick());
		return (T) be;
	}
}
