package com.createengines.content.pack;

import com.createengines.content.blueprint.BlueprintItem;
import com.createengines.content.blueprint.RecordedBlueprint;
import com.createengines.registry.CELang;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Engine Bench (benchtop designer, docs/ROADMAP-3.0.md, stage 1): where a design is packed. Packing happens nowhere else.
 * Use a recorded Blueprint on it and it packs that engine at the size the bench is set to, taking the parts from the player (a
 * creative player pays nothing) and handing back a Packed Engine item; use it with an empty hand to change the size. The 3D editor
 * of stage 2 replaces the blueprint in the hand.
 */
public class EngineBenchBlock extends Block implements IWrenchable {

	/** Index into {@link PackSize#values}: 0 is 1/2, 1 is 1/4, 2 is 1/8. */
	public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, PackSize.values().length - 1);

	public EngineBenchBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(SIZE, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SIZE);
	}

	/** The size this bench packs at. */
	public static PackSize sizeOf(BlockState state) {
		return PackSize.values()[state.getValue(SIZE)];
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hit) {
		RecordedBlueprint recorded = stack.getItem() instanceof BlueprintItem ? BlueprintItem.recorded(stack) : null;
		if (recorded == null)
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		if (!level.isClientSide) {
			PackSize size = sizeOf(state);
			EngineBench.report(player, EngineBench.pack(player, level, recorded, size), recorded.name(), size);
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide) {
			BlockState next = state.cycle(SIZE);
			level.setBlock(pos, next, UPDATE_ALL);
			player.displayClientMessage(CELang.translate("bench.size", EngineBench.sizeName(sizeOf(next)))
				.component()
				.copy()
				.withStyle(ChatFormatting.GOLD), true);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
