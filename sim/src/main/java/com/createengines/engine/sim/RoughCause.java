package com.createengines.engine.sim;

/**
 * Why an engine runs rough, for the goggles: the first of a few causes that fits what it is doing, most fixable first.
 * Information only; nothing here feeds back into the simulation.
 */
public enum RoughCause {
	/** Some cylinders are not firing, so the rest fire in bunches. */
	MISFIRING,
	/** Cylinders fire together, or the gaps between firings differ a lot: the cam or throw angles are not spread evenly. */
	UNEVEN,
	/** Two cylinders or fewer: each pulse is a large share of the cycle, and only mass smooths it. */
	FEW_CYLINDERS,
	/** Evenly spaced, but the crank carries too little mass to ride the gaps out. */
	LIGHT;

	/** How much longer than the even gap the longest gap has to be to blame the spacing. */
	public static final double UNEVEN_RATIO = 1.25;

	/**
	 * @param cylinders the engine's cylinders
	 * @param firing    how many are firing
	 * @param intervals gaps between consecutive firings around the 720 degree cycle, empty when under two fire
	 */
	public static RoughCause of(int cylinders, int firing, float[] intervals) {
		if (firing < cylinders)
			return MISFIRING;
		if (intervals.length >= 2) {
			double longest = 0;
			double shortest = 720;
			for (float gap : intervals) {
				longest = Math.max(longest, gap);
				shortest = Math.min(shortest, gap);
			}
			// Under a degree apart is one firing, as FiringPattern counts it
			if (shortest < 1 || longest > UNEVEN_RATIO * 720.0 / intervals.length)
				return UNEVEN;
		}
		return cylinders <= 2 ? FEW_CYLINDERS : LIGHT;
	}
}
