package com.createengines.content.airflow;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.topology.EngineTopology;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Rotation;

/**
 * A core in a box that sits in an intake run: the intake pipes join its two ends along {@link #AXIS}. The charge-air cooler and
 * the air filter are both one.
 */
public abstract class IntakeCoreBlock extends Block implements InlineDuct, IWrenchable, ProperWaterloggedBlock {

	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

	protected IntakeCoreBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X)
			.setValue(WATERLOGGED, false));
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		throw new UnsupportedOperationException();
	}

	/** Pipes join the two ends of the core, which is where the air goes in and out. */
	@Override
	public boolean acceptsPipe(BlockState state, Direction side, PortKind kind) {
		return kind == PortKind.INTAKE && side.getAxis() == state.getValue(AXIS);
	}

	@Override
	public @Nullable PortKind kindFacingHead(BlockState state, Direction face) {
		return acceptsPipe(state, face, PortKind.INTAKE) ? PortKind.INTAKE : null;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, WATERLOGGED);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		return withWater(defaultBlockState().setValue(AXIS, context.getClickedFace()
			.getAxis()), context);
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return fluidState(state);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
									 LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
		updateWater(level, state, pos);
		return state;
	}


	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shapes()[state.getValue(AXIS)
			.ordinal()];
	}

	/** This part's outline, one shape per axis. */
	protected abstract VoxelShape[] shapes();

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return switch (rotation) {
			case COUNTERCLOCKWISE_90, CLOCKWISE_90 -> switch (state.getValue(AXIS)) {
				case X -> state.setValue(AXIS, Direction.Axis.Z);
				case Z -> state.setValue(AXIS, Direction.Axis.X);
				default -> state;
			};
			default -> state;
		};
	}

	/** A wrench turns the core to the next axis, which cuts any pipe that no longer fits. */
	@Override
	public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
		Direction.Axis[] all = Direction.Axis.values();
		return originalState.setValue(AXIS, all[(originalState.getValue(AXIS)
			.ordinal() + 1) % all.length]);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (!oldState.is(this) || oldState.getValue(AXIS) != state.getValue(AXIS))
			Pipes.attachNeighbours(level, pos, state);
		EngineTopology.markDirty(level, pos);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		super.onRemove(state, level, pos, newState, movedByPiston);
		EngineTopology.markDirty(level, pos);
	}
}
