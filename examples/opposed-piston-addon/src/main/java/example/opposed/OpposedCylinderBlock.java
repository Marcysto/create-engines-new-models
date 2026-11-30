package example.opposed;

import com.createengines.api.EngineExtensions;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * The block that goes between two crankshafts. Its {@code axis} is the way the bore runs, from one crank to the other: place it by
 * looking at a crank. A redstone signal closes the injectors, from wide open with none to shut at full strength.
 */
public class OpposedCylinderBlock extends BaseEntityBlock {

	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
	public static final MapCodec<OpposedCylinderBlock> CODEC = simpleCodec(OpposedCylinderBlock::new);

	public OpposedCylinderBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any()
			.setValue(AXIS, Direction.Axis.Z));
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(AXIS, context.getNearestLookingDirection()
			.getAxis());
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new OpposedCylinderBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide ? null
			: createTickerHelper(type, OpposedAddon.CYLINDER_ENTITY.get(), OpposedCylinderBlockEntity::serverTick);
	}

	/**
	 * A block broken by a player is reported to the engine for any block a provider watches. This covers the ways it can go that
	 * report nothing (a command, a piston, another mod), by asking the engines at the two ends of the bore to build again.
	 */
	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
		super.onRemove(state, level, pos, now, moving);
		if (!now.is(this))
			for (Direction.AxisDirection end : Direction.AxisDirection.values())
				EngineExtensions.rebuild(level, pos.relative(Direction.fromAxisAndDirection(state.getValue(AXIS), end)));
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		if (level.getBlockEntity(pos) instanceof OpposedCylinderBlockEntity cylinder)
			cylinder.readSignal();
	}
}
