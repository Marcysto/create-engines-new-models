package com.createengines.content.differential;

import com.createengines.registry.CEBlockEntities;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Two engines onto one load: the output shaft is on the {@link #FACING} face, and the two faces on the rotation axis take
 * the ends of two crankshafts, which it reads (see {@link SummingDifferentialBlockEntity}) but does not connect to, so each
 * engine stays in its own Create network.
 */
public class SummingDifferentialBlock extends DirectionalAxisKineticBlock implements IBE<SummingDifferentialBlockEntity> {

	public SummingDifferentialBlock(Properties properties) {
		super(properties);
	}

	/** Only the output carries a shaft: an input face joined to the engine's network would put both engines on one. */
	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face == state.getValue(FACING);
	}

	@Override
	public Class<SummingDifferentialBlockEntity> getBlockEntityClass() {
		return SummingDifferentialBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SummingDifferentialBlockEntity> getBlockEntityType() {
		return CEBlockEntities.SUMMING_DIFFERENTIAL.get();
	}
}
