package com.createengines.content.differential;

import com.createengines.registry.CEBlockEntities;

import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * The torque-sensing differential: the {@link DifferentialBlock}'s faces and redstone lock, but its bias follows the loads
 * instead of a dial (see {@link com.createengines.engine.sim.DifferentialSplit#torsen}).
 */
public class TorsenDifferentialBlock extends DifferentialBlock {

	public TorsenDifferentialBlock(Properties properties) {
		super(properties);
	}

	@Override
	public Class<DifferentialBlockEntity> getBlockEntityClass() {
		return DifferentialBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends DifferentialBlockEntity> getBlockEntityType() {
		return CEBlockEntities.TORSEN_DIFFERENTIAL.get();
	}
}
