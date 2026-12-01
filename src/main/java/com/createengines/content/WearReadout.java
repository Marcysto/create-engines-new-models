package com.createengines.content;

import com.createengines.engine.sim.Wear;

import net.minecraft.ChatFormatting;

/** How the wear of a part is shown, the same on every part. */
public final class WearReadout {

	/** Steps of 5 percent a part's wear is told to clients in, so a slowly wearing engine does not send a packet a second. */
	private static final int STEPS = 20;

	private WearReadout() {
	}

	/** Whether wear that went from {@code before} to {@code after} has moved far enough for clients to be told. */
	public static boolean moved(double before, double after) {
		return Math.round(before * STEPS) != Math.round(after * STEPS);
	}

	/** Grey while a repair item sets it right, gold past that, red where a part may fail. */
	public static ChatFormatting colour(double wear) {
		if (wear >= Wear.FAILURE_FROM)
			return ChatFormatting.RED;
		return wear >= Wear.REPAIRABLE ? ChatFormatting.GOLD : ChatFormatting.GRAY;
	}
}
