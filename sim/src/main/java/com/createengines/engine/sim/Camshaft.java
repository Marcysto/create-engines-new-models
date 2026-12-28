package com.createengines.engine.sim;

/**
 * A camshaft line. It turns at {@link #ratio} times crank speed, whatever gearing the player built.
 * <p>
 * When the ratio is exactly the four-stroke 1:2, the gears hold the cam in a fixed phase with the crank
 * (cam angle = crank angle / 2). At any other ratio the cam drifts against the crank and the valve events wander
 * through the cycle: the engine runs badly or not at all, without any special rule saying so.
 * <p>
 * A line that works a two-stroke's exhaust valves (see {@link PortedDrive#UNIFLOW}) is held in phase at 1:1 as well, for
 * those cylinders; to a four-stroke, 1:1 is as wrong as ever.
 */
public final class Camshaft {

	public static final double FOUR_STROKE_RATIO = 0.5;
	private static final double LOCK_TOLERANCE = 0.005;

	/** |cam speed / crank speed|, measured from the actual kinetic network. */
	public double ratio = FOUR_STROKE_RATIO;
	/** Cam rotation in degrees, [0, 360). */
	double angle;
	/** Whether a two-stroke's cylinder was built on this line. */
	private boolean twoStroke;

	public boolean isPhaseLocked() {
		return Math.abs(ratio - FOUR_STROKE_RATIO) < LOCK_TOLERANCE;
	}

	/** Whether the line is in phase for two-stroke cylinders: it serves some, and turns with the crank. */
	public boolean locksAtCrankSpeed() {
		return twoStroke && Math.abs(ratio - 1) < LOCK_TOLERANCE;
	}

	void serveTwoStroke() {
		twoStroke = true;
	}

	/** Whether the line works a two-stroke's exhaust valves, so has to turn with the crank. */
	public boolean servesTwoStroke() {
		return twoStroke;
	}

	/** Whether the line turns as fast as what it serves needs: 1:1 for a two-stroke's cylinders, else 1:2. */
	public boolean inTime() {
		return twoStroke ? locksAtCrankSpeed() : isPhaseLocked();
	}

	/** A camshaft for a copy of this line's cylinders, geared as the engine they run on needs it. */
	Camshaft rig() {
		Camshaft copy = new Camshaft();
		if (twoStroke) {
			copy.twoStroke = true;
			copy.ratio = 1;
		}
		return copy;
	}

	void sync(double rotorAngle) {
		if (isPhaseLocked())
			angle = rotorAngle / 2;
		else if (locksAtCrankSpeed())
			angle = SimMath.wrap(rotorAngle, 360);
	}

	void advance(double rotorDegrees) {
		angle = SimMath.wrap(angle + ratio * rotorDegrees, 360);
	}

	public double angle() {
		return angle;
	}
}
