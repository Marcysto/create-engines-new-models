package com.createengines.content.refinery;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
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
 * A Column Section packed with catalyst: a part of the column's own body that a route with {@code "bed": true} needs. In the wear
 * mode it wears as feed passes through it ({@link #WEAR} 0 fresh to {@link #SPENT} used up), and a zinc ingot packed in by hand
 * takes one step of wear off. Out of the wear mode it never wears. The wear is a block state, so it needs no block entity.
 */
public class CatalystSectionBlock extends ColumnSectionBlock {

	public static final int SPENT = 3;
	public static final IntegerProperty WEAR = IntegerProperty.create("wear", 0, SPENT);

	public CatalystSectionBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(WEAR, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(WEAR);
	}

	/** Whether it still catalyses. */
	public static boolean works(BlockState state) {
		return state.getBlock() instanceof CatalystSectionBlock && state.getValue(WEAR) < SPENT;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
											  InteractionHand hand, BlockHitResult hit) {
		if (!isZinc(stack) || state.getValue(WEAR) == 0)
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		if (!level.isClientSide) {
			level.setBlock(pos, state.setValue(WEAR, state.getValue(WEAR) - 1), 3);
			level.playSound(null, pos, SoundEvents.GRAVEL_PLACE, SoundSource.BLOCKS, 0.8f, 1.2f);
			if (!player.getAbilities().instabuild)
				stack.shrink(1);
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	private static boolean isZinc(ItemStack stack) {
		return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem())
			.getPath()
			.equals("zinc_ingot");
	}
}
