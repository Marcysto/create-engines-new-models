package com.createengines.compat.pym;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.EngineNoteSound;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;

/** No Pym build for 1.20.1 is known: the plain note and room voice are used, as in a game without it. */
public final class PymCompat {

	public static final String MOD_ID = "pym";

	private PymCompat() {
	}

	public static boolean installed() {
		return false;
	}

	public static @Nullable EngineNoteSound unscaledNote(CrankshaftBlockEntity crank) {
		return null;
	}

	public static EngineNoteSound.@Nullable Room unscaledRoom() {
		return null;
	}
}
