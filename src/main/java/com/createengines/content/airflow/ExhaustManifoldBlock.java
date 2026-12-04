package com.createengines.content.airflow;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * A plain exhaust pipe, thin or Hi-flow. 2.8: when its run carries more exhaust heat than it takes
 * ({@link com.createengines.engine.sim.ManifoldHeat}) its flanges and wrapping glow faintly. The glow is only a look: nothing the
 * engine makes or does changes with it.
 */
public class ExhaustManifoldBlock extends PlainManifoldBlock {

	/** The run is carrying more heat than this pipe takes. */
	public static final BooleanProperty HOT = BooleanProperty.create("hot");

	public ExhaustManifoldBlock(Properties properties, boolean wide) {
		super(properties, PortKind.EXHAUST, wide);
		registerDefaultState(defaultBlockState().setValue(HOT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(HOT);
	}

	/** Lights or puts out the glow of the exhaust pipe at {@code pos}, if there is one in a loaded chunk; does nothing if it already is. */
	public static void setHot(Level level, BlockPos pos, boolean hot) {
		if (!level.isLoaded(pos))
			return;
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof ExhaustManifoldBlock && state.getValue(HOT) != hot)
			level.setBlock(pos, state.setValue(HOT, hot), Block.UPDATE_CLIENTS);
	}

	@Override
	protected boolean onlyLookChanged(BlockState state, BlockState other) {
		return other.is(this) && other.setValue(HOT, state.getValue(HOT)) == state;
	}
}
