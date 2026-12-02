package com.createengines.engine.sim;

/**
 * The mean speed over the last whole firing cycle, up to date at every tick: what the shaft is told just after the throttle has
 * been asked to move, so that it answers at once. {@link MeanSpeed} lags up to two cycles, which is steadier (it smooths
 * a governor's hunting and a slow settling) and is what is shown the rest of the time.
 * <p>
 * The cycle is kept as the time each small slice of it last took, so the window slides: it is always exactly one cycle long
 * (the firing ripple cancels) and lags about half a cycle. With no whole cycle to go by it is the instant speed. It is only
 * read from outside; nothing in the simulation runs on it.
 */
public final class SlidingSpeed {

	/** Crank degrees in one slice, a whole share of the cycle. */
	private static final double SLICE = 10;
	private static final int SLICES = (int) (SimMath.CYCLE / SLICE);

	/** Seconds each of the last slices took, a ring whose oldest entry is at {@code next}. */
	private final double[] seconds = new double[SLICES];
	private int next;
	private int count;
	/** The slice being turned through now: how far into it the crank is, and how long that has taken. */
	private double degreesIn;
	private double secondsIn;
	private double value;

	/** Takes in a step of the crank. One that cannot be read forgets the window. */
	void turn(double degrees, double dt) {
		if (!(degrees > 0 && degrees <= SimMath.CYCLE && dt > 0) || !Double.isFinite(dt)) {
			forget();
			return;
		}
		double perDegree = dt / degrees;
		while (degreesIn + degrees >= SLICE) {
			double part = SLICE - degreesIn;
			seconds[next] = secondsIn + part * perDegree;
			next = (next + 1) % SLICES;
			count = Math.min(SLICES, count + 1);
			degrees -= part;
			degreesIn = 0;
			secondsIn = 0;
		}
		degreesIn += degrees;
		secondsIn += degrees * perDegree;
	}

	/**
	 * Works out the figure at the end of a tick.
	 *
	 * @param instant the crank's speed now, RPM
	 * @param own     whether the engine turned itself through the tick; false for a crank that is stopped, held by a clutch or
	 *                placed by a restore, which forgets the window
	 */
	void update(double instant, boolean own) {
		double now = Double.isFinite(instant) ? instant : 0;
		if (!own || !(now > 0)) {
			forget();
			value = now;
			return;
		}
		double cycle = 0;
		for (int i = 0; i < count; i++)
			cycle += seconds[i];
		double mean = SimMath.CYCLE / 360 * 60 / cycle;
		value = count == SLICES && Double.isFinite(mean) ? mean : now;
	}

	private void forget() {
		next = 0;
		count = 0;
		degreesIn = 0;
		secondsIn = 0;
	}

	/** Carries on from where {@code other} is, window and all. */
	void copyFrom(SlidingSpeed other) {
		System.arraycopy(other.seconds, 0, seconds, 0, SLICES);
		next = other.next;
		count = other.count;
		degreesIn = other.degreesIn;
		secondsIn = other.secondsIn;
		value = other.value;
	}

	/** RPM. */
	double rpm() {
		return value;
	}
}
