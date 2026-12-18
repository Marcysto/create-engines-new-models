package com.createengines.compat.pym;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.createengines.content.EngineNoteSound;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.mojang.logging.LogUtils;

import net.neoforged.fml.ModList;

/**
 * Pym (mod id {@value #MOD_ID}), the scaling library under Create: Pocket Sized. It plays a sound that comes from a scaled
 * structure, or that a scaled player hears, higher or lower, and then time-stretches the stream so it keeps its length. For a
 * recording that is right. The engine note is a live synth, whose pitch already follows the engine, and the stretch makes it
 * about an eighth of a second late on top of the seventh of a second the note is already made ahead for (see
 * {@link EngineNoteSound}): measured on Pym 0.8.5's own stretcher, 93 to 163 ms of read-ahead at any factor but 1, none at 1.
 * <p>
 * Pym leaves a sound alone that says it has no scale, so the note and the shared room voice do. Optional and one way: Pym's
 * type is named only in {@link PymBridge}, which is never loaded without the mod, and a failure turns this off for the session.
 */
public final class PymCompat {

	public static final String MOD_ID = "pym";

	private static final Logger LOGGER = LogUtils.getLogger();

	private static boolean broken;

	private PymCompat() {
	}

	public static boolean installed() {
		return !broken && ModList.get() != null && ModList.get()
			.isLoaded(MOD_ID);
	}

	/** An engine's note that Pym does not stretch, or null when Pym is not there: the caller makes the plain one. */
	public static @Nullable EngineNoteSound unscaledNote(CrankshaftBlockEntity crank) {
		if (!installed())
			return null;
		try {
			return PymBridge.note(crank);
		} catch (LinkageError | RuntimeException e) {
			turnOff(e);
			return null;
		}
	}

	/** The shared room voice that Pym does not stretch, or null when Pym is not there. */
	public static EngineNoteSound.@Nullable Room unscaledRoom() {
		if (!installed())
			return null;
		try {
			return PymBridge.room();
		} catch (LinkageError | RuntimeException e) {
			turnOff(e);
			return null;
		}
	}

	private static void turnOff(Throwable e) {
		broken = true;
		LOGGER.warn("Pym's sound interface did not answer; engine notes may be time-stretched by Pym this session", e);
	}
}
