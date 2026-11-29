package com.createengines.content;

/**
 * The Doppler shift of one sound: higher while its source and the listener close on each other, lower while they part, as
 * an Aeronautics craft does flying past, or a player with an elytra past an engine that stands still. Worked out from how
 * fast the distance between the two changes, read once a tick, so two things moving together (a player standing on the
 * craft whose engine it is) hear no shift at all, and nothing needs either one's velocity.
 * <p>
 * The pitch is what the sound engine plays the voice at. A streamed note also needs {@link #lag()}: played faster, its
 * firings are heard sooner than the engine fires them, and the note's cycle is aimed that much earlier so it does not pull
 * the firings back to the engine's own rate (see {@link EngineNoteSynth#setDoppler}). The lag is the change in how long the
 * sound takes to arrive, and leaks back to none once the two stop closing or parting, so an engine standing still is heard
 * in time with its flames as before. Client sound only; pure Java so it can be tested.
 */
final class NoteDoppler {

	/** Blocks a second: a block is a metre, and sound goes about 343 metres a second in air. */
	static final double SPEED_OF_SOUND = 343;
	/** The most the pitch moves either way. */
	static final float MOST = 0.2f;
	/** Closing speeds below this, in blocks a second, are left alone: a walk is inaudible, and a jittery position is not motion. */
	static final double DEAD_ZONE = 3;
	/** Blocks in one tick past which the distance jumped (a teleport, a structure moved a chunk) instead of moving. */
	static final double JUMP = 8;
	/** Share of the way the closing speed moves to each tick's reading, so one late or early reading barely shows. */
	static final double FOLLOW = 0.25;
	/** The most the pitch may move in one tick. */
	static final float STEP = 0.03f;
	/** The lag leaks back to none over about this many ticks. */
	static final double SETTLE_TICKS = 60;
	/** The lag never goes past this, in seconds either way. */
	static final double MOST_LAG = 0.3;

	private double lastDistance = Double.NaN;
	/** How fast the two are parting, in blocks a second; negative while they close. */
	private double parting;
	private float pitch = 1;
	private double lag;

	/**
	 * Takes this tick's distance between the source and the listener, in blocks, and gives the pitch to play at. A distance
	 * that is not finite (no listener) is no reading: the shift eases back to none.
	 */
	float step(double distance) {
		double reading = 0;
		if (Double.isFinite(distance)) {
			if (!Double.isNaN(lastDistance)) {
				double moved = distance - lastDistance;
				reading = Math.abs(moved) > JUMP ? 0 : moved * 20;
			}
			lastDistance = distance;
		} else
			lastDistance = Double.NaN;
		parting += (reading - parting) * FOLLOW;
		float wanted = shift(parting);
		pitch += Math.clamp(wanted - pitch, -STEP, STEP);
		// Heard faster, the sound arrives sooner: the lag falls by the pitch's excess over one, and leaks back to none
		lag = Math.clamp((lag + (1 - pitch) / 20.0) * (1 - 1 / SETTLE_TICKS), -MOST_LAG, MOST_LAG);
		return pitch;
	}

	/** The pitch the voice plays at now; 1 is unshifted. */
	float pitch() {
		return pitch;
	}

	/** Seconds the sound now heard is behind (positive) or ahead of (negative) when it would be heard with nothing moving. */
	double lag() {
		return lag;
	}

	/**
	 * The shift for a source and listener parting at {@code partingSpeed} blocks a second (negative while closing): exactly
	 * 1 inside the dead zone, otherwise the speed of sound over itself plus what is left of the speed, within {@link #MOST}.
	 */
	static float shift(double partingSpeed) {
		if (!Double.isFinite(partingSpeed))
			return 1;
		double beyond = Math.max(0, Math.abs(partingSpeed) - DEAD_ZONE);
		if (beyond == 0)
			return 1;
		double speed = Math.min(beyond, SPEED_OF_SOUND / 2) * Math.signum(partingSpeed);
		double shifted = SPEED_OF_SOUND / (SPEED_OF_SOUND + speed);
		return (float) Math.clamp(shifted, 1 - MOST, 1 + MOST);
	}
}
