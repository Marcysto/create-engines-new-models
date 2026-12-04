package com.createengines.content.plate;

import com.createengines.content.CasingPaint;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The enamel on a Maker's Plate: a dye colours its face, or its rim when the player sneaks; water washes both back to bare
 * brass; a glow ink sac makes the text glow and an ink sac puts it out. The same rules as {@link CasingPaint}: a dye or a sac
 * is used up outside creative, water is kept, and something already on passes. Only looks: nothing about the engine changes.
 */
public final class PlateFinish {

	private PlateFinish() {}

	/** What an item does to the plate, or passes if it is not one of the finishing items or would change nothing. */
	public static ItemInteractionResult apply(ItemStack stack, MakerPlateBlockEntity plate, Level level, BlockPos pos, Player player) {
		CasingPaint face = plate.facePaint();
		CasingPaint rim = plate.rimPaint();
		boolean glow = plate.glows();
		SoundEvent sound;
		boolean usedUp;
		if (stack.getItem() instanceof DyeItem dye) {
			CasingPaint paint = CasingPaint.of(dye.getDyeColor());
			if (player.isShiftKeyDown())
				rim = paint;
			else
				face = paint;
			sound = SoundEvents.DYE_USE;
			usedUp = true;
		} else if (stack.is(Items.WATER_BUCKET)) {
			face = CasingPaint.NONE;
			rim = CasingPaint.NONE;
			sound = SoundEvents.BUCKET_EMPTY;
			usedUp = false;
		} else if (stack.is(Items.GLOW_INK_SAC)) {
			glow = true;
			sound = SoundEvents.GLOW_INK_SAC_USE;
			usedUp = true;
		} else if (stack.is(Items.INK_SAC)) {
			glow = false;
			sound = SoundEvents.INK_SAC_USE;
			usedUp = true;
		} else
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (face == plate.facePaint() && rim == plate.rimPaint() && glow == plate.glows())
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (!level.isClientSide) {
			plate.finish(face, rim, glow);
			level.playSound(null, pos, sound, SoundSource.BLOCKS, 1, 1);
			if (usedUp && !player.isCreative())
				stack.shrink(1);
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	/**
	 * A player who sneaks with an item in hand never reaches the block's own use, so a sneaking dye on a plate (the rim) is let
	 * through to it here.
	 */
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (event.getEntity()
			.isShiftKeyDown() && event.getItemStack()
				.getItem() instanceof DyeItem
			&& event.getLevel()
				.getBlockState(event.getPos())
				.getBlock() instanceof MakerPlateBlock)
			event.setUseBlock(TriState.TRUE);
	}

	/**
	 * The colour the text is stamped in: near-black brown on bare brass, which is pale brushed brass so the two stand well
	 * apart, and on paint whichever of dark or pale reads better against it.
	 */
	public static int textColour(CasingPaint face) {
		if (face == CasingPaint.NONE)
			return BARE_TEXT;
		int tint = face.tint();
		double luminance = 0.2126 * (tint >> 16 & 0xFF) + 0.7152 * (tint >> 8 & 0xFF) + 0.0722 * (tint & 0xFF);
		return luminance > 110 ? 0x1A1208 : 0xF2E8CF;
	}

	/** The text on bare brass. */
	static final int BARE_TEXT = 0x170F04;
	/** Bare brass, the average of the plate's face texture (textures/block/maker_plate.png), as the dimmed text fades towards it. */
	public static final int BRASS = 0xE1B462;
	/** How far a stale stamp's figures fade towards the plate they are on. */
	static final double DIM = 0.55;

	/** The text colour of a stale stamp's figures: faded part way into the face it is on, so it still reads, but dull. */
	public static int dimmed(int text, CasingPaint face) {
		int under = face == CasingPaint.NONE ? BRASS : face.tint();
		int out = 0;
		for (int shift = 0; shift <= 16; shift += 8) {
			int a = text >> shift & 0xFF;
			int b = under >> shift & 0xFF;
			out |= (int) Math.round(a + (b - a) * DIM) << shift;
		}
		return out;
	}
}
