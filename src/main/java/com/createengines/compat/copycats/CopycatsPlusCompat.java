package com.createengines.compat.copycats;

import org.slf4j.Logger;

import com.createengines.content.CasingPaint;
import com.mojang.logging.LogUtils;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;

/**
 * Create: Copycats+ (mod id {@value #MOD_ID}): its copycats do not extend Create's copycat classes, so a dye on one that copies
 * an Engine Casing is handled here. Optional and one way. Its types are named only in {@link CopycatsPlusBridge}, which is
 * never loaded without the mod.
 */
public final class CopycatsPlusCompat {

	public static final String MOD_ID = "copycats";

	private static final Logger LOGGER = LogUtils.getLogger();

	private static boolean broken;

	private CopycatsPlusCompat() {
	}

	public static boolean installed() {
		return !broken && ModList.get() != null && ModList.get()
			.isLoaded(MOD_ID);
	}

	/**
	 * Gives every casing that the Copycats+ copycat {@code be} copies {@code paint}. False when {@code be} is no such copycat,
	 * copies no casing, or already has that paint. With {@code apply} false nothing changes, and it only says whether it would.
	 * A failure turns this off for the session.
	 */
	public static boolean paint(BlockEntity be, CasingPaint paint, boolean apply) {
		if (!installed())
			return false;
		try {
			return CopycatsPlusBridge.paint(be, paint, apply);
		} catch (LinkageError | RuntimeException e) {
			broken = true;
			LOGGER.warn("Copycats+ did not take the paint; its copycats will not be dyeable this session", e);
			return false;
		}
	}
}
