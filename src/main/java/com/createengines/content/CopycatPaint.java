package com.createengines.content;

import com.createengines.compat.copycats.CopycatsPlusCompat;
import com.simibubi.create.content.decoration.copycat.CopycatBlock;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Dyeing an Engine Casing that a Create copycat (or a Create: Copycats+ one, see {@link CopycatsPlusCompat}) is copying: the copycat keeps the casing as its material, so a dye (or a
 * bucket of water) used on the copycat changes the {@link EngineCasingBlock#PAINT} of that material, and the copy is tinted
 * exactly as the casing itself would be. A dye is kept, as it is on the casing.
 */
public final class CopycatPaint {

	private CopycatPaint() {
	}

	/** Lets a dye or water bucket reach a copycat that copies a casing, before the copycat tries to take it as a material. */
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		Level level = event.getLevel();
		if (event.getEntity().isShiftKeyDown() || !apply(event.getItemStack(), level, event.getPos()))
			return;
		event.setCanceled(true);
		event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
	}

	/**
	 * Paints the casing a copycat at {@code pos} is copying, with a dye or a bucket of water. False (and nothing changes) for
	 * anything else: another item, a block that is no copycat, a material with no paint, or paint already on. On the client
	 * it only says whether the server will paint it.
	 */
	public static boolean apply(ItemStack stack, Level level, BlockPos pos) {
		CasingPaint paint;
		if (stack.getItem() instanceof DyeItem dye)
			paint = CasingPaint.of(dye.getDyeColor());
		else if (stack.is(Items.WATER_BUCKET))
			paint = CasingPaint.NONE;
		else
			return false;
		BlockEntity be = level.getBlockEntity(pos);
		boolean changed;
		if (level.getBlockState(pos).getBlock() instanceof CopycatBlock && be instanceof CopycatBlockEntity copycat)
			changed = paintCreate(copycat, paint, !level.isClientSide);
		else
			changed = be != null && CopycatsPlusCompat.paint(be, paint, !level.isClientSide);
		if (!changed)
			return false;
		if (!level.isClientSide)
			level.playSound(null, pos, paint == CasingPaint.NONE ? SoundEvents.BUCKET_EMPTY : SoundEvents.DYE_USE,
				SoundSource.BLOCKS, 1, 1);
		return true;
	}

	private static boolean paintCreate(CopycatBlockEntity copycat, CasingPaint paint, boolean apply) {
		BlockState material = copycat.getMaterial();
		if (!material.hasProperty(EngineCasingBlock.PAINT) || material.getValue(EngineCasingBlock.PAINT) == paint)
			return false;
		if (apply)
			copycat.setMaterial(material.setValue(EngineCasingBlock.PAINT, paint));
		return true;
	}
}
