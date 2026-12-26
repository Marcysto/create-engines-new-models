package com.createengines.content.pack;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One of the other cells of a packed engine bigger than one block (benchtop designer, docs/ROADMAP-3.0.md). It is the pack as far
 * as a player can tell: breaking it breaks the pack, the wrench, goggles and pipes reach the pack through it, and it has no item
 * of its own. A part whose pack is gone removes itself.
 */
public class PackedPartBlock extends Block implements IBE<PackedPartBlockEntity>, IWrenchable, ProperWaterloggedBlock,
	IProxyHoveringInformation {

	public PackedPartBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(WATERLOGGED);
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return fluidState(state);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState, LevelAccessor level,
		BlockPos pos, BlockPos neighbourPos) {
		updateWater(level, state, pos);
		return state;
	}

	/** The pack this part belongs to, if it is still there. */
	private static @Nullable PackedEngineBlockEntity packOf(LevelReader level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof PackedPartBlockEntity part && part.pack() != null
			&& level.getBlockEntity(part.pack()) instanceof PackedEngineBlockEntity pack ? pack : null;
	}

	/** A bucket or can on any cell is one on the pack. */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		return PackedEngineBlock.byHand(stack, state, level, packOf(level, pos), player, hand);
	}

	/** Drawn by the pack's own renderer, which draws the whole design. */
	@Override
	public RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		return world.getBlockEntity(pos) instanceof PackedPartBlockEntity part && part.pack() != null
			&& world.getBlockEntity(part.pack()) instanceof PackedEngineBlockEntity pack ? pack.outline(pos) : Shapes.block();
	}

	/** Breaking a part by any means but the pack's own going takes the whole pack, which drops its item. */
	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		PackedEngineBlockEntity pack = state.is(newState.getBlock()) || movedByPiston || level.isClientSide ? null : packOf(level, pos);
		IBE.onRemove(state, level, pos, newState);
		if (pack != null && !pack.isRemoved() && level.getBlockState(pack.getBlockPos())
			.is(CEPackBlocks.PACKED_ENGINE.get()))
			level.destroyBlock(pack.getBlockPos(), true);
	}

	/**
	 * A part of a pack drops nothing of its own, since the pack it breaks drops the item; one that belongs to no pack (set down by
	 * a command, or left behind) gives back an empty Packed Engine, which is worth nothing: never a casing nobody paid.
	 */
	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PackedPartBlockEntity part && part.claimed()
			? List.of()
			: List.of(new ItemStack(CEPackBlocks.PACKED_ENGINE.asItem()));
	}

	/** A creative player's break drops nothing, as for any block. */
	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		PackedEngineBlockEntity pack = level.isClientSide || !player.isCreative() ? null : packOf(level, pos);
		if (pack != null)
			level.destroyBlock(pack.getBlockPos(), false, player);
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		return PackedEngineBlock.explain(level, packOf(level, pos), player);
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	/** Sneak and wrench on any cell is sneak and wrench on the pack. */
	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		PackedEngineBlockEntity pack = packOf(level, context.getClickedPos());
		if (pack == null || context.getPlayer() == null)
			return InteractionResult.PASS;
		if (level instanceof net.minecraft.server.level.ServerLevel server)
			PackUnpacker.report(context.getPlayer(), PackUnpacker.unpack(context.getPlayer(), server, pack.getBlockPos()));
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
		PackedEngineBlockEntity pack = packOf(level, pos);
		return pack == null ? pos : pack.getBlockPos();
	}

	@Override
	public Class<PackedPartBlockEntity> getBlockEntityClass() {
		return PackedPartBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends PackedPartBlockEntity> getBlockEntityType() {
		return CEBlockEntities.PACKED_PART.get();
	}
}
