package com.createengines.content.airflow;

import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.CollisionContext;
import com.createengines.content.PartShapes;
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
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

import com.mojang.serialization.MapCodec;

/**
 * Where an intake or exhaust network meets the open air. Its mouth ({@link #FACING}) must not be covered by a solid
 * face, or nothing can flow through it. The back of it, opposite the mouth, is what connects: to a pipe, or straight
 * to a cylinder head.
 */
public class PortOpeningBlock extends DirectionalBlock implements AirflowPort, IWrenchable, ProperWaterloggedBlock {

	public static final DirectionProperty FACING = DirectionalBlock.FACING;

	private final PortKind kind;

	public PortOpeningBlock(Properties properties, PortKind kind) {
		super(properties);
		this.kind = kind;
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP)
			.setValue(WATERLOGGED, false));
	}

	public PortKind kind() {
		return kind;
	}

	@Override
	public boolean acceptsPipe(BlockState state, Direction side, PortKind kind) {
		return kind == this.kind && side == state.getValue(FACING)
			.getOpposite();
	}

	/** Whether air can get in or out of this opening's mouth. */
	public static boolean isOpen(BlockGetter level, BlockPos pos, BlockState state) {
		Direction mouth = state.getValue(FACING);
		BlockPos front = pos.relative(mouth);
		return !level.getBlockState(front)
			.isFaceSturdy(level, front, mouth.getOpposite());
	}

	/**
	 * Whether this opening's mouth is under a fluid, or the opening itself is waterlogged. An intake there draws water,
	 * not air, and an exhaust cannot push its gas out against it, so a flooded opening counts as shut. (An engine that
	 * itself sits in a fluid does not run at all: see {@code CylinderFault.SUBMERGED}.)
	 */
	public static boolean isFlooded(BlockGetter level, BlockPos pos, BlockState state) {
		BlockPos front = pos.relative(state.getValue(FACING));
		return !state.getFluidState()
			.isEmpty() || !level.getFluidState(front)
			.isEmpty()
			// On a moving structure, the sea the mouth is in is in the world and not in the plot
			|| level instanceof net.minecraft.world.level.Level world && com.createengines.compat.sable.SableCompat.fluidInWorldAt(world, front);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return (kind == PortKind.INTAKE ? PartShapes.AIR_INTAKE : PartShapes.EXHAUST_OUTLET)[state.getValue(FACING)
			.ordinal()];
	}

	@Override
	protected MapCodec<? extends DirectionalBlock> codec() {
		throw new UnsupportedOperationException();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, WATERLOGGED);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		return withWater(defaultBlockState().setValue(FACING, context.getClickedFace()), context);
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
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		// Also when a wrench turns it: pipes beside its newly open faces join, as they do for a newly placed one
		if (!oldState.is(this) || oldState.getValue(FACING) != state.getValue(FACING))
			Pipes.attachNeighbours(level, pos, state);
		EngineTopology.markDirty(level, pos);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		super.onRemove(state, level, pos, newState, movedByPiston);
		EngineTopology.markDirty(level, pos);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
								   BlockPos neighborPos, boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
		if (neighborPos.equals(pos.relative(state.getValue(FACING))))
			EngineTopology.markDirty(level, pos);
	}
}
