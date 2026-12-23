package com.createengines.content.pack;

import org.jetbrains.annotations.Nullable;

import com.createengines.registry.CEBlockEntities;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;

/**
 * A packed engine (benchtop designer, docs/ROADMAP-3.0.md): a design running at a fraction of its size, offering its shaft on
 * the {@link #FACING} face. The design and its size are in the block entity; nothing but the bench puts one there. It can be waterlogged, and a waterlogged pack does not run.
 */
public class PackedEngineBlock extends DirectionalKineticBlock implements IBE<PackedEngineBlockEntity>, ProperWaterloggedBlock {

	public PackedEngineBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(WATERLOGGED);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState placed = super.getStateForPlacement(context);
		return placed == null ? null : withWater(placed, context);
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return fluidState(state);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		updateWater(level, state, pos);
		return super.updateShape(state, direction, neighbourState, level, pos, neighbourPos);
	}

	@Override
	public Direction.Axis getRotationAxis(BlockState state) {
		return state.getValue(FACING)
			.getAxis();
	}

	/** Only the output face carries a shaft. */
	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face == state.getValue(FACING);
	}

	/**
	 * Sneak and wrench sets the engine down at full size (see {@link PackUnpacker}). A pack holding nothing is an empty casing and
	 * is picked up as any wrenched block is.
	 */
	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		if (!(level.getBlockEntity(context.getClickedPos()) instanceof PackedEngineBlockEntity pack) || pack.currentDesign() == null
			|| context.getPlayer() == null)
			return super.onSneakWrenched(state, context);
		if (level instanceof ServerLevel server)
			PackUnpacker.report(context.getPlayer(), PackUnpacker.unpack(context.getPlayer(), server, context.getClickedPos()));
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public Class<PackedEngineBlockEntity> getBlockEntityClass() {
		return PackedEngineBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends PackedEngineBlockEntity> getBlockEntityType() {
		return CEBlockEntities.PACKED_ENGINE.get();
	}
}
