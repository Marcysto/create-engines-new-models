package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The exact edges of the plug, the pilot shot, nitrous's gas and a cylinder's cycle. */
class CombustionBoundaryTest {

	private static final FuelSpec FUEL = FuelSpec.GASOLINE;

	private static CylinderModel cylinder(Camshaft camshaft) {
		CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, camshaft, 0);
		model.fuelSupply = MixtureTest.unlimited(FUEL);
		model.ignition = IgnitionSource.UNLIMITED;
		return model;
	}

	private static Combustion injected(CylinderModel model, double air, CycleStats stats, Charge charge) {
		charge.moles = 1;
		charge.temperature = 3;
		charge.fresh = air;
		Combustion combustion = new Combustion(new CylinderInputs(model), charge, stats, new Soiling());
		combustion.inject();
		return combustion;
	}

	/** Fires the plug on a shot whose mixture is exactly {@code equivalence}. */
	private static void assertLightsAt(double equivalence) {
		// Rounding skips the exact figure for some shot sizes, so shot sizes are tried until one can land on it
		for (double metering = 1; metering > 0.5; metering -= 0.01) {
			CylinderModel model = cylinder(new Camshaft());
			model.metering = metering;
			CycleStats stats = new CycleStats();
			Charge charge = new Charge();
			Combustion combustion = injected(model, 1, stats, charge);
			double weight = stats.fuelInjected * FUEL.airPerMb();
			double air = weight / equivalence;
			for (int i = 0; i < 4 && weight / air != equivalence; i++)
				air = weight / air > equivalence ? Math.nextUp(air) : Math.nextDown(air);
			if (weight / air != equivalence)
				continue;
			charge.fresh = air;
			combustion.spark();
			assertEquals(0, stats.flameOut);
			assertTrue(combustion.burning());
			return;
		}
		fail("no shot lands exactly on " + equivalence);
	}

	@Test
	void aMixtureExactlyOnEitherLimitStillLights() {
		assertLightsAt(0.5);
		assertLightsAt(CylinderModel.RICH_LIMIT);
	}

	@Test
	void aMafShotsCutDoesNotDependOnTheRack() {
		double[] change = new double[2];
		for (int i = 0; i < 2; i++) {
			CylinderModel model = cylinder(new Camshaft());
			model.airMatch = 1;
			model.rack = i == 0 ? 1 : 0.5;
			CycleStats stats = new CycleStats();
			injected(model, 0.3, stats, new Charge());
			change[i] = stats.mafCut - stats.mafAdded;
		}
		assertTrue(Math.abs(change[0]) > 0.01, "the sensor should move the shot: " + change[0]);
		assertEquals(change[0], change[1], 1e-12);
	}

	@Test
	void aPilotShotOfExactlyNinetyNinePercentStillLights() {
		CylinderModel model = cylinder(new Camshaft());
		model.ignition = IgnitionSource.NONE;
		model.metering = 0.9;
		model.pilotSupply = new FuelSupply() {
			@Override
			public double draw(double amount) {
				return amount * 0.99;
			}

			@Override
			public FuelSpec fuel() {
				return FuelSpec.DIESEL;
			}
		};
		EngineSimulation engine = new EngineSimulation(List.of(model), 1, 0.02);
		model.resetGas(0);
		for (int i = 0; i < 400; i++)
			engine.tickDriven(EngineSimulation.rpmToOmega(64), 1);
		assertEquals(CycleResult.FIRED, model.lastCycle().result);
	}

	@Test
	void theRatedWorkOfAPartShotScalesByMeteringAndTrim() {
		CylinderModel model = cylinder(new Camshaft());
		model.metering = 0.5;
		model.fuelTrim = 0.8;
		CycleStats last = model.lastCycle();
		last.result = CycleResult.FIRED;
		last.work = 10;
		last.freshAirAtInjection = 100;
		double full = model.usualShot(FUEL) * 0.5 * 0.8;
		last.fuelBurned = full / 2;
		assertEquals(20, model.availableWork(), 1e-9);
	}

	@Test
	void aNewOrResetCylinderHoldsStaleGasForItsPistonsPlace() {
		CylinderModel model = cylinder(new Camshaft());
		double stale = CylinderSpec.CRUDE.volumeAt(0);
		assertEquals(stale, model.charge.moles, 0);
		model.charge.moles = 5;
		model.charge.fresh = 1;
		model.resetGas();
		assertEquals(stale, model.charge.moles, 0);
		assertEquals(0, model.charge.fresh, 0);
	}

	@Test
	void withoutACamshaftNothingIsInjected() {
		CylinderModel model = cylinder(null);
		model.step(0, 2, CamProfile.BASIC.injection() - 1, 2, 0.001);
		assertEquals(0, model.currentCycle().fuelInjected, 0);
	}

	@Test
	void aCycleWithNoCamEndsOnExactlyTwoTurns() {
		CylinderModel model = cylinder(null);
		for (int i = 0; i < 7; i++)
			model.step(i * 90, 90, 0, 0, 0.001);
		assertEquals(0, model.lastCycle().peakPressure, 0);
		model.step(630, 90, 0, 0, 0.001);
		assertTrue(model.lastCycle().peakPressure > 0);
	}

	@Test
	void nitrousTellsThePlugHowMuchChargeItAdded() {
		CylinderModel model = cylinder(new Camshaft());
		Nitrous gas = new Nitrous(List.of(model), Nitrous.Feed.UNLIMITED);
		gas.tick(0.05, new HashSet<>());
		gas.apply();
		assertEquals((1 + Nitrous.OXYGEN_GAIN) / (1 - Nitrous.CHARGE_COOLING), model.nitrousCharge, 1e-12);
	}

	@Test
	void aVaporiserSwitchedOffFeedsNobody() {
		CylinderModel model = cylinder(new Camshaft());
		boolean[] on = {true};
		Nitrous gas = new Nitrous(List.of(model), new Nitrous.Feed() {
			@Override
			public boolean ready() {
				return on[0];
			}

			@Override
			public int draw(int millibuckets) {
				return millibuckets;
			}
		});
		gas.tick(0.05, new HashSet<>());
		on[0] = false;
		gas.tick(0.05, new HashSet<>());
		double before = model.intakePressure;
		gas.apply();
		assertEquals(before, model.intakePressure, 0);
	}
}
