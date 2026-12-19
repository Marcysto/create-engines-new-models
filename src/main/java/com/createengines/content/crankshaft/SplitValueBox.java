package com.createengines.content.crankshaft;

import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The split angle's value box: below the throw angle's on each side, and shown only while a split pin is fitted on the throw. */
public class SplitValueBox extends SideValueBox {

	public SplitValueBox(float depth) {
		super(depth);
	}

	@Override
	protected Vec3 getSouthLocation() {
		return VecHelper.voxelSpace(8, 3, 14.5f);
	}

	@Override
	public boolean shouldRender(LevelAccessor level, BlockPos pos, BlockState state) {
		return fitted(state) && super.shouldRender(level, pos, state);
	}

	@Override
	public boolean testHit(LevelAccessor level, BlockPos pos, BlockState state, Vec3 localHit) {
		return fitted(state) && super.testHit(level, pos, state, localHit);
	}

	/** Whether {@code state} is a throw with a split pin fitted. */
	public static boolean fitted(BlockState state) {
		return state.hasProperty(CrankThrowBlock.SPLIT_PIN) && state.getValue(CrankThrowBlock.SPLIT_PIN);
	}
}
