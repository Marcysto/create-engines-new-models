package com.createengines.content.airflow;

import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.ArrayList;
import java.util.List;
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
 * Where an intake or exhaust network meets the open air. An exhaust outlet's mouth ({@link #FACING}) must not be covered
 * by a solid face, or nothing can flow through it. An air intake is a filter with a closed end: it breathes through its
 * four sides, and is shut only when all four are covered. The back of either, opposite {@code FACING}, is what connects:
 * to a pipe, or straight to a cylinder head.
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

	/** Whether air passes through this opening on {@code side}: an outlet's mouth, or one of an intake's filter sides. */
	public static boolean breathesThrough(BlockState state, Direction side) {
		Direction facing = state.getValue(FACING);
		return ((PortOpeningBlock) state.getBlock()).kind == PortKind.INTAKE ? side.getAxis() != facing.getAxis()
			: side == facing;
	}

	/** The sides of this opening that air can get through: those it breathes through that no solid face covers. */
	public static List<Direction> openSides(BlockGetter level, BlockPos pos, BlockState state) {
		List<Direction> open = new ArrayList<>(4);
		for (Direction side : Direction.values())
			if (breathesThrough(state, side) && !covered(level, pos, side))
				open.add(side);
		return open;
	}

	/** Whether air can get in or out of this opening at all. */
	public static boolean isOpen(BlockGetter level, BlockPos pos, BlockState state) {
		for (Direction side : Direction.values())
			if (breathesThrough(state, side) && !covered(level, pos, side))
				return true;
		return false;
	}

	/**
	 * Whether this opening is under a fluid, which counts as shut: an intake there draws water, not air, and an exhaust
	 * cannot push its gas out against it. A waterlogged one always is. An outlet also is with a fluid at its mouth. An
	 * intake also is with a fluid over it, or with all four sides shut and a fluid what shuts at least one of them, so
	 * water beside it or against its closed end does not flood it. (An engine that itself sits in a fluid does not run
	 * at all: see {@code CylinderFault.SUBMERGED}.)
	 */
	public static boolean isFlooded(BlockGetter level, BlockPos pos, BlockState state) {
		if (!state.getFluidState()
			.isEmpty())
			return true;
		Direction facing = state.getValue(FACING);
		if (((PortOpeningBlock) state.getBlock()).kind == PortKind.EXHAUST)
			return wet(level, pos.relative(facing));
		// Over it, unless that is where its pipe is
		if (facing != Direction.DOWN && wet(level, pos.above()))
			return true;
		boolean anyWet = false;
		for (Direction side : Direction.values()) {
			if (!breathesThrough(state, side))
				continue;
			if (wet(level, pos.relative(side)))
				anyWet = true;
			else if (!covered(level, pos, side))
				return false;
		}
		return anyWet;
	}

	private static boolean covered(BlockGetter level, BlockPos pos, Direction side) {
		BlockPos next = pos.relative(side);
		return level.getBlockState(next)
			.isFaceSturdy(level, next, side.getOpposite());
	}

	private static boolean wet(BlockGetter level, BlockPos cell) {
		return !level.getFluidState(cell)
			.isEmpty()
			// On a moving structure, the sea round it is in the world and not in the plot
			|| level instanceof net.minecraft.world.level.Level world
				&& com.createengines.compat.sable.SableCompat.fluidInWorldAt(world, cell);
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
		Direction facing = state.getValue(FACING);
		// An outlet minds its mouth; an intake its sides and what is over it, so everything but its pipe
		if (kind == PortKind.EXHAUST ? neighborPos.equals(pos.relative(facing))
			: !neighborPos.equals(pos.relative(facing.getOpposite())))
			EngineTopology.markDirty(level, pos);
	}
}
