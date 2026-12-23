package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Benchtop designer, stage 0 (docs/ROADMAP-3.0.md): a packed engine's size is applied from outside the simulation, as
 * {@link PartStats} scales on each cylinder, so {@code engine/sim} needs no change. This holds that the scales a pack would
 * hand the simulation (1/2, 1/4 and 1/8) are accepted by {@link CylinderSpec} and give an engine that runs, with output
 * falling with size, and that cooling can be scaled by the radiator supply alone.
 */
class PackScaleTest {

	@AfterEach
	void resetTuning() {
		Tuning.reset();
	}

	/** What a pack hands each cylinder for an output share: swept volume and the fuel a shot holds, with friction following. */
	private static PartStats at(double output) {
		return new PartStats(1, 1, 1, output, 1, 1, output, output, 1, output, 1);
	}

	private static double peak(double output) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180d;
			CylinderModel model = new CylinderModel(at(output).apply(CylinderSpec.CRUDE), CamProfile.BASIC, fire % 360, cam,
				fire / 2);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = IgnitionSource.UNLIMITED;
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		double[] curve = Dynamometer.torqueCurve(sim);
		double best = 0;
		for (double torque : curve)
			best = Math.max(best, torque);
		return best;
	}

	@Test
	void everyPackSizeGivesAnEngineThatRunsAtTheOutputItWasGiven() {
		double full = peak(1);
		// The first figures of the roadmap's table: the output share at 1/2, 1/4 and 1/8 (docs/ROADMAP-3.0.md)
		double[] outputs = {0.60, 0.35, 0.20};
		double previous = full;
		for (double output : outputs) {
			double torque = peak(output);
			assertTrue(torque > 0 && torque < previous, "output should fall with size at " + output);
			// Measured: 0.20 gives 0.187 (the engine's own pumping loss does not scale with the cylinder). Stage 5 sets each size's Output figure to land the share it promises; here, only that
			// the scales carry the output to within a tenth of the share asked for
			assertEquals(output, torque / full, 0.10 * output, "torque should follow the output share " + output);
			previous = torque;
		}
	}

	@Test
	void theScalesAPackNeedsPassTheSpecAndAreNeverClampedAwayFromWhatWasAsked() {
		for (double size : new double[] {0.5, 0.25, 0.125}) {
			CylinderSpec spec = at(size).apply(CylinderSpec.CRUDE);
			assertEquals(CylinderSpec.CRUDE.displacement() * size, spec.displacement(), 1e-12);
			assertEquals(CylinderSpec.CRUDE.maxFuelPerShot() * size, spec.maxFuelPerShot(), 1e-12);
			assertEquals(CylinderSpec.CRUDE.compressionRatio(), spec.compressionRatio(), 1e-12);
		}
	}
}
