package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The Plasma Injection System against the spark plug it replaces: faster, leaner, never fouled, and nothing else moved. */
class PlasmaIgnitionTest {

	@AfterEach
	void restore() {
		Balance.plugWear = 1;
	}

	private static List<CylinderModel> engine(int cylinders, FuelSpec fuel, IgnitionSource ignition) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		double step = 720d / cylinders;
		for (int i = 0; i < cylinders; i++) {
			double fire = i * step;
			CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(fuel);
			model.ignition = ignition;
			models.add(model);
		}
		return models;
	}

	private static EngineSimulation simulation(List<CylinderModel> models) {
		EngineSimulation sim = new EngineSimulation(models, models.size() * 0.35 + 1, (models.size() * 2 + 1) * 0.01);
		for (CylinderModel model : models)
			model.resetGas(0);
		return sim;
	}

	private static List<CylinderModel> run(FuelSpec fuel, IgnitionSource ignition, double metering, double rpm) {
		List<CylinderModel> models = engine(1, fuel, ignition);
		models.get(0).metering = metering;
		EngineSimulation sim = simulation(models);
		sim.restore(0, 0, 1);
		for (int t = 0; t < 600; t++)
			sim.tickDriven(EngineSimulation.rpmToOmega(rpm), 1);
		return models;
	}

	@Test
	void theNumbersAreTheApprovedOnes() {
		assertEquals(2, PlasmaIgnition.SPARKS);
		assertEquals(0.75, PlasmaIgnition.BURN);
		assertEquals(0.6, PlasmaIgnition.LEAN);
		assertEquals(0.3, PlasmaIgnition.leanLimit(0.5, true), 1e-15);
		assertTrue(PlasmaIgnition.BURN < IgnitionCoil.BURN && PlasmaIgnition.LEAN < IgnitionCoil.LEAN, "beats the coil");
		assertTrue(PlasmaIgnition.WEAR > 0 && PlasmaIgnition.WEAR < 1, "wears, more slowly");
	}

	@Test
	void aPlugIsExactlyWhatItWas() {
		for (double value : new double[] {0, 1e-9, 0.06, 0.5, 1e6}) {
			assertEquals(Double.doubleToLongBits(value), Double.doubleToLongBits(PlasmaIgnition.burn(value, false)));
			assertEquals(Double.doubleToLongBits(value), Double.doubleToLongBits(PlasmaIgnition.leanLimit(value, false)));
		}
		assertEquals(0.06 * PlasmaIgnition.BURN, PlasmaIgnition.burn(0.06, true), 1e-15);
		assertTrue(!IgnitionSource.NONE.plasma() && !IgnitionSource.UNLIMITED.plasma());
		assertTrue(IgnitionSource.UNLIMITED_PLASMA.plasma() && IgnitionSource.UNLIMITED_PLASMA.installed()
			&& IgnitionSource.UNLIMITED_PLASMA.powered() && IgnitionSource.UNLIMITED_PLASMA.spark());
	}

	@Test
	void itLightsAMixtureTooLeanForAPlug() {
		// Between the plasma limit (0.3) and the plug's (0.5)
		CycleStats plug = run(FuelSpec.GASOLINE, IgnitionSource.UNLIMITED, 0.65, 64).get(0).lastCycle();
		CycleStats plasma = run(FuelSpec.GASOLINE, IgnitionSource.UNLIMITED_PLASMA, 0.65, 64).get(0).lastCycle();
		assertTrue(plug.equivalence > 0.3 && plug.equivalence < 0.5, "the mixture under test: " + plug.equivalence);
		assertEquals(0, plug.fuelBurned, 1e-9);
		assertTrue(plasma.fuelBurned > 0, "plasma lights it");
	}

	@Test
	void itBurnsFasterSoItMakesMoreTorqueAtSpeed() {
		double[] plug = Dynamometer.torqueCurve(simulation(engine(4, FuelSpec.GASOLINE, IgnitionSource.UNLIMITED)));
		double[] plasma = Dynamometer.torqueCurve(simulation(engine(4, FuelSpec.GASOLINE, IgnitionSource.UNLIMITED_PLASMA)));
		assertEquals(plug.length, plasma.length);
		assertTrue(plasma[plasma.length - 1] > plug[plug.length - 1], "more torque at the top speed");
	}

	@Test
	void theDynoRatesAPlasmaEngineAsOne() {
		List<CylinderModel> models = engine(4, FuelSpec.GASOLINE, IgnitionSource.UNLIMITED_PLASMA);
		double[] rated = Dynamometer.torqueCurve(simulation(models));
		double[] plug = Dynamometer.torqueCurve(simulation(engine(4, FuelSpec.GASOLINE, IgnitionSource.UNLIMITED)));
		boolean differs = false;
		for (int i = 0; i < rated.length; i++)
			differs |= Double.doubleToLongBits(rated[i]) != Double.doubleToLongBits(plug[i]);
		assertTrue(differs, "the copy the dyno runs keeps the plasma ignition");
	}

	@Test
	void itNeverFoulsAndShedsAPlugsSoot() {
		List<CylinderModel> models = run(FuelSpec.GASOLINE, IgnitionSource.UNLIMITED, 1.8, 64);
		CylinderModel model = models.get(0);
		assertTrue(model.fouling() > 0, "a flooded plug soots");
		model.ignition = IgnitionSource.UNLIMITED_PLASMA;
		EngineSimulation sim = simulation(models);
		sim.restore(0, 0, 1);
		for (int t = 0; t < 600; t++)
			sim.tickDriven(EngineSimulation.rpmToOmega(64), 1);
		assertEquals(0, model.fouling(), 0);
		assertEquals(0, run(FuelSpec.GASOLINE, IgnitionSource.UNLIMITED_PLASMA, 1.8, 64).get(0).fouling(), 0);
	}

	@Test
	void itWearsAsAPlugWithNoSootOrCoilAndMoreSlowly() {
		double plug = PlugWear.wear(120, false, 0, 60);
		assertTrue(plug > 0);
		assertEquals(plug * PlasmaIgnition.WEAR, PlugWear.plasmaWear(120, 60), 1e-15);
		Balance.plugWear = 0;
		assertEquals(0, PlugWear.plasmaWear(120, 60), 0);
	}
}
