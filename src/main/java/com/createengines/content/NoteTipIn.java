package com.createengines.content;

/**
 * The bark of an engine whose throttle is stabbed. A real engine does not only get steadily louder with the pedal: the
 * moment the throttle plate opens the intake gulps and the exhaust snaps, a few tenths of a second of extra edge before
 * the revs catch up. This watches how fast the load is rising and turns the note up a little, then lets go. A load that
 * falls or holds does nothing. Pure Java; the sound thread alone uses it, a sample at a time.
 */
final class NoteTipIn {

	/** A load rising this many times its whole range a second is a full stab. */
	static final float FULL_STAB = 6f;
	/** The most the level is turned up, as a multiple, and the ceiling of the whole level after it. */
	static final float MOST = 0.3f;
	static final float CEILING = 1.12f;
	/** How long the bark takes to die away to a third, in seconds. */
	private static final float RELEASE = 0.3f;
	private static final float LET_GO = (float) Math.exp(-1.0 / (RELEASE * EngineNoteSynth.SAMPLE_RATE));

	private float last = Float.NaN;
	private float bark;

	/** Takes up the load of this sample and gives what the level is multiplied by now, 1 or more, up to {@link #CEILING}. */
	float next(float load, float level) {
		float rise = Float.isNaN(last) ? 0 : (load - last) * EngineNoteSynth.SAMPLE_RATE;
		last = load;
		float stab = Math.max(0f, Math.min(1f, rise / FULL_STAB));
		bark = Math.max(bark * LET_GO, stab);
		float turned = level * (1 + MOST * bark);
		return Math.min(turned, Math.max(level, CEILING));
	}

	/** How strong the bark is now, 0 to 1. */
	float bark() {
		return bark;
	}

	void clear() {
		last = Float.NaN;
		bark = 0;
	}
}
