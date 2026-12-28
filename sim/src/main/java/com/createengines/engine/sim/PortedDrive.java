package com.createengines.engine.sim;

import org.jetbrains.annotations.Nullable;

/**
 * A two-stroke piston: its intake ports are cut in the barrel, so they open and shut with the piston about bottom dead centre,
 * and its cycle is one turn of the crank. The rest of a cylinder works in cycle degrees of 720 to a cycle (0 where one ends,
 * 360 at firing top dead centre), so here each degree of crank is two of those, and a cycle ends at bottom dead centre with the
 * ports open.
 * <p>
 * There are two of them. The {@link #crankcase} engine has no camshaft: its exhaust port is cut in the barrel too, and the
 * crankcase under the piston pumps each charge through. The {@link #uniflow} engine has exhaust valves and an injector worked
 * by a camshaft geared 1:1, and nothing moves through it unless a blower is turning.
 *
 * @param cammed       whether a camshaft works the exhaust valve and the injector
 * @param portFlow     how much more freely the ports and valves flow than a four-stroke's
 * @param pumping      pressure the air is sent in at, as a multiple of the intake's: the crankcase pump
 * @param scavenge     the least pressure a turning blower sends the air in at, atmospheres; 0 where the engine pumps for itself
 * @param shortCircuit share of a spark fuel's shot that goes straight out of the exhaust port with the fresh charge
 * @param offTune      share of a spark-lit charge lost at a standstill to a port off its tune, less as the speed rises
 * @param compressionBurn how many times longer a charge lit without a plug burns: a crankcase engine on compression is a slow
 *                        hot-bulb engine
 * @param burntOilParts oil burned with the charge, in the {@link Lubrication} demand of this many moving parts
 */
record PortedDrive(boolean cammed, double portFlow, double pumping, double scavenge, double shortCircuit, double offTune,
				   double compressionBurn, double burntOilParts) implements CycleDrive {

	/** The shipped crankcase engine. */
	static final PortedDrive CRANKCASE = crankcase(2, 1.43, 0.3, 0.5, 3);
	/** The shipped uniflow engine. */
	static final PortedDrive UNIFLOW = uniflow(3.2, 1.15);

	/** The speed, RPM, a crankcase engine's exhaust port is tuned for: from here up none of the charge is lost to the tune. */
	static final double TUNED_RPM = 128 * CylinderSpec.SPEED_GAIN;

	/** Shaft degrees of one two-stroke cycle. */
	static final double CYCLE = 360;
	/** The extra oil a crankcase engine burns with its charge, as moving parts' worth of demand. */
	private static final double BURNT_OIL_PARTS = 2;

	static PortedDrive crankcase(double portFlow, double pumping, double shortCircuit, double offTune, double compressionBurn) {
		return new PortedDrive(false, portFlow, pumping, 0, shortCircuit, offTune, compressionBurn, BURNT_OIL_PARTS);
	}

	static PortedDrive uniflow(double portFlow, double scavenge) {
		return new PortedDrive(true, portFlow, 1, scavenge, 0, 0, 1, 0);
	}

	/** Grows in a straight line from nothing at {@link #TUNED_RPM} to {@link #offTune} at a standstill. */
	@Override
	public double offTuneLoss(double rpm) {
		return offTune * Math.max(0, 1 - rpm / TUNED_RPM);
	}

	@Override
	public double cycleAngle(double rotorAngle, double rotaryAngle, int direction, double tdc) {
		return SimMath.wrap(rotorAngle - direction * tdc);
	}

	@Override
	public double scale() {
		return 1;
	}

	@Override
	public double cycleDegrees() {
		return CYCLE;
	}

	@Override
	public boolean ported() {
		return !cammed;
	}

	@Override
	public boolean timed(@Nullable Camshaft camshaft) {
		return !cammed || camshaft != null;
	}

	@Override
	public boolean phaseLocked(@Nullable Camshaft camshaft) {
		return !cammed || camshaft != null && camshaft.locksAtCrankSpeed();
	}

	@Override
	public void fit(@Nullable Camshaft camshaft) {
		if (cammed && camshaft != null)
			camshaft.serveTwoStroke();
	}

	/** A crankcase engine's exhaust is a port in the barrel. */
	@Override
	public boolean exhaustValve() {
		return cammed;
	}

	/** A two-stroke's cam turns once for each firing, so once for each turn of the crank. */
	@Override
	public double camRatio() {
		return 1;
	}

	/** Where the piston is in cycle degrees of 720: bottom dead centre is 0, firing top dead centre 360. */
	private static double portCycle(double pistonAngle) {
		return SimMath.wrap(2 * pistonAngle + 360);
	}

	@Override
	public double portAngle(double camAngle, double pistonAngle) {
		return portCycle(pistonAngle);
	}

	@Override
	public double portDelta(double camDelta, double delta) {
		return 2 * delta;
	}

	/**
	 * A uniflow engine passes air only while a blower feeds it: it has no stroke that draws. A crankcase engine pumps for
	 * itself.
	 */
	@Override
	public double intakeFlow(double scavengingDensity) {
		return cammed && !(scavengingDensity > 0) ? 0 : portFlow;
	}

	@Override
	public double exhaustFlow() {
		return portFlow;
	}

	/** A roots blower moves air at any speed, so a turning one pushes at {@link #scavenge} before it has made any boost. */
	@Override
	public double push(double intakePressure, double scavengingDensity) {
		return cammed ? Math.max(intakePressure, scavenge * scavengingDensity) : intakePressure * pumping;
	}

	@Override
	public double advance(CylinderModel cylinder, double angle, double rotaryAngle, int direction, double delta, double dt) {
		double piston = cylinder.pistonAngle(angle, direction);
		if (!cammed)
			return cylinder.step(piston, delta, portCycle(piston), 2 * delta, dt);
		Camshaft camshaft = cylinder.camshaft();
		double camDelta = camshaft == null ? 0 : 2 * camshaft.ratio * delta;
		return cylinder.step(piston, delta, cylinder.camCycleAngle(), camDelta, dt);
	}
}
