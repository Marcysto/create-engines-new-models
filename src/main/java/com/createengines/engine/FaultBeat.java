package com.createengines.engine;

/**
 * One place in an engine's 720 degree cycle where a worn or broken part is heard, packed in an int to be synced with the
 * summary (see {@link EngineSound#faults}) and played by the engine's note. Pure Java.
 */
public final class FaultBeat {

	/** What is heard there. The order is synced: add at the end only. */
	public enum Kind {
		/** A cylinder knocking: a high ping on some of its firings. */
		KNOCK,
		/** A worn rod: a dull knock each time the crank turns it over the top. */
		ROD,
		/** A blown head gasket: a chuff where the cylinder would have fired. */
		GASKET
	}

	/** The strongest level. */
	public static final int LOUDEST = 10;
	private static final Kind[] KINDS = Kind.values();

	private FaultBeat() {
	}

	/**
	 * @param angle where in the cycle, degrees, wrapped into 0 to 720
	 * @param level how strong, 0 to {@link #LOUDEST}: for a knock the chance in tenths that a firing pings, for a rod how
	 *              worn it is
	 */
	public static int pack(double angle, Kind kind, int level) {
		int tenths = Double.isFinite(angle) ? Math.floorMod((int) Math.round(angle * 10), 7200) : 0;
		return tenths << 6 | kind.ordinal() << 4 | Math.max(0, Math.min(LOUDEST, level));
	}

	/** Degrees, 0 to 720; whatever int was synced, in range. */
	public static float angle(int beat) {
		return Math.floorMod(beat >>> 6, 7200) / 10f;
	}

	/** The kind, or null for one this version does not know. */
	public static Kind kind(int beat) {
		int ordinal = beat >>> 4 & 3;
		return ordinal < KINDS.length ? KINDS[ordinal] : null;
	}

	/** 0 to 1. */
	public static float level(int beat) {
		return Math.min(LOUDEST, beat & 15) / (float) LOUDEST;
	}
}
