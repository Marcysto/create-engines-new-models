package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The wear mode's leaking turbo seal: its chance and flow, and a diesel burning the oil past anything that meters fuel. */
class SealLeakTest {

	private static final double EPS = 1e-12;
	private static final FuelSpec USED_OIL = new FuelSpec(22, 1.85, 1.6);

	@AfterEach
	void reset() {
		Balance.reset();
	}

	@Test
	void theChanceIsAShareOfTheChanceOfFailure() {
		assertEquals(0, TurboWear.leakChance(Wear.FAILURE_FROM, 1, 100), 0);
		assertEquals(TurboWear.FAILURE_RATE * TurboWear.LEAK_ODDS, TurboWear.leakChance(1, TurboWear.REFERENCE_BOOST, 1), EPS);
		assertEquals(TurboWear.LEAK_ODDS * TurboWear.failureChance(0.9, 2, 3), TurboWear.leakChance(0.9, 2, 3), EPS);
		assertEquals(0, TurboWear.leakChance(1, 1, Double.NaN), 0);
		Balance.failureChance = 0;
		assertEquals(0, TurboWear.leakChance(1, 1, 100), 0);
	}

	@Test
	void theFlowRisesWithWearAndBoost() {
		double full = TurboWear.LEAK_FLOW;
		double young = TurboWear.LEAK_FLOW * TurboWear.LEAK_YOUNG;
		assertEquals(full, TurboWear.leakShare(1, TurboWear.REFERENCE_BOOST), EPS);
		assertEquals(young, TurboWear.leakShare(Wear.FAILURE_FROM, TurboWear.REFERENCE_BOOST), EPS);
		assertEquals(young, TurboWear.leakShare(0, TurboWear.REFERENCE_BOOST), EPS);
		assertEquals((young + full) / 2, TurboWear.leakShare((Wear.FAILURE_FROM + 1) / 2, TurboWear.REFERENCE_BOOST), EPS);
		assertEquals(full * TurboWear.LEAK_FLOOR, TurboWear.leakShare(1, 0), EPS);
		assertEquals(full * TurboWear.LEAK_FLOOR, TurboWear.leakShare(1, -3), EPS);
		assertEquals(full * TurboWear.LEAK_FLOOR, TurboWear.leakShare(1, Double.NaN), EPS);
		assertEquals(full * 1.2, TurboWear.leakShare(1, 1.2 * TurboWear.REFERENCE_BOOST), EPS);
		assertEquals(full * TurboWear.LEAK_CEILING, TurboWear.leakShare(1, 50), EPS);
	}

	/** A turbocharged four-cylinder whose fuel the governor has shut off, with a count of the oil its seal has passed. */
	private static final class Rig {
		final List<CylinderModel> cylinders = new ArrayList<>();
		final EngineSimulation engine;
		final Turbocharger turbo;
		double oil;
		boolean leaking;

		Rig(boolean spark) {
			double[] tdc = {0, 0, 180, 180};
			double[] lobe = {0, 180, 90, 270};
			for (int i = 0; i < 4; i++) {
				CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, tdc[i], new Camshaft(), lobe[i]);
				cylinder.fuelSupply = MixtureTest.unlimited(spark ? FuelSpec.GASOLINE : FuelSpec.DIESEL);
				cylinder.ignition = spark ? IgnitionSource.UNLIMITED : IgnitionSource.NONE;
				cylinder.sealOil = mb -> {
					oil += mb;
					return mb;
				};
				cylinder.sealFuel = USED_OIL;
				cylinders.add(cylinder);
			}
			engine = new EngineSimulation(cylinders, 1, 0.02);
			for (CylinderModel cylinder : cylinders)
				cylinder.resetGas(cylinder.pistonAngle(0, 1));
			turbo = new Turbocharger(cylinders, cylinders, 1);
			turbo.limit = 1;
			engine.addTurbo(turbo);
			engine.lubrication()
				.setFilm(1);
			for (int i = 0; i < 200; i++)
				tick(EngineSimulation.rpmToOmega(96));
			// Then left to idle on a small shot, as a governor would hold it
			for (CylinderModel cylinder : cylinders)
				cylinder.metering = 0.3;
			for (int i = 0; i < 1200; i++)
				tick(0);
		}

		void tick(double floor) {
			for (CylinderModel cylinder : cylinders)
				cylinder.sealLeak = leaking ? TurboWear.leakShare(1, turbo.boost()) : 0;
			engine.tickCranked(0, EngineSimulation.rpmToOmega(512), floor, 1);
		}

		/** Lets go of the crank with the rack shut and returns the speed after {@code seconds}, RPM. */
		double shutOff(double seconds) {
			for (CylinderModel cylinder : cylinders)
				cylinder.rack = 0;
			for (int i = 0; i < seconds * 20; i++)
				tick(0);
			return engine.rpm();
		}
	}

	@Test
	void aSoundDieselStopsWhenItsFuelIsShut() {
		Rig rig = new Rig(false);
		assertEquals(0, rig.shutOff(120), 1);
		assertEquals(0, rig.oil, 0);
	}

	@Test
	void aLeakingDieselRunsOnItsOwnOilAndRunsAway() {
		Rig rig = new Rig(false);
		rig.leaking = true;
		double idle = rig.engine.rpm();
		double speed = rig.shutOff(120);
		assertTrue(idle > 20 && speed > 2 * idle && speed > 150, "from an idle of " + idle + " to " + speed);
		assertTrue(rig.oil > 0, "on its own oil");
		for (CylinderModel cylinder : rig.cylinders) {
			assertTrue(cylinder.fired(), "firing with no fuel injected");
			assertEquals(0, cylinder.lastCycle().fuelInjected, 0);
			assertTrue(cylinder.lastCycle().oilBled > 0);
			assertTrue(cylinder.unburnedFraction() >= 0 && cylinder.unburnedFraction() <= 1);
		}
	}

	@Test
	void cuttingTheAirStopsIt() {
		Rig rig = new Rig(false);
		rig.leaking = true;
		rig.shutOff(60);
		for (CylinderModel cylinder : rig.cylinders)
			cylinder.intakeFactor = 0;
		assertEquals(0, rig.shutOff(120), 1);
	}

	@Test
	void runningOutOfOilStopsIt() {
		Rig rig = new Rig(false);
		rig.leaking = true;
		rig.shutOff(60);
		for (CylinderModel cylinder : rig.cylinders)
			cylinder.sealOil = OilSupply.NONE;
		assertEquals(0, rig.shutOff(120), 1);
	}

	@Test
	void aSparkEngineDrawsNoOil() {
		Rig rig = new Rig(true);
		rig.leaking = true;
		assertEquals(0, rig.shutOff(120), 1);
		assertEquals(0, rig.oil, 0);
	}

	@Test
	void theOilAddsToAMeteredShotByItsEnergy() {
		Rig rig = new Rig(false);
		rig.leaking = true;
		for (int i = 0; i < 40; i++)
			rig.tick(EngineSimulation.rpmToOmega(96));
		for (CylinderModel cylinder : rig.cylinders) {
			CycleStats last = cylinder.lastCycle();
			assertTrue(last.fuelInjected > 0 && last.oilBled > 0, "both in one charge");
			assertTrue(last.oilBled < TurboWear.LEAK_FLOW * TurboWear.LEAK_CEILING * CylinderSpec.CRUDE.maxFuelPerShot() * 22 / 36 + EPS,
				"counted as the diesel it is worth: " + last.oilBled);
		}
	}
}
