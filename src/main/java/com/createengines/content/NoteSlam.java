package com.createengines.content;

/**
 * The slam of a firing heard by itself (the author, 2026-12-01: more aggressive bangs, above all from a single, where each
 * firing is heard; the engines sounded bubbly). Nearly all of a slow engine's firing lay under 200 Hz, a soft boom with a
 * falling thump in it. For a moment after each lit firing, what leaves the open outlets has its low middle, where a bang
 * barks, lifted hard while the end under it is held about where it was and the top is trimmed, so the whole fits under the
 * note's soft clip, and half of the thump is taken out from under it. Only the low middle is lifted: lifting higher drove every crack into the clip, so
 * that a sharper engine cracked no harder than a dull one. It fades out as firings crowd and is gone before they run
 * together, so a fast or many-cylindered engine is as it was. A muffler takes it away. Pure Java; the sound thread alone
 * uses it.
 */
final class NoteSlam {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	/** Firings a second up to which an engine has the whole slam, and from which it has none. */
	static final float WHOLE_TO = 5;
	static final float GONE_FROM = 10;
	/** The band that is lifted: above the first, which is cut back, and under the second. */
	private static final float LOW_AMOUNT = amount(180);
	private static final float TOP_AMOUNT = amount(450);
	/** Seconds in which the slam falls to about a third. */
	private static final float FALL = (float) Math.exp(-1 / (0.032 * RATE));
	/** It opens over about a third of a thousandth of a second, so nothing clicks. */
	private static final float RISE = (float) (1 - Math.exp(-1 / (0.0003 * RATE)));
	/** At the most: how many times over the band is added again, and the shares cut of what is under it and of the whole. */
	private static final float LIFT = 6;
	private static final float CUT = 0.8f;
	private static final float TRIM = 0.5f;
	/** The share of the thump a whole slam takes out. */
	static final float THUMP_LOST = 0.5f;

	private float share;
	private float struck;
	private float envelope;
	private float low;
	private float band;

	private static float amount(float hz) {
		return (float) (1 - Math.exp(-2 * Math.PI * hz / RATE));
	}

	/** Takes up how often the firings come. */
	void pace(float firingsASecond) {
		float apart = Math.clamp((GONE_FROM - firingsASecond) / (GONE_FROM - WHOLE_TO), 0f, 1f);
		share = apart * apart * (3 - 2 * apart);
	}

	/** A lit firing of this strength, about 1 for a whole one. */
	void strike(float strength) {
		struck = Math.max(struck, Math.min(1f, strength) * share);
	}

	/** What is left of the thump under a firing, 0 to 1, with {@code open} of it (0 to 1) leaving unmuffled. */
	float thump(float open) {
		return 1 - THUMP_LOST * share * open;
	}

	/**
	 * One sample of what leaves the open outlets, ready for the soft clip: as it was where there is no slam.
	 *
	 * @param open how much of the firing leaves unmuffled, 0 to 1
	 */
	float next(float in, float open) {
		low = Denormals.flush(low + LOW_AMOUNT * (in - low));
		band = Denormals.flush(band + TOP_AMOUNT * (in - low - band));
		struck = Denormals.flush(struck * FALL);
		envelope = Denormals.flush(envelope + RISE * (struck - envelope));
		float amount = envelope * open;
		if (amount == 0)
			return in;
		return (in + amount * (LIFT * band - CUT * low)) * (1 - TRIM * amount);
	}

	void clear() {
		struck = envelope = low = band = 0;
	}
}
