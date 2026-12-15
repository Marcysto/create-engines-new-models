package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Fuel still burning when a cycle ends, because the engine turns too fast for the flame, is late and not wasted: it does not
 * thin the oil. Fuel the air could not burn, or that never lit, still does. Reported on a rotary with a MAF sensor at about
 * 8000 RPM, whose mixture was exactly balanced and whose oil thinned all the same.
 */
class LateBurnOilTest {

	@AfterEach
	void restore() {
		Tuning.reset();
		Balance.reset();
	}

	private static EngineSimulation engine(boolean rotary, boolean maf, double boost) {
		List<CylinderModel> models = new ArrayList<>();
		Camshaft cam = new Camshaft();
		for (int i = 0; i < (rotary ? 6 : 4); i++)
			models.add(rotary ? CylinderModel.rotary(CylinderSpec.ROTARY, CamProfile.ROTARY, i / 3 * 180, i % 3)
				: new CylinderModel(CylinderSpec.build(true, true, true, true), CamProfile.BASIC, i * 180 % 360, cam, i * 90));
		for (CylinderModel model : models) {
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.metering = 2;
			model.airMatch = maf ? 1 : 0;
			model.ignition = IgnitionSource.UNLIMITED;
			model.setIntakePressure(boost);
		}
		EngineSimulation engine = new EngineSimulation(models, 3, 0.05);
		for (CylinderModel model : models)
			model.resetGas(model.pistonAngle(0, 1));
		return engine;
	}

	private static double dilutionAfter(EngineSimulation engine, double rpm) {
		for (int i = 0; i < 400; i++)
			engine.tickDriven(EngineSimulation.rpmToOmega(rpm), 1);
		return engine.lubrication().dilution();
	}

	@Test
	void aBalancedMafEngineKeepsItsOilAtEverySpeedItBreathesAt() {
		for (boolean rotary : new boolean[] {false, true})
			for (double boost : new double[] {2, 3, 4})
				for (double rpm : new double[] {2000, 4000, 8000, 12_000, 16_000})
					assertEquals(0, dilutionAfter(engine(rotary, true, boost), rpm), 1e-9,
						(rotary ? "rotary" : "piston") + " at " + rpm + " RPM, boost " + boost);
	}

	@Test
	void aMafEngineGivenNoAirAtAllInjectsNothing() {
		for (boolean rotary : new boolean[] {false, true}) {
			EngineSimulation engine = engine(rotary, true, 1);
			assertEquals(0, dilutionAfter(engine, 8000), 1e-9, rotary ? "rotary" : "piston");
			for (CylinderModel model : engine.cylinders())
				if (model.lastCycle().freshAirAtInjection < CylinderModel.MIN_FRESH_AIR)
					assertEquals(0, model.lastCycle().fuelInjected, 0, "a shot into air too thin to light");
		}
	}

	@Test
	void fuelTheAirCannotBurnStillThinsTheOil() {
		// A fixed full shot into a slow engine, with no MAF sensor to hold it to the air: rich, so the surplus is wasted
		for (boolean rotary : new boolean[] {false, true}) {
			EngineSimulation engine = engine(rotary, false, 1);
			for (CylinderModel model : engine.cylinders())
				model.metering = 6;
			assertTrue(dilutionAfter(engine, 64) > 0.1, (rotary ? "rotary" : "piston") + " running rich should thin its oil");
		}
	}

	@Test
	void aFlameStillBurningAtTheEndOfTheCycleIsLateNotWasted() {
		CycleStats stats = new CycleStats();
		stats.fuelInjected = 1;
		stats.fuelBurned = 0.2;
		assertEquals(0.8, stats.washedFraction(), 1e-12);
		stats.fuelLate = 0.7;
		assertEquals(0.1, stats.washedFraction(), 1e-12);
		assertEquals(0.8, stats.unburnedFraction(), 1e-12, "the cycle's own figure still counts all of it");
		stats.fuelLate = 5;
		assertEquals(0, stats.washedFraction(), 0);
	}
}
