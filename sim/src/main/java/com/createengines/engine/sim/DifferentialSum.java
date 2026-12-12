package com.createengines.engine.sim;

/**
 * How a summing differential joins two engines onto one load. Each engine keeps its own network, simulation and governor;
 * the differential is a source on a third network, its output. It is the carrier of a real differential: it turns at the
 * <b>mean</b> of the two input speeds, and the load on it is shared as <b>equal torque</b>, so each engine carries half of
 * the output's torque at its own speed. Power in is then the power out: torque/2 times each speed, summed, is the torque
 * times the mean. With the torque shared unevenly the mean is weighted the same way, so that still holds.
 * <p>
 * Everything is per RPM, as Create's stress is (a block's stress is its impact times its speed, and so is its capacity
 * as the crankshaft publishes it), so a torque here is a stress per RPM.
 */
public final class DifferentialSum {

	private DifferentialSum() {
	}

	/** The output's speed, RPM, for two input speeds: the mean of their sizes (it turns one way, whichever way an input does). */
	public static double outputRpm(double a, double b) {
		return (size(a) + size(b)) / 2;
	}

	/**
	 * The most torque, per RPM of the output, the two engines can carry between them: each carries half, so the weaker
	 * engine sets it, doubled.
	 */
	public static double outputCapacity(double capacityA, double capacityB) {
		return 2 * Math.min(clean(capacityA), clean(capacityB));
	}

	/** The least and most share of the output one engine may be given by the torque bias dial. */
	public static final double MIN_SHARE = 0.3;
	public static final double MAX_SHARE = 0.7;
	/** An engine slower than this share of the other's is dropped by the overrun clutch... */
	public static final double DROP_BELOW = 0.6;
	/** ...and picked up again once it is back above this share (higher than the drop, so it does not chatter). */
	public static final double PICK_UP_ABOVE = 0.75;

	/** Which engine the overrun clutch has let go of. */
	public enum Dropped {
		NONE, A, B
	}

	/** A share of the output asked of engine A, held to the dial's range; junk reads as an even half. */
	public static double shareOfA(double share) {
		return Double.isFinite(share) ? Math.min(MAX_SHARE, Math.max(MIN_SHARE, share)) : 0.5;
	}

	/**
	 * The most torque, per RPM of the output, the two engines can carry when engine A carries {@code shareA} of it and B the
	 * rest: engine <i>i</i> carries <i>wᵢ</i> of the output, so the output can carry the least of capacity over share. At
	 * an even half it is {@link #outputCapacity(double, double)}.
	 */
	public static double outputCapacity(double capacityA, double capacityB, double shareA) {
		double a = shareOfA(shareA);
		return Math.min(clean(capacityA) / a, clean(capacityB) / (1 - a));
	}

	/**
	 * What each engine is asked to carry: half the output's torque, never more than the engine offers, so a weak engine
	 * is not asked past what it has and stops dead.
	 */
	public static double engineLoad(double outputImpact, double engineCapacity) {
		return Math.min(clean(outputImpact) / 2, clean(engineCapacity));
	}

	/** As {@link #engineLoad(double, double)}, for an engine that carries {@code share} of the output's torque. */
	public static double engineLoad(double outputImpact, double engineCapacity, double share) {
		double w = Double.isFinite(share) ? Math.min(1, Math.max(0, share)) : 0.5;
		return Math.min(clean(outputImpact) * w, clean(engineCapacity));
	}

	/**
	 * What the overrun clutch lets go of, from the two speeds and what it let go of last time. The slower engine is dropped
	 * once it falls below {@link #DROP_BELOW} of the other's speed, and held dropped until it is back above
	 * {@link #PICK_UP_ABOVE}. Two engines at a stop, or near each other's speed, drop nothing.
	 */
	public static Dropped overrun(double speedA, double speedB, Dropped before) {
		double a = size(speedA);
		double b = size(speedB);
		// An engine already dropped is held to the higher bar; two engines at a stop fail both tests
		if (a < (before == Dropped.A ? PICK_UP_ABOVE : DROP_BELOW) * b)
			return Dropped.A;
		if (b < (before == Dropped.B ? PICK_UP_ABOVE : DROP_BELOW) * a)
			return Dropped.B;
		return Dropped.NONE;
	}

	/**
	 * The output's speed when A carries {@code shareA} of its torque: the two speeds weighted by their shares, so the
	 * power the output gives is the power the two inputs are asked for. With one dropped, the running engine's own.
	 */
	public static double outputRpm(double a, double b, double shareA, Dropped dropped) {
		double w = shareOfA(shareA);
		return switch (dropped) {
			case A -> size(b);
			case B -> size(a);
			case NONE -> w * size(a) + (1 - w) * size(b);
		};
	}

	/** The output's capacity with one engine dropped: the running engine's alone (it carries the whole output). */
	public static double outputCapacity(double capacityA, double capacityB, double shareA, Dropped dropped) {
		return switch (dropped) {
			case A -> clean(capacityB);
			case B -> clean(capacityA);
			case NONE -> outputCapacity(capacityA, capacityB, shareA);
		};
	}

	/** An engine's load with the clutch: nothing if it is dropped, the whole output if the other is, else its share. */
	public static double engineLoad(double outputImpact, double engineCapacity, double share, boolean dropped, boolean otherDropped) {
		if (dropped)
			return 0;
		return otherDropped ? Math.min(clean(outputImpact), clean(engineCapacity)) : engineLoad(outputImpact, engineCapacity, share);
	}

	/** The output's torque per RPM, from the stress its network asks and the speed it turns at (0 with nothing turning). */
	public static double outputImpact(double networkStress, double outputRpm) {
		double rpm = size(outputRpm);
		return rpm > 0 ? clean(networkStress) / rpm : 0;
	}

	private static double size(double value) {
		return Double.isFinite(value) ? Math.abs(value) : 0;
	}

	private static double clean(double value) {
		return Double.isFinite(value) ? Math.max(0, value) : 0;
	}
}
