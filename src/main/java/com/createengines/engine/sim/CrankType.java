package com.createengines.engine.sim;

/**
 * The kind of a crank throw. A lightweight one has little to swing, so the shaft picks up speed sooner, but it twists sooner
 * under a long line's load; a heavy-duty one is the reverse. {@link #STANDARD} is the Crank Throw, exactly as it always was.
 */
public enum CrankType {
	STANDARD(1, 1),
	LIGHT(0.5, 1.5),
	HEAVY(2, 0.5);

	/** Scale on a throw's rotational inertia. */
	public final double inertia;
	/** How many throws this one counts as towards the {@link Torsion#FREE_THROWS} a line carries free. */
	public final double flex;

	CrankType(double inertia, double flex) {
		this.inertia = inertia;
		this.flex = flex;
	}
}
