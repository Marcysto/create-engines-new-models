package example.opposed;

import java.util.List;

import com.createengines.engine.sim.AbstractTorqueSource;
import com.createengines.engine.sim.Chamber;
import com.createengines.engine.sim.FuelFeed;
import com.createengines.engine.sim.StatusLine;
import com.createengines.engine.sim.TorqueSource;

import net.minecraft.core.BlockPos;

/**
 * One opposed-piston two-stroke diesel cylinder: two pistons in one bore, each on a crankshaft of its own, and no head. The pistons
 * meet in the middle (inner dead centre) once a turn, where the injected diesel lights from the heat of compression; near the outer
 * ends they uncover ports in the bore, which let the burnt gas out and fresh air in. So it fires every turn, where a four-stroke
 * cylinder fires every other one.
 *
 * <p>The source supplies only what is its own, the shape of the bore: the volume the two pistons leave between them, and when they
 * uncover the ports. The gas, the injection, the lighting by compression, the burn, the cold start and the fuel data all come from
 * {@link Chamber} (API 1.5), and the diesel from the {@link FuelFeed} the engine gives it (the tank of the block the provider named
 * with {@code fuelAt}), so it burns any fuel in the mod's fuel data map that compression can light.
 *
 * <p>Plain Java, so it could be tested without a game. {@link #advance} allocates nothing.
 */
public class OpposedPistonSource extends AbstractTorqueSource {

	/** Clearance between the pistons at inner dead centre, as a share of the swept volume (compression 15). */
	private static final double CLEARANCE = 1 / 14d;
	/** The ports are uncovered this many degrees either side of outer dead centre. */
	private static final double PORTS_OPEN = 60;
	/** The exhaust ports are cut a little higher than the intake ones, so the burnt gas leaves first. */
	private static final double EXHAUST_EXTRA = 5;
	/** Injection starts this many degrees before inner dead centre. */
	private static final double INJECTION_ADVANCE = 8;

	/**
	 * The bore over one turn, with the cycle starting and ending at outer dead centre (0 and 360), where the ports are open: so the cycle
	 * never ends in the middle of a burn. Two pistons in one bore are just one volume: the sum of the room both leave.
	 */
	private static final Chamber.Geometry BORE = new Chamber.Geometry() {
		@Override
		public double volume(double angle) {
			return CLEARANCE + (1 + Math.cos(Math.toRadians(angle))) / 2;
		}

		@Override
		public double intakeOpening(double angle) {
			return angle < PORTS_OPEN || angle > 360 - PORTS_OPEN ? 1 : 0;
		}

		@Override
		public double exhaustOpening(double angle) {
			return angle < PORTS_OPEN + EXHAUST_EXTRA || angle > 360 - PORTS_OPEN - EXHAUST_EXTRA ? 1 : 0;
		}
	};

	private final OpposedControl control;
	private final BlockPos cylinder;
	/** Degrees of crank angle this cylinder runs ahead of the engine's, so several cylinders share the turn out. */
	private final double phase;
	private final Chamber chamber;

	public OpposedPistonSource(OpposedControl control, BlockPos cylinder, double phase) {
		this(control, cylinder, phase, newChamber());
	}

	private OpposedPistonSource(OpposedControl control, BlockPos cylinder, double phase, Chamber chamber) {
		// Two pistons and rods: about twice the weight and drag of one crude cylinder
		super(0.4, 0.14, 0.012);
		this.control = control;
		this.cylinder = cylinder;
		this.phase = phase;
		this.chamber = chamber;
	}

	/** Breathing and burning at the figures of the mod's crude cylinder, with the blower a two-stroke needs to sweep its bore out. */
	private static Chamber newChamber() {
		Chamber chamber = new Chamber(BORE, 360, 180 - INJECTION_ADVANCE, Double.NaN, 25, 25, 0.5, 0.016, 0.047);
		chamber.setScavengePressure(1.3);
		return chamber;
	}

	/** The block whose tank this cylinder burns from, for the provider's {@code fuelAt}. */
	public BlockPos cylinder() {
		return cylinder;
	}

	@Override
	public void setFuelFeed(FuelFeed feed) {
		super.setFuelFeed(feed);
		chamber.setFuelFeed(feed);
	}

	@Override
	public double advance(double angle, double rotaryAngle, int direction, double delta, double dt) {
		chamber.setThrottle(control.throttle());
		chamber.setColdness(coldness());
		chamber.setIntakeTemperature(airTemperature());
		// Inner dead centre is where the engine's angle plus this cylinder's phase comes round to 0; the chamber's cycle starts half a turn before it
		return chamber.step((angle + phase + 180) % 360, delta, dt);
	}

	@Override
	public double fuelUsedLastStep() {
		return chamber.fuelUsedLastStep();
	}

	@Override
	public void endTick() {
		chamber.endTick();
	}

	@Override
	public double exhaustHeatLastTick() {
		return chamber.exhaustHeatLastTick();
	}

	/** All it takes in burns. Negative while it takes nothing in, so it counts neither for nor against the oil. */
	@Override
	public double unburnedFraction() {
		return chamber.unburnedFraction();
	}

	@Override
	public boolean fired() {
		return chamber.fired();
	}

	@Override
	public double availableWork() {
		return chamber.availableWork();
	}

	/**
	 * What the engine's dynamometer measures, and so what this cylinder adds to the stress capacity (API 1.4): the same chamber with its
	 * injectors wide open and as much of the same fuel as it asks for. Nothing while the tank is dry.
	 */
	@Override
	public TorqueSource ratingCopy() {
		if (fuelFeed().fuelId() == null)
			return null;
		OpposedPistonSource copy = new OpposedPistonSource(control, cylinder, phase, chamber.copy(true));
		copy.setColdness(coldness());
		copy.setIntake(airPressure(), airTemperature());
		return copy;
	}

	/** The rating only depends on whether there is anything to burn, so the engine measures again when that changes. */
	@Override
	public Object ratingState() {
		return fuelFeed().fuelId() != null;
	}

	@Override
	public List<StatusLine> status() {
		return List.of(control.stored() > 0
			? StatusLine.of("opposed_addon.fuel", StatusLine.Tone.NOTE, String.valueOf(control.stored()))
			: StatusLine.of("opposed_addon.dry", StatusLine.Tone.BAD));
	}
}
