package com.createengines.content.differential;

import com.createengines.registry.CEBlockEntities;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A gearbox with no straight output: the drive goes in at its {@link #FACING} face and comes out of the two faces on the
 * block's rotation axis, both turning the same way, each at its own share of the input (see
 * {@link com.createengines.engine.sim.DifferentialSplit}). The three other faces are free for redstone: a signal locks it.
 */
public class DifferentialBlock extends DirectionalAxisKineticBlock implements IBE<DifferentialBlockEntity> {

	public DifferentialBlock(Properties properties) {
		super(properties);
	}

	/** The input face, and the two outputs on the rotation axis. */
	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face == state.getValue(FACING) || face.getAxis() == getRotationAxis(state);
	}

	/** A neighbour's signal may have changed: look at the lock again. */
	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos,
								boolean isMoving) {
		if (level.isClientSide)
			return;
		withBlockEntityDo(level, pos, DifferentialBlockEntity::updateLock);
	}

	/** After the shares changed: put the differential back on the network, as the Transmission does after a shift. */
	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		withBlockEntityDo(level, pos, be -> {
			RotationPropagator.handleRemoved(level, pos, be);
			RotationPropagator.handleAdded(level, pos, be);
		});
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof DifferentialBlockEntity be ? be.comparatorSignal() : 0;
	}

	@Override
	public Class<DifferentialBlockEntity> getBlockEntityClass() {
		return DifferentialBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends DifferentialBlockEntity> getBlockEntityType() {
		return CEBlockEntities.DIFFERENTIAL.get();
	}
}
