package com.createengines.content.blueprint;

import org.jetbrains.annotations.Nullable;

import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CEComponents;
import com.createengines.registry.CEItems;
import com.createengines.registry.CELang;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.ChatFormatting;
import com.createengines.content.WallSheetJoins;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A frame for a wall (or a floor or ceiling) that shows a recorded blueprint as its drawing and the figures from its
 * Maker's Plate. Right-click it with a recorded Blueprint to hang it; sneak with an empty hand to take it back; an empty hand
 * otherwise reads it, as the sheet does. A frame that is broken gives up its blueprint. Only for looks: it changes nothing
 * about any engine.
 */
public class FramedBlueprintBlock extends DirectionalBlock implements IWrenchable, IBE<FramedBlueprintBlockEntity> {

	public static final DirectionProperty FACING = DirectionalBlock.FACING;

	/** Joined on the paper's far side down, to the left, up and to the right: the frame runs on into that neighbour. */
	// Created here, where they have always been (the shipped names are pinned to this class); the Maker's Plate shares them
	public static final BooleanProperty JOIN_DOWN = BooleanProperty.create("join_down");
	public static final BooleanProperty JOIN_LEFT = BooleanProperty.create("join_left");
	public static final BooleanProperty JOIN_UP = BooleanProperty.create("join_up");
	public static final BooleanProperty JOIN_RIGHT = BooleanProperty.create("join_right");

	private static final VoxelShape[] SHAPES = new VoxelShape[6 * 16];

	static {
		for (Direction facing : Direction.values())
			for (int mask = 0; mask < 16; mask++) {
				float x0 = (mask & 8) != 0 ? 0 : 2, x1 = (mask & 2) != 0 ? 16 : 14;
				float z0 = (mask & 1) != 0 ? 0 : 2, z1 = (mask & 4) != 0 ? 16 : 14;
				SHAPES[facing.ordinal() * 16 + mask] = WallSheetJoins.turnedBox(facing, x0, 0, z0, x1, 1.5f, z1);
			}
	}

	public FramedBlueprintBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP)
			.setValue(JOIN_DOWN, false)
			.setValue(JOIN_LEFT, false)
			.setValue(JOIN_UP, false)
			.setValue(JOIN_RIGHT, false));
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState().setValue(FACING, context.getClickedFace());
		return canSurvive(state, context.getLevel(), context.getClickedPos()) ? state : null;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		BlockState support = level.getBlockState(pos.relative(state.getValue(FACING)
			.getOpposite()));
		return !support.isAir() && !support.canBeReplaced() && support.getFluidState()
			.isEmpty();
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos,
								   boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
		if (level.isClientSide)
			return;
		if (!canSurvive(state, level, pos))
			level.destroyBlock(pos, true);
		else if (!level.getBlockTicks()
			.hasScheduledTick(pos, this))
			level.scheduleTick(pos, this, 1);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (!level.isClientSide && !oldState.is(this))
			level.scheduleTick(pos, this, 1);
	}

	/** Frames saved before they could join (or loaded into a changed neighbourhood) settle a moment after they load. */
	@Override
	protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
		WallSheetJoins.settleGroup(level, pos, FramedBlueprintBlock.class);
	}


	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
											  InteractionHand hand, BlockHitResult hit) {
		RecordedBlueprint offered = BlueprintItem.recorded(stack);
		if (offered == null || !(level.getBlockEntity(pos) instanceof FramedBlueprintBlockEntity frame))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (level.isClientSide)
			return ItemInteractionResult.SUCCESS;
		if (frame.plan() != null) {
			player.displayClientMessage(CELang.translate("blueprint.frame.full")
				.component()
				.copy()
				.withStyle(ChatFormatting.RED), true);
			return ItemInteractionResult.CONSUME;
		}
		frame.hang(offered);
		if (!player.isCreative())
			stack.shrink(1);
		level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8f, 1.0f);
		return ItemInteractionResult.CONSUME;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof FramedBlueprintBlockEntity frame) || frame.plan() == null)
			return InteractionResult.PASS;
		if (!player.isShiftKeyDown()) {
			if (level.isClientSide)
				BlueprintViewer.open(frame.plan());
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (!level.isClientSide) {
			ItemStack back = frame.take();
			if (!player.getInventory()
				.add(back))
				player.drop(back, false);
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8f, 1.0f);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/**
	 * A wrench turns the drawing a quarter turn, on a frame that holds a blueprint or belongs to a sheet that shows one (the
	 * turn is kept by the frame that draws the sheet). A frame with nothing to show is turned as it always was.
	 */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		if (!(level.getBlockEntity(context.getClickedPos()) instanceof FramedBlueprintBlockEntity frame))
			return IWrenchable.super.onWrenched(state, context);
		FramedBlueprintBlockEntity source = frame.sheetSource();
		if (source == null)
			return IWrenchable.super.onWrenched(state, context);
		if (!level.isClientSide) {
			source.turnDisplay();
			IWrenchable.playRotateSound(level, context.getClickedPos());
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && !level.isClientSide && !movedByPiston
			&& level.getBlockEntity(pos) instanceof FramedBlueprintBlockEntity frame
			&& frame.plan() != null)
			Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, frame.take());
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	/**
	 * The way the paper reads to the right, in the world, for a frame facing {@code facing}: the same turn the blockstate
	 * and {@link com.createengines.client.FramedBlueprintRenderer} give the face (the paper's x runs to the model's west).
	 */
	public static Direction paperRight(Direction facing) {
		return WallSheetJoins.paperRight(facing);
	}

	/** The way the paper reads downward, in the world. */
	public static Direction paperDown(Direction facing) {
		return WallSheetJoins.paperDown(facing);
	}

	/** The blueprint item that holds {@code plan}. */
	static ItemStack blueprintItem(RecordedBlueprint plan) {
		ItemStack stack = new ItemStack(CEItems.BLUEPRINT.get());
		stack.set(CEComponents.BLUEPRINT.get(), plan);
		return stack;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(FACING)
			.ordinal() * 16 + WallSheetJoins.mask(state)];
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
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
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, JOIN_DOWN, JOIN_LEFT, JOIN_UP, JOIN_RIGHT);
	}

	@Override
	protected MapCodec<? extends DirectionalBlock> codec() {
		throw new UnsupportedOperationException();
	}

	@Override
	public Class<FramedBlueprintBlockEntity> getBlockEntityClass() {
		return FramedBlueprintBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends FramedBlueprintBlockEntity> getBlockEntityType() {
		return CEBlockEntities.FRAMED_BLUEPRINT.get();
	}
}
