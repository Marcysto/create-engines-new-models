package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Piston and rotary engines with a MAF sensor across the speeds a raised {@code maxRotationSpeed} allows, under boost, on
 * every built-in fuel and with the oil settings across their ranges. Where {@link ConfigMatrixTest} fuzzes, these engines
 * are sound ones, so their oil can be held to what a player would see.
 */
class EngineSpeedMatrixTest {

	private static final double[] SPEEDS = {8, 32, 64, 128, 256, 512, 1000, 1500, 2000, 3000, 4000, 6000, 8000, 10_000, 16_000, 32_000};
	private static final double[] BOOSTS = {1, 1.5, 2, 3, 4};
	private static final List<FuelSpec> FUELS = List.of(FuelSpec.PLANT_OIL, FuelSpec.DIESEL, FuelSpec.BIODIESEL, FuelSpec.GASOLINE,
		FuelSpec.ETHANOL, FuelSpec.KEROSENE, FuelSpec.METHANOL, FuelSpec.NAPHTHA);

	/** An engine layout: rotors of three chambers each, or piston cylinders, with or without the precision parts. */
	private record Layout(boolean rotary, int count, boolean precision) {
	}

	private static final List<Layout> LAYOUTS = List.of(new Layout(false, 1, false), new Layout(false, 4, false),
		new Layout(false, 4, true), new Layout(false, 8, true), new Layout(true, 1, false), new Layout(true, 2, false),
		new Layout(true, 2, true));

	@AfterEach
	void restore() {
		Tuning.reset();
		Balance.reset();
	}

	private static EngineSimulation engine(Layout layout, FuelSpec fuel, double boost) {
		List<CylinderModel> models = new ArrayList<>();
		Camshaft cam = new Camshaft();
		for (int i = 0; i < layout.count; i++)
			if (layout.rotary)
				for (int chamber = 0; chamber < 3; chamber++)
					models.add(CylinderModel.rotary(CylinderSpec.buildRotary(layout.precision), CamProfile.ROTARY,
						i * 360d / layout.count, chamber));
			else {
				double fire = i * 720d / layout.count;
				models.add(new CylinderModel(
					CylinderSpec.build(layout.precision, layout.precision, layout.precision, layout.precision), CamProfile.BASIC,
					fire % 360, cam, fire / 2));
			}
		for (CylinderModel model : models) {
			model.fuelSupply = MixtureTest.unlimited(fuel);
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = IgnitionSource.UNLIMITED;
			model.setIntakePressure(boost);
		}
		EngineSimulation engine = new EngineSimulation(models, 1 + models.size() * 0.35, 0.05);
		for (CylinderModel model : models)
			model.resetGas(model.pistonAngle(0, 1));
		return engine;
	}

	private static void drive(EngineSimulation engine, double rpm, int direction, int ticks, String where) {
		for (int tick = 0; tick < ticks; tick++) {
			engine.tickDriven(EngineSimulation.rpmToOmega(rpm), direction);
			double dilution = engine.lubrication().dilution();
			assertTrue(dilution >= 0 && dilution <= Lubrication.MAX_DILUTION, where + ": dilution " + dilution);
			assertTrue(Double.isFinite(engine.netTorque()) && Double.isFinite(engine.fuelRate()), where + ": not finite");
			for (CylinderModel model : engine.cylinders()) {
				CycleStats cycle = model.lastCycle();
				assertTrue(cycle.fuelInjected >= 0 && cycle.fuelBurned >= 0 && cycle.fuelBurned <= cycle.fuelInjected + 1e-9,
					where + ": burned " + cycle.fuelBurned + " of " + cycle.fuelInjected);
				assertTrue(cycle.unburnedFraction() >= 0 && cycle.unburnedFraction() <= 1,
					where + ": unburned " + cycle.unburnedFraction());
			}
		}
	}

	@Test
	void everySpeedBoostAndFuelStaysSound() {
		for (Layout layout : LAYOUTS)
			for (int s = 0; s < SPEEDS.length; s++)
				for (int f = 0; f < FUELS.size(); f++) {
					// The boosts take turns over speed and fuel, so each meets every speed without multiplying the run
					double boost = BOOSTS[(s + f) % BOOSTS.length];
					String where = layout + " at " + SPEEDS[s] + " RPM, boost " + boost + ", fuel " + f;
					drive(engine(layout, FUELS.get(f), boost), SPEEDS[s], f % 2 == 0 ? 1 : -1, 30, where);
				}
	}

	@Test
	void atOrdinarySpeedsAMafEngineKeepsItsOilClean() {
		for (Layout layout : LAYOUTS)
			for (double rpm : new double[] {32, 64, 128, 256, 512})
				// Past twice the air a stock injector runs out (INJECTOR_CAPACITY): the charge goes too lean to light, and
				// the unburned fuel rightly reaches the oil
				for (double boost : new double[] {1, 1.25, 1.5, 1.75, 2}) {
					EngineSimulation engine = engine(layout, FuelSpec.GASOLINE, boost);
					String where = layout + " at " + rpm + " RPM, boost " + boost;
					drive(engine, rpm, 1, 200, where);
					CycleStats cycle = engine.cylinders().get(0).lastCycle();
					assertEquals(0, engine.lubrication().dilution(), 1e-9, where + ": " + cycle.result + ", equivalence "
						+ cycle.equivalence + ", unburned " + cycle.unburnedFraction() + ", capped " + cycle.injectorCapped);
				}
	}

	@Test
	void theDilutionSettingsHoldAtEverySpeed() {
		for (Layout layout : LAYOUTS)
			for (double rpm : new double[] {256, 2000, 8000, 16_000}) {
				for (double rate : ConfigMatrixTest.spread(0, 10, 1)) {
					Balance.oilDilutionRate = rate;
					EngineSimulation engine = engine(layout, FuelSpec.GASOLINE, 1);
					drive(engine, rpm, 1, 60, layout + " at " + rpm + " RPM, oilDilutionRate " + rate);
					if (rate == 0)
						assertEquals(0, engine.lubrication().dilution(), layout + " at " + rpm);
				}
				Balance.reset();
				Tuning.oilDilution = false;
				EngineSimulation engine = engine(layout, FuelSpec.GASOLINE, 1);
				engine.lubrication().setDilution(Lubrication.MAX_DILUTION);
				drive(engine, rpm, 1, 60, layout + " at " + rpm + " RPM, oilDilution off");
				assertEquals(0, engine.lubrication().dilution(), layout + " at " + rpm);
				Tuning.reset();
			}
	}
}
