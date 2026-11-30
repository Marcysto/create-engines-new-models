package example.opposed;

import java.util.List;

import com.createengines.engine.sim.AbstractTorqueSource;
import com.createengines.engine.sim.StatusLine;
import com.createengines.engine.sim.TorqueSource;

/**
 * One opposed-piston two-stroke diesel cylinder: two pistons in one bore, each on a crankshaft of its own, and no head. The pistons
 * meet in the middle (inner dead centre) once a turn, where the injected diesel lights from the heat of compression; near the outer
 * ends they uncover ports in the bore, which let the burnt gas out and fresh air in. So it fires every turn, where a four-stroke
 * cylinder fires every other one.
 *
 * <p>The gas is the usual textbook model, enough to be an engine rather than a motor: adiabatic compression and expansion of what
 * the ports shut in, and the fuel's heat added over a short burn after inner dead centre. Pressure is in atmospheres and volume in
 * the mod's cylinder units, so the work comes out in the simulation's own units.
 *
 * <p>Plain Java, so it could be tested without a game. {@link #advance} allocates nothing and reads nothing but its own
 * {@link OpposedFuel}.
 */
public class OpposedPistonSource extends AbstractTorqueSource {

	private static final double GAMMA = 1.35;
	/** Swept volume of the two pistons together, and what is left between them at inner dead centre (compression 15). */
	private static final double SWEPT = 1;
	private static final double CLEARANCE = SWEPT / 14;
	/** The ports are uncovered from this many degrees after inner dead centre until this many before the next. */
	private static final double PORTS_OPEN = 120;
	private static final double BURN_DEGREES = 40;
	/** mB of diesel a full shot gives for each unit of air shut in, and the heat each mB releases. */
	private static final double FUEL_PER_AIR = 1d / 45;
	private static final double HEAT_PER_MB = 450;
	/** Share of the burn's heat that leaves by the exhaust ports, in the units of the engine's thermal model. */
	private static final double EXHAUST_SHARE = 0.08;
	/** Share of the burn a stone cold block loses. */
	private static final double COLD_LOSS = 0.2;

	private final OpposedFuel fuel;
	/** Degrees of crank angle this cylinder runs ahead of the engine's, so several cylinders share the turn out. */
	private final double phase;
	private double pressure = 1;
	private double stepFuel;
	/** Heat still to be released from the shot now burning, and the shot's full heat. */
	private double heatPending;
	private double heatShot;
	private double heatThisTick;
	private double heatLastTick;
	private boolean lit;
	private boolean everInjected;

	public OpposedPistonSource(OpposedFuel fuel, double phase) {
		// Two pistons and rods: about twice the weight and drag of one crude cylinder
		super(0.4, 0.14, 0.012);
		this.fuel = fuel;
		this.phase = phase;
	}

	/** Volume between the two pistons, {@code at} degrees after inner dead centre. */
	private static double volume(double at) {
		return CLEARANCE + SWEPT * (1 - Math.cos(Math.toRadians(at))) / 2;
	}

	private static boolean open(double at) {
		return at >= PORTS_OPEN && at < 360 - PORTS_OPEN;
	}

	@Override
	public double advance(double angle, double rotaryAngle, int direction, double delta, double dt) {
		stepFuel = 0;
		double from = (angle + phase) % 360;
		double to = from + delta;
		double v0 = volume(from);
		double v1 = volume(to);
		double work;
		if (open(to % 360)) {
			// The ports are uncovered: the cylinder is full of whatever the intake gives
			pressure = airPressure();
			heatPending = 0;
			work = (pressure - 1) * (v1 - v0);
		} else {
			double after = pressure * Math.pow(v0 / v1, GAMMA);
			// The exact work of the adiabatic step, less what the air behind the pistons gives back
			work = (pressure * v0 - after * v1) / (GAMMA - 1) - (v1 - v0);
			pressure = after;
		}
		// Inner dead centre is passed within this step
		if (to >= 360)
			inject();
		if (heatPending > 0) {
			double heat = Math.min(heatPending, heatShot * delta / BURN_DEGREES);
			heatPending -= heat;
			pressure += (GAMMA - 1) * heat / v1;
			heatThisTick += heat * EXHAUST_SHARE;
		}
		return work;
	}

	/** Air shut in the bore when the ports close. */
	private double trappedAir() {
		return airPressure() / airTemperature() * volume(360 - PORTS_OPEN);
	}

	private void inject() {
		everInjected = true;
		stepFuel = fuel.draw(trappedAir() * FUEL_PER_AIR * fuel.throttle());
		lit = stepFuel > 0;
		heatShot = stepFuel * HEAT_PER_MB * (1 - COLD_LOSS * coldness());
		heatPending = heatShot;
	}

	@Override
	public double fuelUsedLastStep() {
		return stepFuel;
	}

	@Override
	public void endTick() {
		heatLastTick = heatThisTick;
		heatThisTick = 0;
	}

	@Override
	public double exhaustHeatLastTick() {
		return heatLastTick;
	}

	/** All it takes in burns. Negative while it takes nothing in, so it counts neither for nor against the oil. */
	@Override
	public double unburnedFraction() {
		return lit ? 0 : -1;
	}

	/** True only when its last shot lit, which is what makes the engine count as running by itself. */
	@Override
	public boolean fired() {
		return everInjected && lit;
	}

	/**
	 * The work of two full shots, one a turn over the 720 degrees: each shot's heat times what the expansion from inner dead centre
	 * to the ports opening gets out of it.
	 */
	@Override
	public double availableWork() {
		if (fuel.amount() <= 0)
			return 0;
		double efficiency = 1 - Math.pow(CLEARANCE / volume(PORTS_OPEN), GAMMA - 1);
		return 2 * trappedAir() * FUEL_PER_AIR * HEAT_PER_MB * efficiency;
	}

	/**
	 * What the engine's dynamometer measures, and so what this cylinder adds to the stress capacity (API 1.4): the same cylinder
	 * with a tank of its own, full, and its injectors wide open. Nothing while the tank is dry.
	 */
	@Override
	public TorqueSource ratingCopy() {
		if (fuel.amount() <= 0)
			return null;
		OpposedFuel full = new OpposedFuel();
		full.setAmount(OpposedFuel.CAPACITY);
		OpposedPistonSource copy = new OpposedPistonSource(full, phase);
		copy.setIntake(airPressure(), airTemperature());
		copy.setColdness(coldness());
		return copy;
	}

	/** The rating only depends on whether there is anything to burn, so the engine measures again when that changes. */
	@Override
	public Object ratingState() {
		return fuel.amount() > 0;
	}

	@Override
	public List<StatusLine> status() {
		return List.of(fuel.amount() > 0
			? StatusLine.of("opposed_addon.fuel", StatusLine.Tone.NOTE, String.valueOf((int) Math.ceil(fuel.amount())))
			: StatusLine.of("opposed_addon.dry", StatusLine.Tone.BAD));
	}
}
