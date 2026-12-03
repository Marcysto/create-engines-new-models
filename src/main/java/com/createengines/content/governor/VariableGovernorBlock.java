package com.createengines.content.governor;

import com.createengines.content.PartShapes;
import com.createengines.registry.CEBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A {@link GovernorBlock} whose redstone signal works as a hand throttle: it holds the engine at its low idle with no
 * signal, at its high idle at 15, and in a straight line between the two. It sits, scans and governs as a Governor does,
 * and with several on one engine the lowest speed asked still governs.
 */
public class VariableGovernorBlock extends GovernorBlock {

	public VariableGovernorBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return PartShapes.VARIABLE_GOVERNOR;
	}

	@Override
	public BlockEntityType<? extends GovernorBlockEntity> getBlockEntityType() {
		return CEBlockEntities.VARIABLE_GOVERNOR.get();
	}
}
