package com.createengines.content.differential;

import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;

import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A differential's dial, on the faces with no shaft; a block with two sets them at different heights. */
class DifferentialValueBox extends ValueBoxTransform.Sided {

	private final double y;

	DifferentialValueBox(double y) {
		this.y = y;
	}

	@Override
	protected Vec3 getSouthLocation() {
		return VecHelper.voxelSpace(8, y, 15.5);
	}

	@Override
	protected boolean isSideActive(BlockState state, Direction direction) {
		return direction != state.getValue(DirectionalAxisKineticBlock.FACING)
			&& direction.getAxis() != ((IRotate) state.getBlock()).getRotationAxis(state);
	}
}
