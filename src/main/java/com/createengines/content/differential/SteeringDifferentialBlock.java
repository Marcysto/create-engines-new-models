package com.createengines.content.differential;

import com.createengines.registry.CEBlockEntities;

import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * A differential steered by redstone: the {@link DifferentialBlock}'s faces, but the split is forced by the signals on the
 * two shaftless faces beside the input, and only the face opposite the input locks it.
 */
public class SteeringDifferentialBlock extends DifferentialBlock {

	public SteeringDifferentialBlock(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntityType<? extends DifferentialBlockEntity> getBlockEntityType() {
		return CEBlockEntities.STEERING_DIFFERENTIAL.get();
	}
}
