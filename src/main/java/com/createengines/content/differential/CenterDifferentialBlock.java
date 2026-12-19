package com.createengines.content.differential;

import com.createengines.registry.CEBlockEntities;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.kinetics.base.IRotate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * The center differential of an all-wheel drive, laid out as a transfer case: the drive goes in at the {@link #FACING}
 * face (on top, as placed), and the front and rear outputs leave the two faces on the rotation axis, opposite each other
 * ({@link #frontOutput}; {@link #FLIPPED} picks which end is the front, and a wrench on either of them swaps it).
 */
public class CenterDifferentialBlock extends DifferentialBlock {

	/** The front output is on the negative end of the rotation axis instead of the positive one. */
	public static final BooleanProperty FLIPPED = BooleanProperty.create("flipped");

	public CenterDifferentialBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FLIPPED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FLIPPED));
	}

	/** The face the front output leaves by. */
	public Direction frontOutput(BlockState state) {
		return Direction.fromAxisAndDirection(getRotationAxis(state),
			state.getValue(FLIPPED) ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
	}

	/**
	 * Input on top, the front output away from the player and the rear towards them. Shafts already waiting beside it
	 * decide the line instead, when there are some on one line only.
	 */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		LevelReader level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction look = context.getHorizontalDirection();
		Direction.Axis line = look.getAxis();
		Direction.Axis other = line == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
		if (!shaftOn(level, pos, line) && shaftOn(level, pos, other))
			line = other;
		BlockState state = defaultBlockState().setValue(FACING, Direction.UP)
			.setValue(AXIS_ALONG_FIRST_COORDINATE, line == Direction.Axis.X);
		boolean flip = line == look.getAxis() && look.getAxisDirection() == Direction.AxisDirection.NEGATIVE;
		return state.setValue(FLIPPED, flip);
	}

	private static boolean shaftOn(LevelReader level, BlockPos pos, Direction.Axis line) {
		return shaftAt(level, pos, Direction.get(Direction.AxisDirection.POSITIVE, line))
			|| shaftAt(level, pos, Direction.get(Direction.AxisDirection.NEGATIVE, line));
	}

	private static boolean shaftAt(LevelReader level, BlockPos pos, Direction side) {
		BlockState there = level.getBlockState(pos.relative(side));
		return there.getBlock() instanceof IRotate rotate
			&& rotate.hasShaftTowards(level, pos.relative(side), there, side.getOpposite());
	}

	/** A wrench on a face of the front output's axis moves it across; anywhere else turns the block as usual. */
	@Override
	public BlockState getRotatedBlockState(BlockState state, Direction face) {
		return face.getAxis() == getRotationAxis(state) ? state.cycle(FLIPPED) : super.getRotatedBlockState(state, face);
	}

	@Override
	protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
		return super.areStatesKineticallyEquivalent(oldState, newState)
			&& oldState.getValue(FACING) == newState.getValue(FACING)
			&& oldState.getValue(FLIPPED) == newState.getValue(FLIPPED);
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return keepSide(super.rotate(state, rotation), rotation.rotate(frontOutput(state)));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return keepSide(super.mirror(state, mirror), mirror.mirror(frontOutput(state)));
	}

	@Override
	public BlockState transform(BlockState state, StructureTransform transform) {
		Direction side = frontOutput(state);
		if (transform.mirror != null)
			side = transform.mirrorFacing(side);
		return keepSide(super.transform(state, transform), transform.rotateFacing(side));
	}

	/** The turned or mirrored state, with the front output on the face it turned to. */
	private static BlockState keepSide(BlockState turned, Direction side) {
		return turned.setValue(FLIPPED, side.getAxisDirection() == Direction.AxisDirection.NEGATIVE);
	}

	@Override
	public BlockEntityType<? extends DifferentialBlockEntity> getBlockEntityType() {
		return CEBlockEntities.CENTER_DIFFERENTIAL.get();
	}
}
