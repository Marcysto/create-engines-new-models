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
 * The enamel on a Maker's Plate: a dye colours its face, or its rim when the player sneaks or clicks the rim or edge itself; water washes both back to bare
 * brass; a glow ink sac makes the text glow and an ink sac puts it out. The same rules as {@link CasingPaint}: a dye or a sac
 * is used up outside creative, water is kept, and something already on passes. Only looks: nothing about the engine changes.
 */
public final class PlateFinish {

	private PlateFinish() {}

	/** What an item does to the plate, or passes if it is not one of the finishing items or would change nothing. */
	public static ItemInteractionResult apply(ItemStack stack, MakerPlateBlockEntity plate, Level level, BlockPos pos, Player player) {
		return apply(stack, plate, level, pos, player, false);
	}

	/** As above, where a dye goes on the rim if the player sneaks or aimed at the rim ({@code onRim}). */
	public static ItemInteractionResult apply(ItemStack stack, MakerPlateBlockEntity plate, Level level, BlockPos pos, Player player,
											  boolean onRim) {
		CasingPaint face = plate.facePaint();
		CasingPaint rim = plate.rimPaint();
		boolean glow = plate.glows();
		SoundEvent sound;
		boolean usedUp;
		if (stack.getItem() instanceof DyeItem dye) {
			CasingPaint paint = CasingPaint.of(dye.getDyeColor());
			if (player.isShiftKeyDown() || onRim)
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
	 * Whether a click landed on the rim, the bolts or the plate's edge rather than on its flat face: the face is 1.2 pixels
	 * above the back of the block and the rim stands a little proud of it.
	 */
	public static boolean onRim(net.minecraft.world.phys.BlockHitResult hit, BlockPos pos, net.minecraft.core.Direction facing) {
		if (hit.getDirection() != facing)
			return true;
		net.minecraft.world.phys.Vec3 at = hit.getLocation()
			.subtract(pos.getX(), pos.getY(), pos.getZ());
		double along = facing.getAxis()
			.choose(at.x, at.y, at.z);
		double depth = facing.getAxisDirection() == net.minecraft.core.Direction.AxisDirection.POSITIVE ? along : 1 - along;
		return depth * 16 > com.createengines.engine.blueprint.PlateOutline.PLATE_TOP + 0.1;
	}

	/** How much of the dye the pale enamel tile lets through (the average of textures/block/maker_plate_enamel.png). */
	static final double ENAMEL_LEVEL = 0.89;
	/** The rim is a little darker than the face, so the edge of the plate reads against it. */
	static final double RIM_SHADE = 0.8;
	static final int DARK_TEXT = 0x0C0804, PALE_TEXT = 0xFFF8E8;

	/** The rim's colour for a dye: the dye a little darker. */
	public static int rimShade(int tint) {
		int out = 0;
		for (int shift = 0; shift <= 16; shift += 8)
			out |= (int) Math.round((tint >> shift & 0xFF) * RIM_SHADE) << shift;
		return out;
	}

	/** The WCAG relative luminance of an RGB colour, 0 (black) to 1 (white). */
	static double luminance(int rgb) {
		double sum = 0;
		double[] weight = { 0.0722, 0.7152, 0.2126 };
		for (int i = 0; i < 3; i++) {
			double c = (rgb >> 8 * i & 0xFF) / 255.0;
			sum += weight[i] * (c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4));
		}
		return sum;
	}

	/** The contrast ratio of two colours, 1 to 21. */
	public static double contrast(int a, int b) {
		double la = luminance(a), lb = luminance(b);
		return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
	}

	/** The colour the dye shows as once the enamel tile has tinted it. */
	public static int shown(int tint) {
		int out = 0;
		for (int shift = 0; shift <= 16; shift += 8)
			out |= (int) Math.round((tint >> shift & 0xFF) * ENAMEL_LEVEL) << shift;
		return out;
	}

	/**
	 * The colour the text is stamped in: near-black brown on bare brass, which is pale brushed brass so the two stand well
	 * apart, and on paint whichever of dark or pale has the higher contrast against the enamel as it is drawn.
	 */
	public static int textColour(CasingPaint face) {
		if (face == CasingPaint.NONE)
			return BARE_TEXT;
		int under = shown(face.tint());
		return contrast(DARK_TEXT, under) >= contrast(PALE_TEXT, under) ? DARK_TEXT : PALE_TEXT;
	}

	/** The text on bare brass. */
	static final int BARE_TEXT = 0x170F04;
	/** Bare brass, the average of the plate's face texture (textures/block/maker_plate.png), as the dimmed text fades towards it. */
	public static final int BRASS = 0xE1B462;
	/** How far a stale stamp's figures fade towards the plate they are on. */
	static final double DIM = 0.55;

	/** The text colour of a stale stamp's figures: faded part way into the face it is on, so it still reads, but dull. */
	public static int dimmed(int text, CasingPaint face) {
		int under = face == CasingPaint.NONE ? BRASS : shown(face.tint());
		int out = 0;
		for (int shift = 0; shift <= 16; shift += 8) {
			int a = text >> shift & 0xFF;
			int b = under >> shift & 0xFF;
			out |= (int) Math.round(a + (b - a) * DIM) << shift;
		}
		return out;
	}
}
