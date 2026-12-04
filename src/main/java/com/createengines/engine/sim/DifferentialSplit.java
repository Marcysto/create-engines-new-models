package com.createengines.engine.sim;

/**
 * How a differential shares its input between its two sides. The differential is one block, like a gearbox with no
 * straight-through output: its two side faces turn the same way, each at its own share of the input speed. Everything on
 * both sides stays in the input's Create network, so the engine feels each side's load at that side's speed, as it does
 * through a gearbox, and what is left to decide here is only the two shares.
 * <p>
 * A side's load is its stress per RPM (Create charges a block its impact times its speed, so stress per RPM is torque). An
 * <b>open</b> differential gives both sides the same torque, so the lighter side spins up and the heavier one slows: with
 * one side unloaded it turns at twice the input and the other only creeps (the one wheel on ice). Here the sides share twice
 * the input in inverse proportion to their loads, which is that behaviour without the real one's knife edge. A
 * <b>limited-slip</b> one blends that towards a <b>locked</b> one, where both sides turn at the input speed like a plain
 * shaft. The blend is the bias: 0 open, 1 locked.
 * <p>
 * A side never stops dead: it creeps at {@link #CREEP} of the input at least. A side at no speed would leave the network,
 * and its load could no longer be read to speed it up again. Shares are whole steps of {@link #STEP}, so a load that wavers
 * a little does not re-propagate the network each time.
 */
public final class DifferentialSplit {

	/** Shares come in steps of this; a power of two, so every share is an exact float. */
	public static final double STEP = 1 / 32d;
	/** The least share a side turns at: one step. */
	public static final double CREEP = STEP;
	/** The most: an open differential's unloaded side turns at twice the input. */
	public static final double MOST = 2;

	private DifferentialSplit() {
	}

	/**
	 * One split: each side's speed over the input's, both positive (the sides turn the same way as each other).
	 */
	public record Split(double left, double right) {

		public static final Split EVEN = new Split(1, 1);

		/** How far the sides differ, as a share of the input speed: what the clutch pack slips by. */
		public double slip() {
			return Math.abs(left - right);
		}
	}

	/**
	 * @param leftLoad  the left side's stress per RPM of that side
	 * @param rightLoad the right side's stress per RPM of that side
	 * @param bias      0 open, 1 locked, between for a limited-slip
	 */
	public static Split split(double leftLoad, double rightLoad, double bias) {
		double l = clean(leftLoad);
		double r = clean(rightLoad);
		double b = Double.isFinite(bias) ? Math.max(0, Math.min(1, bias)) : 0;
		double total = l + r;
		if (!(total > 0) || !Double.isFinite(total))
			return Split.EVEN;
		// Open: the sides share twice the input, the lighter side taking more
		double openLeft = 2 * r / total;
		double openRight = 2 * l / total;
		return new Split(share((1 - b) * openLeft + b), share((1 - b) * openRight + b));
	}

	/**
	 * The most share a side may have at {@code inputRpm} so that it stays within {@code maxRpm} (Create breaks a block
	 * turned faster than its limit), never under {@link #CREEP} nor over {@link #MOST}.
	 */
	public static double ceiling(double inputRpm, double maxRpm) {
		double input = Math.abs(inputRpm);
		if (!(input > 0) || !Double.isFinite(input) || !Double.isFinite(maxRpm))
			return MOST;
		return Math.max(CREEP, Math.min(MOST, Math.floor(maxRpm / input / STEP) * STEP));
	}

	/** Rounded to the nearest step, between {@link #CREEP} and {@link #MOST}. */
	public static double share(double share) {
		if (!Double.isFinite(share))
			return 1;
		return Math.max(CREEP, Math.min(MOST, Math.round(share / STEP) * STEP));
	}

	private static double clean(double load) {
		return Double.isFinite(load) ? Math.max(0, load) : 0;
	}
}
