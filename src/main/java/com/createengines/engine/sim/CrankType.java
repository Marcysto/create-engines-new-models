package com.createengines.engine.sim;

/**
 * The kind of a crank throw, each the best at something. A lightweight one picks up speed soonest and rubs least, so it makes
 * the most of a short engine that already runs smooth, but it swings too little to smooth a rough one and twists sooner under
 * a long line's load. A heavy-duty one smooths a one or two cylinder engine on a slow network and holds a long line stiff,
 * at the price of friction and slow revving. {@link #STANDARD} is the Crank Throw, exactly as it always was: the one for the middle, and the
 * cheapest.
 */
public enum CrankType {
	STANDARD(1, 1, 0),
	LIGHT(0.5, 1.5, -0.015),
	HEAVY(2, 0.5, 0.015);

	/** Scale on a throw's rotational inertia. */
	public final double inertia;
	/** How many throws this one counts as towards the {@link Torsion#FREE_THROWS} a line carries free. */
	public final double flex;
	/**
	 * Friction torque a throw adds to each cylinder on it: a heavy one loads its bearings, a light one eases them. Always less
	 * than a cylinder's own friction, so nothing turns itself.
	 */
	public final double friction;

	CrankType(double inertia, double flex, double friction) {
		this.inertia = inertia;
		this.flex = flex;
		this.friction = friction;
	}
}
