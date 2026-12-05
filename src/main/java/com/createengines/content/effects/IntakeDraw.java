package com.createengines.content.effects;

/**
 * How air is drawn into an intake mouth, as numbers. The mouth is a sink: air comes at it from all round the front, and
 * since the same air passes through every half-sphere about it, its speed grows as the square of how near it is. So it
 * hardly moves a block out and rushes in over the last hand's width. The volume drawn is what the cylinders swallow,
 * cooler and denser than what they blow out, so the air at the mouth is a good deal slower than the exhaust out of the
 * pipe. Pure arithmetic so it can be tested; particles only, nothing here is read by the simulation.
 */
public final class IntakeDraw {

	/** Radius, in blocks, of the mouth the air goes into. */
	public static final float MOUTH = 0.2f;
	/** Speed at the mouth as a share of the speed the same engine's exhaust leaves its pipe at. */
	public static final float SHARE_OF_EXHAUST = 0.4f;
	/** Fewest and most ticks a wisp of air takes to be drawn in, so a very slow engine's air does not hang about forever. */
	public static final int QUICKEST = 5;
	public static final int SLOWEST = 30;

	private IntakeDraw() {
	}

	/** Speed of the air at the mouth, blocks a tick, for an engine at {@code rev} (0 to 1) working {@code work} (0 to 1). */
	public static float mouthSpeed(float rev, float work) {
		return SHARE_OF_EXHAUST * ExhaustJet.exitSpeed(rev, work);
	}

	/**
	 * Ticks air {@code from} blocks out takes to reach the mouth when it goes in at {@code mouthSpeed}. For a sink the cube
	 * of the distance shrinks evenly with time, so this is that cube over three times the flow through the mouth.
	 */
	public static int ticksToMouth(float from, float mouthSpeed) {
		if (!(mouthSpeed > 0) || !(from > MOUTH))
			return QUICKEST;
		double ticks = Math.pow(from, 3) / (3 * mouthSpeed * MOUTH * MOUTH);
		return (int) Math.max(QUICKEST, Math.min(SLOWEST, Math.round(ticks)));
	}

	/**
	 * How far from the mouth air drawn in over {@code ticks} ticks is after {@code age} of them, as a share of where it
	 * started: 1 at the start, 0 at the mouth.
	 */
	public static float left(float age, int ticks) {
		if (ticks <= 0 || age >= ticks)
			return 0;
		return (float) Math.cbrt(1 - Math.max(0, age) / ticks);
	}
}
