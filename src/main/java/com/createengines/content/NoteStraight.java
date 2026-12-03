package com.createengines.content;

/**
 * The bark of an exhaust with nothing to hold it back (the author, 2026-12-01: unmuffled, and straight pipes above all,
 * louder and more aggressive). What leaves the open outlets has its upper end lifted, for rasp, and is driven a little
 * harder into the note's soft clip, which makes it louder and harder-edged without ever passing full scale. Most of it is
 * the rasp: driven much further, a dense engine broke into distortion and a muffled single was lost beside an open one.
 * An open pipe has all of it and a bare opening most; a muffler takes it away. A dense engine has less. Pure Java; the
 * sound thread alone uses it.
 */
final class NoteStraight {

	/** How much of the bark a bare opening has, and from what run length a pipe has all of it (about three blocks). */
	static final float STUB = 0.65f;
	static final float PIPE_FROM = 0.4f;
	/** Decibels more the open exhaust is driven, at full bark: an engine that is not dense, and one fully dense. */
	private static final float DRIVE = 1;
	private static final float DENSE_DRIVE = 0;
	/** How much more of what is above {@link #RASP_HZ} goes in, likewise. */
	private static final float RASP = 1.5f;
	private static final float DENSE_RASP = 0.25f;
	private static final float RASP_HZ = 2200;
	private static final float RASP_AMOUNT =
		(float) (1 - Math.exp(-2 * Math.PI * RASP_HZ / EngineNoteSynth.SAMPLE_RATE));

	/** The share of the way each slow step moves to a changed bark: about a fourteenth of a second in all. */
	private static final float GLIDE =
		(float) (EngineNoteSynth.SLOW_EVERY / (0.073 * EngineNoteSynth.SAMPLE_RATE));

	/** The bark now, or less than none before the first is taken up, which is taken up at once. */
	private float share = -1;
	private float drive = 1;
	private float rasp;
	private float low;

	/**
	 * How much bark the open part of a note has, 0 to 1: each outlet's, weighted by how much of its gas gets out unmuffled.
	 *
	 * @param muffled for each outlet, how muffled it is as built, 0 to 1: not where the note has glided to, so a muffled
	 *                engine never has any
	 */
	static float bark(float[] muffled, int outlets, EngineNoteSynth.Voice voice) {
		float open = 0;
		float barked = 0;
		for (int o = 0; o < outlets; o++) {
			float clear = 1 - muffled[o];
			float piped = STUB + (1 - STUB) * Math.min(1f, voice.pipe(o) / PIPE_FROM);
			open += clear;
			barked += clear * clear * piped;
		}
		return open > 0.001f ? barked / open : 0;
	}

	/** Takes up the present bark and how dense the engine is, each 0 to 1. */
	void follow(float bark, float dense) {
		share = share < 0 ? bark : share + (bark - share) * GLIDE;
		float decibels = share * (DRIVE + (DENSE_DRIVE - DRIVE) * dense);
		drive = decibels > 0 ? (float) Math.pow(10, decibels / 20) : 1;
		rasp = share * (RASP + (DENSE_RASP - RASP) * dense);
	}

	/** The open exhaust's sample, ready for the soft clip: as it was where there is no bark. */
	float next(float open) {
		low = Denormals.flush(low + RASP_AMOUNT * (open - low));
		return (open + rasp * (open - low)) * drive;
	}

	void clear() {
		low = 0;
		share = -1;
		drive = 1;
		rasp = 0;
	}
}
