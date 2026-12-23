package com.createengines.content;

/**
 * The cracks and knocks of a note, which do not ring its pipes: those out of open outlets and those through mufflers.
 * They still come down the same long exhaust, which takes the glassy edge off them, and more off a diesel's knock:
 * left high, it was a thin tick laid over what sounded like a petrol engine. The longer the run, the less of either is
 * left. Pure Java; the sound thread alone uses it.
 */
final class NoteRaps {

	/** How far each follows a sample: a one-pole low-pass near 2.6 kHz, and near 1.4 kHz for compression ignition. */
	private static final float SPARK_EDGE = 0.4f;
	private static final float DIESEL_EDGE = 0.24f;

	/** How loud a knock is, the firings a second at which it has faded to half, and the share of it a fast diesel keeps. */
	private static final float KNOCK_WEIGHT = 90f;
	private static final float KNOCK_FADE_AT = 28;
	private static final float KNOCK_FLOOR = 0.1f;
	/** The share of a crack or knock the longest run swallows; a run up to a middling one swallows none. */
	private static final float RUN_SWALLOWS = 0.55f;
	private static final float MIDDLING_RUN = 0.5f;

	private float knockShare = 1;
	private final GrainBus openBus = new GrainBus();
	private final GrainBus shutBus = new GrainBus();
	private float edge = SPARK_EDGE;
	private float open;
	private float shut;

	void ignition(boolean compression) {
		edge = compression ? DIESEL_EDGE : SPARK_EDGE;
	}

	/** Fades the knock as firings crowd: on each of dozens a second it is only a crackle. */
	void pace(float firingsASecond) {
		float crowd = firingsASecond / KNOCK_FADE_AT;
		knockShare = Math.max(KNOCK_FLOOR, 1 / (1 + crowd * crowd));
	}

	/** A diesel's knock, heard down a run {@code run} long, 0 (a stub) to 1. */
	void knock(float[] grain, float strength, float muffled, float run) {
		strike(grain, strength * knockShare * KNOCK_WEIGHT * left(run), muffled);
	}

	/** A firing's crack, heard down a run {@code run} long. */
	void crack(float[] grain, float gain, float muffled, float run) {
		strike(grain, gain * left(run), muffled);
	}

	/** What a run leaves of a crack or knock, 0 to 1. */
	private static float left(float run) {
		return 1 - RUN_SWALLOWS * Math.max(0, run - MIDDLING_RUN) / (1 - MIDDLING_RUN);
	}

	private void strike(float[] grain, float gain, float muffled) {
		openBus.strike(grain, gain * (1 - muffled));
		shutBus.strike(grain, gain * muffled);
	}

	/** The next sample out of the open outlets; once a sample, as {@link #shut} is. */
	float open() {
		open = Denormals.flush(open + edge * (openBus.take() - open));
		return open;
	}

	/** The next sample through the mufflers. */
	float shut() {
		shut = Denormals.flush(shut + edge * (shutBus.take() - shut));
		return shut;
	}

	boolean idle() {
		return openBus.idle() && shutBus.idle();
	}

	void clear() {
		openBus.clear();
		shutBus.clear();
		open = shut = 0;
	}
}
