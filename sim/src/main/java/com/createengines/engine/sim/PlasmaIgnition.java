package com.createengines.engine.sim;

/**
 * The Plasma Injection System: a better spark plug. It takes the plug's place, burns a charge faster, lights a leaner mixture and never
 * fouls, for twice the charge a firing. It is still the cylinder's one {@link IgnitionSource}, one that answers {@link
 * IgnitionSource#plasma()}: a flat battery stops it as it stops a plug, and a high-energy coil does not fit on it.
 * <p>
 * The numbers are here, with no Minecraft types, so they are unit tested; {@code Combustion} applies them and {@code BatteryIgnition}
 * supplies the charge.
 */
public final class PlasmaIgnition {

	/** Charge one firing takes from the bank, in plug sparks. */
	public static final double SPARKS = 2;
	/** What it multiplies the burn duration of a charge it lit by. */
	public static final double BURN = 0.75;
	/** What it multiplies the leanest equivalence ratio a plug can light by (lower is leaner). */
	public static final double LEAN = 0.6;
	/** What it multiplies a plug's wear in the wear mode by: it has no soot and no coil to speed it, and lasts longer besides. */
	public static final double WEAR = 0.5;

	private PlasmaIgnition() {
	}

	/** The leanest equivalence ratio lit, by this or by a plain plug. A plug's is {@code limit}, exactly. */
	public static double leanLimit(double limit, boolean plasma) {
		return plasma ? limit * LEAN : limit;
	}

	/** The burn duration of a charge lit by this or by a plain plug. A plug's is {@code burn}, exactly. */
	public static double burn(double burn, boolean plasma) {
		return plasma ? burn * BURN : burn;
	}
}
