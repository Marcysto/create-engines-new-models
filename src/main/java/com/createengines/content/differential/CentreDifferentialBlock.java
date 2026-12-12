package com.createengines.content.differential;

import com.createengines.registry.CEBlockEntities;

import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * The centre differential of an all-wheel drive: the {@link DifferentialBlock} with a torque split dial, so one output can
 * be given more of the torque than the other (see {@link com.createengines.engine.sim.DifferentialSplit}).
 */
public class CentreDifferentialBlock extends DifferentialBlock {

	public CentreDifferentialBlock(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntityType<? extends DifferentialBlockEntity> getBlockEntityType() {
		return CEBlockEntities.CENTRE_DIFFERENTIAL.get();
	}
}
