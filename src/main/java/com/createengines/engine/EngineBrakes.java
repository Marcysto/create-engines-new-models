package com.createengines.engine;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.createengines.content.camshaft.CompressionBrakeBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.exhaust.ExhaustBrakeBlockEntity;
import com.createengines.engine.sim.BrakeLoad;
import com.createengines.engine.sim.CompressionBrake;
import com.createengines.engine.sim.CylinderModel;
import com.createengines.engine.sim.ExhaustBrake;
import com.createengines.engine.topology.EngineLayout.Cylinder;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The engine's brakes: the compression brakes on its cam lines, the exhaust brakes in its exhaust lines, and the load a
 * braking engine puts on a network that something else is turning. Part of {@link EngineController}.
 * <p>
 * A compression brake acts on the pistons of its cam line, and only with that line's fuel cut. An exhaust brake acts on
 * the rotors that breathe out through its line, cutting their fuel itself. Either way the cylinders' own gas does the
 * braking, which shortens the engine's coast-down. While another source drives the crank, the torque the cylinders take is
 * also charged to the network as stress, never more than it has to spare; the engine offers no capacity of its own then.
 * An engine turning its own network is never charged: it would overstress itself and stop dead.
 */
final class EngineBrakes {

	/** The least ticks between two rises of the load. A fall is sent at once, so that the network is never held over. */
	private static final int LOAD_INTERVAL = 5;
	/** The least rise worth sending, as a share of the load last sent. */
	private static final float LOAD_DEADBAND = 0.03f;
	private static final float[] NO_CHOKES = new float[0];

	private final EngineController engine;
	/** The redstone at the compression brakes of each cam line, read with the fuel racks. */
	final int[] lineSignal;
	/** Whether each cam line has a compression brake on it. */
	final boolean[] lineBraked;
	/** The redstone at the exhaust brakes of each port network. */
	private final int[] portSignal;
	/** Whether any exhaust brake is in any of the engine's lines: with none, no rotor is touched. */
	private final boolean exhaustBrakes;
	private boolean driven;
	/** The load last put on the network, SU, and ticks since it rose; sent afresh on an engine's first tick. */
	private int sinceRise = LOAD_INTERVAL;
	private boolean sent;

	EngineBrakes(EngineController engine) {
		this.engine = engine;
		lineSignal = new int[engine.layout.camLines()
			.size()];
		lineBraked = new boolean[lineSignal.length];
		portSignal = new int[engine.layout.ports()
			.size()];
		boolean any = false;
		for (int port = 0; port < portSignal.length; port++)
			any |= !engine.layout.ports()
				.get(port)
				.exhaustBrakes()
				.isEmpty();
		exhaustBrakes = any;
	}

	/** Whether redstone on an exhaust brake has cut this rotor chamber's fuel. */
	boolean cuts(Cylinder cylinder) {
		int port = cylinder.exhaust();
		return cylinder.rotary() && port >= 0 && port < portSignal.length && portSignal[port] > 0;
	}

	/** Puts what the brakes are asked onto the cylinders. Read every tick, after the fuel racks. */
	void read(Level level) {
		for (int port = 0; exhaustBrakes && port < portSignal.length; port++) {
			List<BlockPos> valves = engine.layout.ports()
				.get(port)
				.exhaustBrakes();
			int signal = 0;
			for (int i = 0; i < valves.size(); i++)
				if (level.isLoaded(valves.get(i)))
					signal = Math.max(signal, Signals.bestNeighbourIgnoring(level, valves.get(i), EngineInputs.SENSOR_OUTPUT));
			engine.inputs.moved(signal != portSignal[port]);
			portSignal[port] = signal;
		}
		for (int i = 0; i < engine.models.size(); i++) {
			CylinderModel model = engine.models.get(i);
			if (model == null)
				continue;
			Cylinder cylinder = engine.layout.cylinders()
				.get(i);
			if (!cylinder.rotary()) {
				int line = cylinder.camLine();
				model.brake = line < 0 ? 0 : CompressionBrake.strength(lineSignal[line], engine.racks[line] <= 0);
			} else if (exhaustBrakes) {
				// Nothing else works a rotor's rack, so it is opened again here when the valve is let go
				int port = cylinder.exhaust();
				int signal = port < 0 ? 0 : portSignal[port];
				model.rack = signal > 0 ? 0 : 1;
				model.choke = ExhaustBrake.strength(signal);
			}
		}
	}

	/**
	 * Works out, before the tick, whether something else is turning a crank this engine is braking. The caller then holds
	 * the engine at the network's speed, as it does for any other drive.
	 */
	void checkDrive(float crankSpeed) {
		boolean braking = false;
		for (int i = 0; !braking && i < engine.models.size(); i++) {
			CylinderModel model = engine.models.get(i);
			braking = model != null && (model.brake > 0 || model.choke > 0);
		}
		driven = braking && crankSpeed != 0 && engine.primary.hasSource() && somethingElseDrives();
	}

	/**
	 * Anything on the network that turns it by its own power: a source that is no engine and has capacity to give, or
	 * another engine that is firing. An engine that is itself coasting or braking drives nothing, or two of them would
	 * each take the other for a drive.
	 */
	private boolean somethingElseDrives() {
		if (!engine.primary.hasNetwork())
			return false;
		KineticNetwork network = engine.primary.getOrCreateNetwork();
		for (Map.Entry<KineticBlockEntity, Float> source : network.sources.entrySet()) {
			KineticBlockEntity from = source.getKey();
			if (from == engine.primary || from.getGeneratedSpeed() == 0)
				continue;
			if (from instanceof CrankshaftBlockEntity crank) {
				EngineController other = crank.controller();
				if (other != null && other != engine && other.readouts.state() == EngineState.RUNNING)
					return true;
			} else if (source.getValue() > 0)
				return true;
		}
		return false;
	}

	/** How hard the compression brakes are on across the engine's pistons, 0 to 1, for its sound. */
	float compression() {
		float sum = 0;
		int pistons = 0;
		for (int i = 0; i < engine.models.size(); i++) {
			CylinderModel model = engine.models.get(i);
			if (model != null && !engine.layout.cylinders()
				.get(i)
				.rotary()) {
				sum += (float) model.brake;
				pistons++;
			}
		}
		return pistons == 0 ? 0 : sum / pistons;
	}

	/**
	 * How far shut the exhaust brakes hold each exhaust outlet, 0 to 1, for its sound: empty for an engine with none.
	 *
	 * @param outletOf for each cylinder, its outlet
	 */
	float[] chokes(int[] outletOf, int outlets) {
		if (!exhaustBrakes)
			return NO_CHOKES;
		float[] chokes = new float[engine.layout.cylinders()
			.size()];
		for (int i = 0; i < chokes.length; i++) {
			CylinderModel model = i < engine.models.size() ? engine.models.get(i) : null;
			chokes[i] = model == null || engine.layout.cylinders()
				.get(i)
				.exhaust() < 0 ? Float.NaN : (float) model.choke;
		}
		return EngineSound.perOutlet(outletOf, chokes, outlets);
	}

	/** Whether something else is turning the braking engine this tick. */
	boolean driven() {
		return driven;
	}

	/** The stress the brake is putting on the network now, SU. */
	float stress() {
		return engine.primary.brakeImpact() * Math.abs(engine.primary.getTheoreticalSpeed());
	}

	/** Charges the network and tells the brake blocks. Called after the capacity is published, which a drive takes to nothing. */
	void apply(Level level, double torqueScale) {
		float speed = Math.abs(engine.primary.getTheoreticalSpeed());
		float impact = 0;
		if (driven) {
			double spare = engine.primary.networkCapacity() - (engine.primary.networkStress() - stress());
			impact = (float) BrakeLoad.impact(BrakeLoad.torque(engine.sim.cylinders()), torqueScale, spare, speed);
		}
		float now = engine.primary.brakeImpact();
		sinceRise++;
		boolean falls = impact < now * (1 - 0.001f) || impact == 0 && now != 0;
		boolean rises = impact > now * (1 + LOAD_DEADBAND) && sinceRise >= LOAD_INTERVAL;
		// The first tick sends whatever there is: a crank loaded from a save may still carry the load it had
		if (!sent || falls || rises) {
			sent = true;
			if (rises)
				sinceRise = 0;
			engine.primary.publishBrake(impact);
		}
		report(level, true);
	}

	/** Takes the load off, for an engine that is split or broken and simulates nothing. */
	void release(Level level) {
		driven = false;
		Arrays.fill(portSignal, 0);
		engine.primary.publishBrake(0);
		report(level, false);
	}

	private void report(Level level, boolean working) {
		float taken = stress();
		for (int line = 0; line < lineSignal.length; line++) {
			if (!lineBraked[line])
				continue;
			boolean cut = engine.racks[line] <= 0;
			float strength = working ? (float) CompressionBrake.strength(lineSignal[line], cut) : 0;
			List<BlockPos> segments = engine.layout.camLines()
				.get(line)
				.segments();
			for (int i = 0; i < segments.size(); i++)
				if (LoadedBlocks.blockEntity(level, segments.get(i)) instanceof CompressionBrakeBlockEntity brake)
					brake.report(lineSignal[line], strength, cut, strength > 0 ? taken : 0);
		}
		for (int port = 0; exhaustBrakes && port < portSignal.length; port++) {
			List<BlockPos> valves = engine.layout.ports()
				.get(port)
				.exhaustBrakes();
			if (valves.isEmpty())
				continue;
			int rotors = 0;
			for (Cylinder cylinder : engine.layout.cylinders())
				if (cylinder.rotary() && cylinder.chamber() == 0 && cylinder.exhaust() == port)
					rotors++;
			for (int i = 0; i < valves.size(); i++)
				if (LoadedBlocks.blockEntity(level, valves.get(i)) instanceof ExhaustBrakeBlockEntity valve)
					valve.report(engine.layout.primary(), portSignal[port], rotors, portSignal[port] > 0 && rotors > 0 ? taken : 0);
		}
	}
}
