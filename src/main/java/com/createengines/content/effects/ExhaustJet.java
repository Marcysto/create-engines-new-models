package com.createengines.content.effects;

/**
 * How fast exhaust leaves a pipe and how quickly the air outside stops it, as numbers. A blocks-a-tick speed is twenty
 * metres a second, so the figures are a real engine's, eased down so the puffs read on screen: about 3 m/s out of the pipe at idle, 15 m/s flat out. Gas that
 * fast does not go far. Within a few pipe widths it has mixed with the still air around it and lost its speed, and a
 * single puff loses it much sooner than a steady jet: the speed of a lone puff falls as the cube of the distance it has
 * gone, that of a steady jet only as the distance (the usual laws for a starting puff and a turbulent jet). An engine that
 * fires a few times a second blows puffs; one that fires many times a second blows a jet. Once the jet is spent the gas
 * drifts and rises as warm smoke does. Pure arithmetic so it can be tested; particles only, nothing here is read by the
 * simulation.
 */
public final class ExhaustJet {

	/** Speed out of the pipe, blocks a tick, of an engine barely turning over and with nothing asked of it: 3 m/s. */
	public static final float IDLE = 0.15f;
	/** The most it adds, at full speed with the engine working flat out: 15 m/s in all. */
	public static final float FULL_EXTRA = 0.6f;
	/**
	 * Blocks the gas keeps its speed for before mixing starts to slow it: the core of a jet, about six pipe bores for the
	 * bore of an exhaust opening.
	 */
	public static final float REACH = 0.3f;
	/** Firings a second through one pipe below which each one leaves as a puff of its own, and above which they are a jet. */
	public static final float PUFFS_BELOW = 2;
	public static final float JET_ABOVE = 10;
	/** How the speed of a lone puff and of a steady jet fall with distance: as its cube, and as itself. */
	public static final float PUFF_DECAY = 3;
	public static final float JET_DECAY = 1;
	/** Speed, blocks a tick, below which what is left of the jet is lost in the drift of the air. */
	public static final float SPENT = 0.01f;

	private ExhaustJet() {
	}

	/**
	 * Speed out of the pipe, blocks a tick. The gas pushed out each second grows with the engine's speed and with how much
	 * charge it burns, which is how hard it is working.
	 *
	 * @param rev  the engine's speed against 256 RPM, 0 to 1
	 * @param work how hard it is working, 0 to a little over 1
	 */
	public static float exitSpeed(float rev, float work) {
		float r = clamp(rev, 0, 1);
		float w = clamp(work, 0, 1.1f);
		return IDLE + FULL_EXTRA * r * (0.4f + 0.6f * w);
	}

	/**
	 * How the speed falls with distance for an engine firing {@code firingsPerSecond} times a second through its pipes:
	 * {@link #PUFF_DECAY} for separate puffs, easing to {@link #JET_DECAY} as they run together into a jet.
	 */
	public static float decay(float firingsPerSecond) {
		float steady = clamp((firingsPerSecond - PUFFS_BELOW) / (JET_ABOVE - PUFFS_BELOW), 0, 1);
		return PUFF_DECAY + (JET_DECAY - PUFF_DECAY) * steady;
	}

	/** Firings a second of an engine of {@code cylinders} four-stroke cylinders at {@code rpm}, shared out over {@code pipes}. */
	public static float firingsPerSecond(int cylinders, float rpm, int pipes) {
		return Math.max(0, cylinders) * Math.abs(rpm) / 120f / Math.max(1, pipes);
	}

	/**
	 * Blocks gas that left the pipe at {@code exit} has gone after {@code ticks} ticks: straight on at that speed for
	 * {@link #REACH}, then slowing as {@code decay} says (the speed falls as the distance to the power {@code decay}, so the
	 * distance to the power {@code decay + 1} grows evenly with time).
	 */
	public static float distance(float exit, float decay, float ticks) {
		if (exit <= 0 || ticks <= 0)
			return 0;
		float atReach = REACH / exit;
		if (ticks <= atReach)
			return exit * ticks;
		double power = decay + 1;
		double grown = Math.pow(REACH, power) + power * exit * Math.pow(REACH, decay) * (ticks - atReach);
		return (float) Math.pow(grown, 1 / power);
	}

	/**
	 * Blocks the jet carries gas of age {@code age} ticks during its next tick, or 0 once that is under {@link #SPENT} and
	 * the gas is left to drift.
	 */
	public static float step(float exit, float decay, int age) {
		float step = distance(exit, decay, age + 1) - distance(exit, decay, age);
		return step < SPENT ? 0 : step;
	}

	private static float clamp(float value, float low, float high) {
		return Float.isNaN(value) ? low : Math.max(low, Math.min(high, value));
	}
}
