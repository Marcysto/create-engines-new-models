package com.createengines.content;

/**
 * The slam of a firing heard by itself (the author, 2026-12-01: more aggressive bangs, above all from a single, where each
 * firing is heard; the engines sounded bubbly). For a moment after each lit firing, what leaves the open outlets is driven
 * into a round knee, a little lower below than above, so it growls; low end is laid in beside it while firings are heard
 * one by one, and the thump under it holds its pitch instead of falling, which was heard as bubbling. The author picked
 * this by ear: a lifted band was only a change of tone, and harder drives clipped. So the drive is mild, the hit is shorter
 * as firings close up, and the whole is trimmed to stay under the note's soft clip. It fades out as firings run together,
 * so a dense engine is as it was. A muffler takes it away. Pure Java; the sound thread alone uses it.
 */
final class NoteSlam {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	/** Firings a second up to which an engine has the whole slam, and from which it has none. */
	static final float WHOLE_TO = 14;
	static final float GONE_FROM = 48;
	/** Firings a second up to which each has its added low end and held thump in full, and from which they make a tone. */
	private static final float APART_TO = 12;
	static final float TONE_AT = 40;
	/** The longest the hit takes to fall to about a third, in seconds, and the share of a firing gap it may take. */
	private static final float LONGEST = 0.055f;
	private static final float OF_THE_GAP = 0.25f;
	/** It opens over about a fifth of a thousandth of a second, so nothing clicks. */
	private static final float RISE = amount(900);
	/** How much harder the hit is driven, and the firings a second at which that has halved. */
	private static final float DRIVE = 0.7f;
	private static final float DRIVE_HALVED_AT = 20;
	/** Where the knee bends above, and the share of that below. */
	private static final float KNEE = 1.7f;
	private static final float BELOW = 0.75f;
	/** Under the first, the low end is eased where firings make a tone; under the second is what is laid in where not. */
	private static final float EASED_AMOUNT = amount(160);
	private static final float WEIGHT_AMOUNT = amount(150);
	private static final float EASED = 0.6f;
	/** How much low end is laid in, the share of the driven hit drawn in to make room for it, and of the whole trimmed. */
	private static final float WEIGHT = 0.7f;
	private static final float ROOM = 0.3f;
	private static final float TRIM = 0.35f;
	/** The share of the thump a whole slam takes out where firings make a tone. */
	static final float THUMP_LOST = 0.4f;
	/** The share of the sounds between firings taken out where firings are heard one by one. */
	private static final float HUSHED = 0.1f;

	private float share;
	private float apart;
	private float fall;
	private float drive;
	private float struck;
	private float envelope;
	private float low;
	private float deeper;
	private float deepest;

	NoteSlam() {
		pace(0);
	}

	private static float amount(float hz) {
		return (float) (1 - Math.exp(-2 * Math.PI * hz / RATE));
	}

	/** 1 up to {@code from} firings a second, 0 from {@code to}, and an even curve between. */
	private static float fading(float from, float to, float at) {
		float x = Math.clamp((to - at) / (to - from), 0f, 1f);
		return x * x * (3 - 2 * x);
	}

	/** Takes up how often the firings come. */
	void pace(float firingsASecond) {
		share = fading(WHOLE_TO, GONE_FROM, firingsASecond);
		apart = fading(APART_TO, TONE_AT, firingsASecond);
		fall = (float) Math.exp(-1 / (Math.min(LONGEST, OF_THE_GAP / Math.max(1, firingsASecond)) * RATE));
		drive = DRIVE / (1 + firingsASecond / DRIVE_HALVED_AT);
	}

	/** A lit firing of this strength, about 1 for a whole one. */
	void strike(float strength) {
		struck = Math.max(struck, Math.min(1f, strength) * share);
	}

	/** What is left of the thump under a firing, 0 to 1, with {@code open} of it (0 to 1) leaving unmuffled. */
	float thump(float open) {
		return 1 - THUMP_LOST * share * open * (1 - apart);
	}

	/** How far the thump holds one pitch instead of falling, 0 to 1, likewise. */
	float held(float open) {
		return apart * open;
	}

	/** What is left of the sounds between firings ({@link NoteBed}), 0 to 1, likewise: under a trimmed bang they stood out. */
	float between(float open) {
		return 1 - HUSHED * apart * open;
	}

	/**
	 * One sample of what leaves the open outlets, ready for the soft clip: as it was where there is no slam.
	 *
	 * @param open how much of the firing leaves unmuffled, 0 to 1
	 */
	float next(float in, float open) {
		low = Denormals.flush(low + EASED_AMOUNT * (in - low));
		deeper = Denormals.flush(deeper + WEIGHT_AMOUNT * (in - deeper));
		deepest = Denormals.flush(deepest + WEIGHT_AMOUNT * (deeper - deepest));
		struck = Denormals.flush(struck * fall);
		envelope = Denormals.flush(envelope + RISE * (struck - envelope));
		float amount = envelope * open;
		if (amount == 0)
			return in;
		float driven = (in - EASED * amount * (1 - apart) * low) * (1 + drive * amount);
		float knee = driven > 0 ? KNEE : BELOW * KNEE;
		float mix = (float) Math.sqrt(amount);
		float hit = in + mix * (knee * NoteMath.tanh(driven / knee) - in);
		float room = mix * apart;
		return (hit * (1 - ROOM * room) + WEIGHT * room * deepest) * (1 - TRIM * mix);
	}

	void clear() {
		struck = envelope = low = deeper = deepest = 0;
	}
}
