package com.createengines.content.pack;

import org.jetbrains.annotations.Nullable;

import com.createengines.registry.CEBlockEntities;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * A packed engine (benchtop designer, docs/ROADMAP-3.0.md): a design running at a fraction of its size, offering its shaft on
 * the {@link #FACING} face. The design and its size are in the block entity; nothing but the designer puts one there. It can be waterlogged, and a waterlogged pack does not run.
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

	/** Drawn by its renderer: the design in miniature, or the casing's own model when it holds none. */
	@Override
	public RenderShape getRenderShape(BlockState state) {
		return RenderShape.ENTITYBLOCK_ANIMATED;
	}

	/** The design's own shapes at its size (the whole block for an empty casing). */
	@Override
	public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		return world.getBlockEntity(pos) instanceof PackedEngineBlockEntity pack ? pack.outline(pos) : Shapes.block();
	}

	@Override
	public Direction.Axis getRotationAxis(BlockState state) {
		return state.getValue(FACING)
			.getAxis();
	}

	/** The item's design is in the block entity by now: lay the rest of its casing. */
	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (level.getBlockEntity(pos) instanceof PackedEngineBlockEntity pack)
			pack.layCasing();
	}

	/** A pack that goes takes its casing with it. */
	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PackedEngineBlockEntity pack)
			pack.clearCasing();
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		return byHand(stack, state, level, level.getBlockEntity(pos) instanceof PackedEngineBlockEntity pack ? pack : null,
			player, hand);
	}

	/** An empty hand on any cell of a pack is told how to use it ({@link PackGuide}). */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		return explain(level, level.getBlockEntity(pos) instanceof PackedEngineBlockEntity pack ? pack : null, player);
	}

	static InteractionResult explain(Level level, @Nullable PackedEngineBlockEntity pack, Player player) {
		// The client is never sent the design, only how it looks
		if (pack == null || (level.isClientSide ? pack.view() == null : pack.design() == null))
			return InteractionResult.PASS;
		if (!level.isClientSide)
			PackGuide.explain(player, pack);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/**
	 * A bucket or can used on any cell of a pack pours into it or draws off its used oil, as at an oil sump, whichever face it
	 * is clicked on: a hand is not a pipe. A container is never emptied into the world beside the pack, but an empty bucket
	 * still lifts the water out of a drowned one.
	 */
	static ItemInteractionResult byHand(ItemStack stack, BlockState state, Level level, @Nullable PackedEngineBlockEntity pack,
		Player player, InteractionHand hand) {
		if (pack == null || state.getValue(WATERLOGGED) && stack.is(Items.BUCKET) || FluidUtil.getFluidHandler(stack)
			.isEmpty())
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (!level.isClientSide)
			FluidUtil.interactWithFluidHandler(player, hand, pack.fluidCapability(null));
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	/** A pack with a design keeps its shaft where the design's is: the wrench does not turn it. */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		if (context.getLevel()
			.getBlockEntity(context.getClickedPos()) instanceof PackedEngineBlockEntity pack && pack.casing() != null
			&& (pack.casing()
				.face() != null || pack.casing()
					.volume() > 1))
			return InteractionResult.PASS;
		return super.onWrenched(state, context);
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
