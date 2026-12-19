package com.createengines.engine;

import java.util.List;

import com.createengines.engine.sim.Camshaft;
import com.createengines.engine.sim.CylinderModel;
import com.createengines.engine.sim.EngineSimulation;
import com.createengines.engine.sim.Supercharger;
import com.createengines.engine.sim.Turbocharger;

/**
 * What an engine's torque curve depends on, as a list to compare with the last one: while it is the same the curve still
 * stands. Figures that drift go in as steps, coarse enough that a drifting engine is not rated again all the time and fine
 * enough that the curve is never a whole rating margin out. Pure Java, so that leaving one out is caught by a unit test.
 */
final class RatingKey {

	private RatingKey() {
	}

	/** Adds everything of the simulation's own. What packs and addons drive the crank with is for the caller to add. */
	static void add(List<Object> key, EngineSimulation sim) {
		key.add(step(sim.lubrication()
			.effective(), 5));
		key.add(step(sim.lubrication()
			.condition(), 8));
		key.add(step(sim.thermal()
			.cold(), 4));
		key.add(step(sim.thermal()
			.cool(), 4));
		key.add(step(sim.thermal()
			.hotness(), 8));
		// The air where the engine is: a craft climbs out of it, and the biome's can be switched on under a running engine
		key.add(step(sim.ambientDensity(), 20));
		key.add(step(sim.airTemperature(), 20));
		for (CylinderModel model : sim.cylinders()) {
			key.add(model.fuelSupply.fuel());
			key.add(model.pilotSupply.fuel());
			key.add(step(model.metering, 20));
			key.add(step(model.intakeFactor, 20));
			key.add(step(model.exhaustFactor, 20));
			key.add(step(model.intakeLowSpeedLoss, 1000));
			key.add(step(model.exhaustLowSpeedLoss, 1000));
			key.add(step(model.fuelTrim, 20));
			key.add(step(model.airMatch, 20));
			key.add(model.ignition.installed() && model.ignition.powered());
			key.add(model.ignition.plasma());
			key.add(model.assist.installed() && model.assist.powered());
			key.add(model.coil.installed() && model.coil.powered());
			key.add(step(model.wear.seal(), 20));
			key.add(step(model.wear.drag(), 10));
			key.add(step(model.wear.misfire(), 20));
			Camshaft camshaft = model.camshaft();
			key.add(camshaft != null && camshaft.isPhaseLocked());
		}
		for (Turbocharger turbo : sim.turbos()) {
			key.add(step(turbo.limit, 20));
			key.add(step(turbo.output, 20));
		}
		for (Supercharger blower : sim.superchargers()) {
			key.add(step(blower.limit, 20));
			key.add(step(blower.driveRatio, 4));
			key.add(blower.variableDrive);
		}
		key.add(sim.intercoolers()
			.size());
		key.add(sim.direction());
	}

	/**
	 * What the engine's as-new curve ({@code Dynamometer.Measurement} with {@code asNew}) depends on: the build alone. Wear,
	 * heat, oil, the air and whether a bank has charge are left out, since the as-new curve does not read them.
	 */
	static void addBuild(List<Object> key, EngineSimulation sim) {
		for (CylinderModel model : sim.cylinders()) {
			key.add(model.fuelSupply.fuel());
			key.add(model.pilotSupply.fuel());
			key.add(step(model.metering, 20));
			key.add(step(model.intakeFactor, 20));
			key.add(step(model.exhaustFactor, 20));
			key.add(step(model.intakeLowSpeedLoss, 1000));
			key.add(step(model.exhaustLowSpeedLoss, 1000));
			key.add(step(model.fuelTrim, 20));
			key.add(step(model.airMatch, 20));
			key.add(model.ignition.installed());
			key.add(model.ignition.plasma());
			key.add(model.assist.installed());
			key.add(model.coil.installed());
			// The gasket and rod the cylinder holds, as new
			key.add(step(model.wear.asNew()
				.seal(), 1000));
			key.add(step(model.wear.asNew()
				.viscous(), 1000));
			key.add(step(model.wear.asNew()
				.mass(), 1000));
			Camshaft camshaft = model.camshaft();
			key.add(camshaft != null && camshaft.isPhaseLocked());
		}
		for (Turbocharger turbo : sim.turbos())
			key.add(step(turbo.limit, 20));
		for (Supercharger blower : sim.superchargers()) {
			key.add(step(blower.limit, 20));
			key.add(step(blower.driveRatio, 4));
			key.add(blower.variableDrive);
		}
		key.add(sim.intercoolers()
			.size());
		key.add(sim.direction());
	}

	private static int step(double value, int perUnit) {
		return (int) Math.round(value * perUnit);
	}
}
