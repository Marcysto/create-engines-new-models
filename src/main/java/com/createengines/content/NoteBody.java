package com.createengines.content;

/**
 * The exhaust system after the pipes: two resonances set by the build, moved only as the whole voice moves with the
 * revs ({@link NoteRev}), which is what gives an engine a voice of its own to be told by ({@link NoteTimbre}). Each stream through it (the open outlets,
 * the muffled ones) has state of its own. Pure Java; the sound thread alone uses it.
 */
final class NoteBody {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;
	/** How narrow each resonance is. */
	private static final double LOW_Q = 1.8;
	private static final double HIGH_Q = 2.2;
	private static final float HIGHEST_HZ = 5000;
	private static final float LOWEST_HZ = 40;

	/** One resonance: a band-pass that passes its own frequency at 1. */
	private static final class Band {
		private float in;
		private float feedbackOne;
		private float feedbackTwo;
		private float inputOne;
		private float inputTwo;
		private float outOne;
		private float outTwo;

		void tune(float hz, double q) {
			double turn = 2 * Math.PI * Math.clamp(hz, LOWEST_HZ, HIGHEST_HZ) / RATE;
			double width = Math.sin(turn) / (2 * q);
			double whole = 1 + width;
			in = (float) (width / whole);
			feedbackOne = (float) (-2 * Math.cos(turn) / whole);
			feedbackTwo = (float) ((1 - width) / whole);
		}

		float next(float sample) {
			float out = Denormals.flush(in * (sample - inputTwo) - feedbackOne * outOne - feedbackTwo * outTwo);
			inputTwo = inputOne;
			inputOne = sample;
			outTwo = outOne;
			outOne = out;
			return out;
		}

		void clear() {
			inputOne = inputTwo = outOne = outTwo = 0;
		}
	}

	private final Band low = new Band();
	private final Band high = new Band();
	/** Where what {@link NoteTimbre#thin} takes off lies under. */
	private static final float DEEP = (float) (1 - Math.exp(-2 * Math.PI * 170 / RATE));
	private float deep;
	private NoteTimbre tuned;
	private float bend = 1;

	/** Moves both resonances to {@code times} their notes ({@link NoteRev}). */
	void bend(float times) {
		if (times != bend) {
			bend = times;
			tuned = null;
		}
	}

	/** How much of the resonances a fully dense engine loses, and of their sharpness, and what is heard dry gains. */
	private static final float FLATTENED = 0.65f;
	private static final float WIDENED = 0.55f;
	private static final float DRIER = 0.8f;
	/** The flattening moves in steps, so the resonances are retuned only now and then. */
	private static final float STEPS = 16;
	private float flat;

	/** Flattens both resonances for a dense engine, 0 (as built) to 1: one narrow peak picking out one harmonic whistles. */
	void flatten(float share) {
		float stepped = Math.round(share * STEPS) / STEPS;
		if (stepped != flat) {
			flat = stepped;
			tuned = null;
		}
	}

	/** What has gone in, as heard through this engine's exhaust system. */
	float next(float sample, NoteTimbre timbre) {
		if (timbre != tuned) {
			tuned = timbre;
			low.tune(timbre.lowHz() * bend, LOW_Q * (1 - WIDENED * flat));
			high.tune(timbre.highHz() * bend, HIGH_Q * (1 - WIDENED * flat));
		}
		// Each is multiplied on its own, in this order, so an engine that is not dense sounds to the bit as it did
		float rung = 1 - FLATTENED * flat;
		float whole = (sample * timbre.dry() * (1 + DRIER * flat) + low.next(sample) * timbre.lowGain() * rung
			+ high.next(sample) * timbre.highGain() * rung) * timbre.level();
		deep = Denormals.flush(deep + DEEP * (whole - deep));
		return whole - timbre.thin() * deep;
	}

	void clear() {
		low.clear();
		high.clear();
		deep = 0;
	}
}
