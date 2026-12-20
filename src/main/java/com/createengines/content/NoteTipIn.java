package com.createengines.content;

/**
 * The bark of an engine whose throttle is stabbed. A real engine does not only get steadily louder with the pedal: the
 * moment the throttle plate opens the intake gulps and the exhaust snaps, a few tenths of a second of extra edge before
 * the revs catch up. This watches how fast the load is rising and turns the note up, then lets go. A load that
 * falls or holds does not bark. A snapped-shut throttle does the opposite for a moment: the intake chokes and the note
 * dips below where it settles, then recovers. Pure Java; the sound thread alone uses it, a sample at a time.
 */
final class NoteTipIn {

	/** A load rising this many times its whole range a second is a full stab. */
	static final float FULL_STAB = 6f;
	/** The most the level is turned up, as a multiple, and the ceiling of the whole level after it. */
	static final float MOST = 0.45f;
	static final float CEILING = 1.18f;
	/** A load falling this many times its whole range a second is a full lift-off. */
	static final float FULL_LIFT = 4f;
	/** The most the level is turned down by a lift-off, as a share of it, and how long the dip takes to die away to a third. */
	static final float DIP = 0.28f;
	private static final float DIP_RELEASE = 0.3f;
	private static final float DIP_LET_GO = (float) Math.exp(-1.0 / (DIP_RELEASE * EngineNoteSynth.SAMPLE_RATE));
	/** How long the bark takes to die away to a third, in seconds. */
	private static final float RELEASE = 0.45f;
	private static final float LET_GO = (float) Math.exp(-1.0 / (RELEASE * EngineNoteSynth.SAMPLE_RATE));

	private float last = Float.NaN;
	private float bark;
	private float dip;

	/** Takes up the load of this sample and gives what the level is multiplied by now, 1 or more, up to {@link #CEILING}. */
	float next(float load, float level) {
		float rise = Float.isNaN(last) ? 0 : (load - last) * EngineNoteSynth.SAMPLE_RATE;
		last = load;
		float stab = Math.max(0f, Math.min(1f, rise / FULL_STAB));
		bark = Math.max(bark * LET_GO, stab);
		float lift = Math.max(0f, Math.min(1f, -rise / FULL_LIFT));
		dip = Math.max(dip * DIP_LET_GO, lift);
		float turned = level * (1 + MOST * bark) * (1 - DIP * dip);
		return Math.min(turned, Math.max(level, CEILING));
	}

	/** How strong the bark is now, 0 to 1. */
	float bark() {
		return bark;
	}

	/** How deep the lift-off dip is now, 0 to 1. */
	float dip() {
		return dip;
	}

	void clear() {
		last = Float.NaN;
		bark = 0;
		dip = 0;
	}
}
