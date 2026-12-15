package com.createengines.engine.sim;

import org.jetbrains.annotations.Nullable;

/**
 * A combustion chamber an addon drives: the addon supplies only its geometry (the volume of the gas against the crank angle, and how
 * far its intake and exhaust valves or ports are open), and gets the mod's gas, injection, ignition and burn: fuels and pack fuel
 * data, boost and intercooling through {@link #setIntakePressure}, cold starts, pre-ignition, soot, and a lean or rich charge that
 * will not light. It is what {@link CylinderModel} runs on, with the cylinder's own parts taken away.
 * <p>
 * Units are the simulation's: ambient pressure and temperature are 1 and an ordinary cylinder's swept volume is 1 (see
 * {@link CylinderSpec#CRUDE} for a figure to start from: flows around 25 per second, ignition delay 0.016 s, burn 0.047 s, which are
 * already scaled by the mod's speed gain). Gas is a charge of moles at a temperature; pressure is moles times temperature over volume.
 * <p>
 * It works in the chamber's own cycle, which repeats every {@code cycleDegrees} of crank angle: 720 for a four-stroke, 360 for a
 * two-stroke or a uniflow opposed-piston cylinder, whatever else the geometry does (two pistons in one bore are just a volume that is
 * the sum of both). {@link #step} is told the angle in that cycle, increasing; for a crank turning the other way, pass
 * {@code cycleDegrees - angle}. Nothing allocates in {@link #step}. Not thread-safe: it is stepped with its source, from one thread.
 * <p>
 * Pure Java, like the rest of the package. <b>Added in API 1.5.</b>
 */
public final class Chamber {

	/** What only the addon knows: the shape of its chamber over one cycle. */
	public interface Geometry {

		/** Volume of the gas at {@code cycleAngle} degrees into the cycle, in swept-volume units; never zero (there is always clearance). */
		double volume(double cycleAngle);

		/** How far open the intake valve or port is at that angle, 0 (shut) to 1 (fully open). */
		double intakeOpening(double cycleAngle);

		/** How far open the exhaust valve or port is, 0 to 1. */
		double exhaustOpening(double cycleAngle);
	}

	private static final double MAX_EXHAUST_BACK = 8;

	private final Geometry geometry;
	private final double cycleDegrees;
	private final double injectionAngle;
	private final double sparkAngle;
	private final double intakeFlow;
	private final double exhaustFlow;
	private final double maxFuelPerShot;
	private final double ignitionDelay;
	private final double burnDuration;

	private final Charge charge = new Charge();
	private final Ports ports = new Ports();
	private final CycleStats current = new CycleStats();
	private final CycleStats last = new CycleStats();
	private final Soiling soiling = new Soiling();
	private final CombustionInputs inputs = new Inputs();
	private final Combustion combustion = new Combustion(inputs, charge, current, soiling);

	private FuelSupply fuelSupply = FuelSupply.NONE;
	private IgnitionSource ignition = IgnitionSource.NONE;
	private double rack = 1;
	private double coldness;
	private double intakePressure = 1;
	private double intakeTemperature = 1;
	private double exhaustPressure = 1;
	private double scavengePressure = 1;
	private double stepFuel;

	/**
	 * @param geometry       the chamber's volume and valve opening over one cycle
	 * @param cycleDegrees   crank degrees in one cycle: 720 for a four-stroke, 360 for a two-stroke
	 * @param injectionAngle cycle angle at which fuel is injected, degrees
	 * @param sparkAngle     cycle angle at which a spark plug fires, degrees; {@link Double#NaN} for none
	 * @param intakeFlow     how fast pressure relaxes through a fully open intake, per second
	 * @param exhaustFlow    the same through a fully open exhaust
	 * @param maxFuelPerShot fuel a full shot delivers, mB
	 * @param ignitionDelay  seconds from injection to autoignition
	 * @param burnDuration   seconds to burn a full shot once lit
	 */
	public Chamber(Geometry geometry, double cycleDegrees, double injectionAngle, double sparkAngle, double intakeFlow,
				   double exhaustFlow, double maxFuelPerShot, double ignitionDelay, double burnDuration) {
		if (!(cycleDegrees > 0))
			throw new IllegalArgumentException("cycleDegrees must be positive: " + cycleDegrees);
		this.geometry = geometry;
		this.cycleDegrees = cycleDegrees;
		this.injectionAngle = injectionAngle;
		this.sparkAngle = sparkAngle;
		this.intakeFlow = intakeFlow;
		this.exhaustFlow = exhaustFlow;
		this.maxFuelPerShot = maxFuelPerShot;
		this.ignitionDelay = ignitionDelay;
		this.burnDuration = burnDuration;
		resetGas(0);
	}

	/**
	 * A new chamber of the same shape and settings, in the state of a new one, for {@code TorqueSource.ratingCopy}. With
	 * {@code unlimitedFuel} it burns as much of whatever fuel this one is given as it asks for, so the dynamometer sees what the
	 * chamber does with a full tank. The copy shares nothing that stepping changes.
	 */
	public Chamber copy(boolean unlimitedFuel) {
		Chamber copy = new Chamber(geometry, cycleDegrees, injectionAngle, sparkAngle, intakeFlow, exhaustFlow, maxFuelPerShot,
			ignitionDelay, burnDuration);
		FuelSupply from = fuelSupply;
		copy.fuelSupply = unlimitedFuel ? new FuelSupply() {
			@Override
			public double draw(double mb) {
				return from.fuel() == null ? 0 : mb;
			}

			@Override
			public @Nullable FuelSpec fuel() {
				return from.fuel();
			}
		} : from;
		copy.ignition = ignition;
		copy.rack = rack;
		copy.coldness = coldness;
		copy.intakePressure = intakePressure;
		copy.intakeTemperature = intakeTemperature;
		copy.exhaustPressure = exhaustPressure;
		copy.scavengePressure = scavengePressure;
		return copy;
	}

	// --- What the engine tells it ---

	/** Takes the fuel the engine gave the source (see {@link TorqueSource#setFuelFeed}); a feed that is not the engine's gives none. */
	public void setFuelFeed(FuelFeed feed) {
		fuelSupply = feed instanceof FuelSupply supply ? supply : FuelSupply.NONE;
	}

	/** Whether the chamber has a spark plug, firing at the spark angle with all the electricity it wants. Without one it is compression ignition. */
	public void setSparkPlug(boolean fitted) {
		ignition = fitted && !Double.isNaN(sparkAngle) ? IgnitionSource.UNLIMITED : IgnitionSource.NONE;
	}

	/** Share of a full shot the injector gives, 0 to 1. */
	public void setThrottle(double rack) {
		this.rack = SimMath.clamp(rack, 0, 1);
	}

	/** How cold the block is, 0 (warm) to 1, as {@link TorqueSource#setColdness} is told. */
	public void setColdness(double coldness) {
		this.coldness = coldness;
	}

	public double intakePressure() {
		return intakePressure;
	}

	/** Pressure of the air the intake draws on; an addon's {@link Breather} source forwards the engine's value here. */
	public void setIntakePressure(double pressure) {
		intakePressure = pressure;
	}

	public double intakeTemperature() {
		return intakeTemperature;
	}

	public void setIntakeTemperature(double temperature) {
		intakeTemperature = temperature;
	}

	/**
	 * The least pressure the intake pushes at, as the blower or crankcase pump of a two-stroke does: with both ports open at once a
	 * chamber is only scavenged (burnt gas swept out by fresh air) if the intake pushes harder than the exhaust holds. Boost from the
	 * engine still counts when it is higher. 1, which is none, by default.
	 */
	public void setScavengePressure(double pressure) {
		scavengePressure = Math.max(1, pressure);
	}

	public double exhaustPressure() {
		return exhaustPressure;
	}

	/** Pressure the exhaust blows down into: above 1 where a turbine holds it up. */
	public void setExhaustPressure(double pressure) {
		exhaustPressure = SimMath.clamp(pressure, 0, MAX_EXHAUST_BACK);
	}

	// --- Stepping ---

	/**
	 * Advances the chamber {@code delta} degrees (which must be positive and less than a cycle) taking {@code dt} seconds, from
	 * {@code cycleAngle}. Returns the p·dV work done on the crank, negative while the gas is being compressed. The gas is carried over
	 * from step to step, so steps must follow each other in order.
	 */
	public double step(double cycleAngle, double delta, double dt) {
		double before = current.fuelInjected;
		double from = SimMath.wrap(cycleAngle, cycleDegrees);
		double to = SimMath.wrap(from + delta, cycleDegrees);
		double v0 = geometry.volume(from);
		double v1 = geometry.volume(to);

		double p0 = charge.pressure(v0);
		charge.temperature *= StrictMath.pow(v0 / v1, CylinderModel.HEATING_EXPONENT);
		double p1 = charge.pressure(v1);
		double work = (0.5 * (p0 + p1) - 1) * (v1 - v0);

		double mid = SimMath.wrap(from + delta / 2, cycleDegrees);
		double freshBefore = charge.fresh * charge.moles;
		ports.exchangeIntake(charge, v1, intakeFlow * geometry.intakeOpening(mid), dt,
			Math.max(intakePressure, scavengePressure), intakeTemperature, combustion.evaporativeCooling());
		combustion.breathed(charge.fresh * charge.moles - freshBefore);
		ports.exchangeExhaust(charge, v1, exhaustFlow * geometry.exhaustOpening(mid), dt, exhaustPressure, current, last);

		if (SimMath.crosses(from, delta, injectionAngle, cycleDegrees))
			combustion.inject();
		if (!Double.isNaN(sparkAngle) && SimMath.crosses(from, delta, sparkAngle, cycleDegrees))
			combustion.spark();
		if (combustion.hasFuel())
			combustion.combust(dt);
		if (combustion.hasFuel() && !combustion.burning())
			current.compressionTemp = Math.max(current.compressionTemp, charge.temperature);
		current.peakPressure = Math.max(current.peakPressure, charge.pressure(v1));
		current.work += work;

		if (SimMath.crosses(from, delta, 0, cycleDegrees))
			finishCycle();
		stepFuel = Math.max(0, current.fuelInjected - before);
		return work;
	}

	private void finishCycle() {
		combustion.settle();
		CycleOutcome.settle(current);
		soiling.endCycle(current, ignition.installed(), combustion.burningFuel());
		last.copyFrom(current);
		current.reset();
		combustion.endCycle();
	}

	/** Empties the chamber to stale gas at ambient pressure, with the volume it has at {@code cycleAngle}; it must breathe before it can fire. */
	public void resetGas(double cycleAngle) {
		charge.moles = geometry.volume(SimMath.wrap(cycleAngle, cycleDegrees));
		charge.temperature = 1;
		charge.fresh = 0;
		ports.reset();
		combustion.reset();
	}

	// --- What the source reports back ---

	/** Fuel the last {@link #step} took in, mB: the source returns it from {@code fuelUsedLastStep}. */
	public double fuelUsedLastStep() {
		return stepFuel;
	}

	/** Closes a tick's accounting; call from the source's {@code endTick}. */
	public void endTick() {
		ports.endTick();
	}

	/** Heat the chamber put into its exhaust during the last whole tick: what the source returns from {@code exhaustHeatLastTick}. */
	public double exhaustHeatLastTick() {
		FuelSpec fuel = combustion.burningFuel();
		return ports.exhaustHeatLastTick() * (fuel == null ? 1 : fuel.exhaustFactor());
	}

	/** Whether the last cycle lit its charge: what {@code TorqueSource.fired} answers. */
	public boolean fired() {
		return last.result.fired();
	}

	/** What {@code TorqueSource.unburnedFraction} answers: the share of the last cycle's fuel that did not burn and was not still burning as it ended, negative if it took none. */
	public double unburnedFraction() {
		return last.fuelInjected <= 0 ? -1 : last.washedFraction();
	}

	/** The figures of the last whole cycle, for tests. */
	CycleStats lastCycle() {
		return last;
	}

	/** What the combustion code is told about this chamber, for tests. */
	CombustionInputs inputs() {
		return inputs;
	}

	/** Soot the exhaust carried out since the last call, mB of unburned fuel; empties the count. */
	public double takeSoot() {
		return soiling.takeSoot();
	}

	/**
	 * Work per 720 degrees of crank at full rack, in {@code TorqueSource.availableWork}'s terms: the last cycle's work, grown to what a full
	 * shot would have burned in the air it had, and scaled from this chamber's cycle to the engine's.
	 */
	public double availableWork() {
		double scale = 1;
		FuelSpec fuel = Combustion.usable(fuelSupply.fuel());
		if (last.result.fired() && fuel != null) {
			double airLimit = last.freshAirAtInjection / fuel.airPerMb();
			double fullShot = inputs.usualShot(fuel);
			scale = Math.max(1, Math.min(fullShot, airLimit) / last.fuelBurned);
		}
		return last.work * scale * SimMath.CYCLE / cycleDegrees;
	}

	/** What the combustion code asks of this chamber. */
	private final class Inputs implements CombustionInputs {

		@Override
		public FuelSupply fuelSupply() {
			return fuelSupply;
		}

		@Override
		public double usualShot(FuelSpec fuel) {
			return maxFuelPerShot * fuel.injectorFlow();
		}

		@Override
		public double injectorLimit(FuelSpec fuel) {
			return usualShot(fuel) * CylinderModel.INJECTOR_CAPACITY;
		}

		@Override
		public double rack() {
			return rack;
		}

		@Override
		public double metering() {
			return 1;
		}

		@Override
		public double fuelTrim() {
			return 1;
		}

		@Override
		public double governor() {
			return 1;
		}

		@Override
		public double governedFuel() {
			return 1;
		}

		@Override
		public double nitrousCharge() {
			return 1;
		}

		@Override
		public double airMatch() {
			return 0;
		}

		@Override
		public InjectorAssist assist() {
			return InjectorAssist.NONE;
		}

		@Override
		public double drawSealOil() {
			return 0;
		}

		@Override
		public FuelSpec sealFuel() {
			return null;
		}

		@Override
		public IgnitionSource ignition() {
			return ignition;
		}

		@Override
		public IgnitionCoil coil() {
			return IgnitionCoil.NONE;
		}

		@Override
		public FuelSupply pilotSupply() {
			return FuelSupply.NONE;
		}

		@Override
		public double lightingHeat() {
			return 1;
		}

		@Override
		public boolean ported() {
			return false;
		}

		@Override
		public boolean missesSpark(double share) {
			return false;
		}

		@Override
		public double ignitionDelay() {
			return ignitionDelay;
		}

		@Override
		public double burnDuration() {
			return burnDuration;
		}

		@Override
		public double intakePressure() {
			return intakePressure;
		}

		@Override
		public double coldness() {
			return coldness;
		}

		@Override
		public double hotness() {
			return 0;
		}

		@Override
		public Wear.State wear() {
			return Wear.NONE;
		}

		@Override
		public double ringSeal() {
			return 1;
		}

		@Override
		public double rotorEarlyLoss() {
			return 0;
		}

		@Override
		public double rotorBoostGain() {
			return 0;
		}

		@Override
		public void burned(double heat) {
			// The engine warms its block from the work and friction of its sources, not from a count of burnt heat
		}
	}
}
