package com.createengines.engine.sim;

import org.jetbrains.annotations.Nullable;

/**
 * How the crank sets a {@link CylinderModel}'s place in its own cycle, and how that cylinder is stepped: the one thing that
 * differs between a piston under a camshaft ({@link #PISTON}), a Wankel chamber whose ports are cut in the housing
 * ({@link RotaryDrive}) and a two-stroke ({@link PortedDrive}). It replaces the flag the simulation used to test on every step.
 * <p>
 * A drive holds no per-cylinder state beyond fixed numbers, so one may be shared.
 */
interface CycleDrive {

	/** A piston: its cycle is the crank's angle past its own top dead centre, and a camshaft (if any) times its valves. */
	CycleDrive PISTON = new PistonDrive();

	/** The cylinder's angle past top dead centre, from the crank's two angles; {@code tdc} is where it reaches it. */
	double cycleAngle(double rotorAngle, double rotaryAngle, int direction, double tdc);

	/** Degrees of the cylinder's own cycle for each degree the shaft turns. */
	double scale();

	/** Shaft degrees one cycle takes. */
	double cycleDegrees();

	/** Whether the valves and injection follow the cylinder's own cycle, fixed by ports and not by a camshaft. */
	boolean ported();

	/** Whether something fixes when the valves open and the injector fires. */
	boolean timed(@Nullable Camshaft camshaft);

	/** Whether valve timing is locked to the shaft. */
	boolean phaseLocked(@Nullable Camshaft camshaft);

	/** Steps {@code cylinder} by {@code delta} crank degrees in {@code dt} seconds and returns the work it did. */
	double advance(CylinderModel cylinder, double angle, double rotaryAngle, int direction, double delta, double dt);

	/** Whether only a spark (or a plasma system) lights a charge here: heat and a pilot shot never do. */
	default boolean sparkOnly() {
		return false;
	}

	/** Takes note of the camshaft a cylinder driven this way was built on. */
	default void fit(@Nullable Camshaft camshaft) {
	}

	/** The camshaft speed, as a share of the crank's, that keeps a cylinder driven this way in time. */
	default double camRatio() {
		return Camshaft.FOUR_STROKE_RATIO;
	}

	/** Whether there is an exhaust valve for a compression brake to open. */
	default boolean exhaustValve() {
		return true;
	}

	/**
	 * The cycle angle the intake opens by and a cycle ends on: the cam's, unless the intake ports are cut in the barrel and
	 * follow the piston.
	 */
	default double portAngle(double camAngle, double pistonAngle) {
		return camAngle;
	}

	/** How far {@link #portAngle} moves in a step. */
	default double portDelta(double camDelta, double delta) {
		return camDelta;
	}

	/**
	 * A multiple of how freely the intake flows.
	 *
	 * @param scavengingDensity the density of the air a turning blower feeds the cylinder from, 0 with no turning blower
	 */
	default double intakeFlow(double scavengingDensity) {
		return 1;
	}

	/** A multiple of how freely the exhaust flows. */
	default double exhaustFlow() {
		return 1;
	}

	/** The pressure the air reaches the intake at, given the manifold's; see {@link #intakeFlow} for the density. */
	default double push(double intakePressure, double scavengingDensity) {
		return intakePressure;
	}

	/** Share of a spark fuel's shot that leaves through the exhaust unburned, as it goes in. */
	default double shortCircuit() {
		return 0;
	}

	/** How many times longer than usual a charge burns when nothing but compression (or a pilot) lit it. */
	default double compressionBurn() {
		return 1;
	}

	/** Share of a spark-lit charge lost at {@code rpm} to an exhaust port off its tune. */
	default double offTuneLoss(double rpm) {
		return 0;
	}

	/** Oil burned with the charge, in the lubrication demand of this many moving parts. */
	default double burntOilParts() {
		return 0;
	}

	final class PistonDrive implements CycleDrive {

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
			return SimMath.CYCLE;
		}

		@Override
		public boolean ported() {
			return false;
		}

		@Override
		public boolean timed(@Nullable Camshaft camshaft) {
			return camshaft != null;
		}

		@Override
		public boolean phaseLocked(@Nullable Camshaft camshaft) {
			return camshaft != null && camshaft.isPhaseLocked();
		}

		@Override
		public double advance(CylinderModel cylinder, double angle, double rotaryAngle, int direction, double delta,
							  double dt) {
			Camshaft camshaft = cylinder.camshaft();
			double camDelta = camshaft == null ? 0 : 2 * camshaft.ratio * delta;
			return cylinder.step(cylinder.pistonAngle(angle, direction), delta, cylinder.camCycleAngle(), camDelta, dt);
		}
	}

	/**
	 * One chamber of a Wankel rotor: it is in step with the shaft by the housing's gears, so its ports follow its own
	 * cycle, which is the shaft's angle in {@link CylinderModel#ROTARY_CYCLE} degrees scaled by {@link #scale()} and
	 * set ahead by {@code cycleOffset}, the chamber's place on the rotor.
	 */
	final class RotaryDrive implements CycleDrive {
		private final double cycleOffset;

		RotaryDrive(double cycleOffset) {
			this.cycleOffset = cycleOffset;
		}

		@Override
		public double cycleAngle(double rotorAngle, double rotaryAngle, int direction, double tdc) {
			double shaft = SimMath.wrap(rotaryAngle - direction * tdc, CylinderModel.ROTARY_CYCLE);
			return SimMath.wrap(shaft * CylinderModel.ROTARY_SCALE + cycleOffset);
		}

		@Override
		public double scale() {
			return CylinderModel.ROTARY_SCALE;
		}

		@Override
		public double cycleDegrees() {
			return CylinderModel.ROTARY_CYCLE;
		}

		@Override
		public boolean ported() {
			return true;
		}

		// A rotor's long, thin chamber loses too much heat to its walls for the charge to light itself
		@Override
		public boolean sparkOnly() {
			return true;
		}

		@Override
		public boolean timed(@Nullable Camshaft camshaft) {
			return true;
		}

		@Override
		public boolean phaseLocked(@Nullable Camshaft camshaft) {
			return true;
		}

		@Override
		public double advance(CylinderModel cylinder, double angle, double rotaryAngle, int direction, double delta,
							  double dt) {
			double cycle = cylinder.pistonAngle(angle, rotaryAngle, direction);
			double cycleDelta = delta * scale();
			return cylinder.step(cycle, cycleDelta, cycle, cycleDelta, dt);
		}
	}
}
