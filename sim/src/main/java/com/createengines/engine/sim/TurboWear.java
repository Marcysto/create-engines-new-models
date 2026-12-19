package com.createengines.engine.sim;

/**
 * The wear mode's turbocharger: the bearings and the wheel wear with boost, exhaust heat and a dry oil feed, a worn turbo makes less boost
 * (its wheel no longer seals), and a badly worn one can fail, which leaves it making no boost until it is replaced. A failure never harms
 * the engine: it only loses what the turbo gave. A badly worn one on a compression engine can also lose an oil seal: the engine then
 * burns its own oil as fuel nothing meters, and can run away (see {@link #leakShare}). Pure numbers, see {@link Wear}.
 */
public final class TurboWear {

	/** Seconds a turbo lasts working at the reference load (half a bar of boost) with warm, clean oil. */
	public static final double LIFE = 6 * 3600;
	/** The boost, in bars over ambient, that is the reference load. */
	public static final double REFERENCE_BOOST = 0.5;
	/** Idling with no boost still turns the wheel on its bearings: this share of the reference wear. */
	public static final double IDLE_FLOOR = 0.1;
	/** A spent turbo makes this much less boost. */
	public static final double MAX_BOOST_LOSS = 0.3;
	/** Failure chance per second of a spent turbo at the reference boost. */
	public static final double FAILURE_RATE = 0.002;
	/** Boost is read up to this many bars over ambient and no further, so absurd inputs cannot overflow the figures. */
	public static final double MAX_BOOST = 50;
	/** Boost beyond this many bars over ambient is overspeed: the chance of failure doubles for each bar past it. */
	public static final double OVERSPEED = 1.5;
	/** How likely a seal is to go, against the turbo failing outright. */
	public static final double LEAK_ODDS = 0.5;
	/** Oil a spent turbo's leaking seal passes into each injection at the reference boost, as a share of the cylinder's largest shot. */
	public static final double LEAK_FLOW = 1;
	/** The share of that flow a seal has just past {@link Wear#FAILURE_FROM}; it rises to all of it on a spent turbo. */
	public static final double LEAK_YOUNG = 0.75;
	/** The flow is never less than at this share of the reference boost, so an idling engine can run away, and no more past that many. */
	public static final double LEAK_FLOOR = 1;
	public static final double LEAK_CEILING = 1.5;

	private TurboWear() {
	}

	/** Wear in {@code dt} seconds at {@code boost} bars over ambient, exhaust {@code temperature} and oil {@code film}. */
	public static double wear(double boost, double temperature, double film, double dt) {
		if (!Double.isFinite(dt))
			return 0;
		double load = Double.isFinite(boost) ? SimMath.clamp(boost, 0, MAX_BOOST) / REFERENCE_BOOST : 0;
		double factor = Math.max(IDLE_FLOOR, load * load) * Wear.heatFactor(temperature) * Wear.dryFactor(film);
		return Math.min(1, Math.max(0, dt) / LIFE * factor * Balance.turboWear);
	}

	/** The share of its boost a turbo this worn still makes: 1 for one that has not worn. */
	public static double boostShare(double wear) {
		double w = Wear.clamp(wear);
		return 1 - MAX_BOOST_LOSS * w * w;
	}

	/** The chance in {@code dt} seconds that a turbo this worn fails: zero below {@link Wear#FAILURE_FROM}, rising with the cube past it and with boost. */
	public static double failureChance(double wear, double boost, double dt) {
		if (!Double.isFinite(dt))
			return 0;
		double past = Math.max(0, (Wear.clamp(wear) - Wear.FAILURE_FROM) / (1 - Wear.FAILURE_FROM));
		double b = Double.isFinite(boost) ? SimMath.clamp(boost, 0, MAX_BOOST) : 0;
		double over = StrictMath.pow(2, Math.min(20, Math.max(0, b - OVERSPEED)));
		double load = Math.max(1, b / REFERENCE_BOOST);
		return Math.min(1, FAILURE_RATE * past * past * past * load * over * Math.max(0, dt) * Balance.failureChance);
	}

	/** The chance in {@code dt} seconds that an oil seal goes: {@link #LEAK_ODDS} of the chance of failure, on the same terms. */
	public static double leakChance(double wear, double boost, double dt) {
		return LEAK_ODDS * failureChance(wear, boost, dt);
	}

	/**
	 * The oil a leaking seal passes into each injection, as a share of the cylinder's largest shot: more for a more worn turbo, and
	 * more with boost past the reference. Per shot, so what it passes in a second rises with the engine's speed too.
	 */
	public static double leakShare(double wear, double boost) {
		double past = Math.max(0, (Wear.clamp(wear) - Wear.FAILURE_FROM) / (1 - Wear.FAILURE_FROM));
		double load = Double.isFinite(boost) ? SimMath.clamp(boost / REFERENCE_BOOST, LEAK_FLOOR, LEAK_CEILING) : LEAK_FLOOR;
		return LEAK_FLOW * (LEAK_YOUNG + (1 - LEAK_YOUNG) * past) * load;
	}
}
