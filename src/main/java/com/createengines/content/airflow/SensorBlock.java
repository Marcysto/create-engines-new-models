package com.createengines.content.airflow;

import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A length of pipe with a sensor in it. It joins pipes exactly as a manifold does, and reads what flows through the
 * network it sits in: the engine hands each reading to its block entity, which shows it on goggles. It puts out no
 * redstone unless a subclass does: these are pipes, run past blowers and camshafts that act on any signal beside them.
 */
public abstract class SensorBlock<T extends SensorBlockEntity> extends ManifoldBlock implements IBE<T> {

	protected SensorBlock(Properties properties, PortKind kind) {
		super(properties, kind);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		super.onRemove(state, level, pos, newState, movedByPiston);
		// Whatever it was powering has to notice that the signal is gone
		if (!level.isClientSide && !state.is(newState.getBlock()))
			level.updateNeighborsAt(pos, this);
	}
}
