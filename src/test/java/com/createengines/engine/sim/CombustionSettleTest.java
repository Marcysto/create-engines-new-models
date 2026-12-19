package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** What a cycle's end records as late fuel, and when a MAF sensor gives no shot at all. */
class CombustionSettleTest {

	private static final double EPS = 1e-12;
	private static final FuelSpec FUEL = FuelSpec.GASOLINE;

	/** One spark cylinder at its injection with {@code air} of fresh charge. */
	private static final class Shot {
		final CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		final Charge charge = new Charge();
		final CycleStats stats = new CycleStats();
		final Combustion combustion;

		Shot(double air) {
			model.fuelSupply = MixtureTest.unlimited(FUEL);
			model.ignition = IgnitionSource.UNLIMITED;
			charge.moles = 1;
			charge.temperature = 3;
			charge.fresh = air;
			combustion = new Combustion(new CylinderInputs(model), charge, stats, new Soiling());
		}

		/** Injects, lights and ends the cycle without burning any of it. */
		Shot lit() {
			combustion.inject();
			combustion.spark();
			combustion.settle();
			return this;
		}
	}

	@Test
	void aBalancedChargeStillBurningIsAllLate() {
		Shot shot = new Shot(0.4);
		shot.model.metering = 0.5;
		shot.lit();
		assertEquals(shot.stats.fuelInjected, shot.stats.fuelLate, EPS);
		assertEquals(0, shot.stats.fuelBurned, 0);
	}

	@Test
	void aRichChargesSurplusIsNotLate() {
		Shot shot = new Shot(0.5);
		shot.lit();
		double surplus = shot.stats.fuelInjected - 0.5 / FUEL.airPerMb();
		assertEquals(true, surplus > 0.1, "a rich charge: " + surplus);
		assertEquals(shot.stats.fuelInjected - surplus, shot.stats.fuelLate, EPS);
	}

	@Test
	void sealOilCountsTowardTheSurplus() {
		Shot shot = new Shot(0.25);
		shot.model.metering = 0.2;
		shot.combustion.inject();
		shot.combustion.spark();
		// Oil bled past a turbo's seal is only drawn in a compression engine, which this spark cylinder is not: set its worth
		shot.stats.oilBled = 0.15;
		shot.combustion.settle();
		double surplus = shot.stats.fuelInjected + 0.15 - 0.25 / FUEL.airPerMb();
		assertEquals(true, surplus > 0.05, "a rich charge with seal oil: " + surplus);
		assertEquals(shot.stats.fuelInjected - surplus, shot.stats.fuelLate, EPS);
		assertEquals(true, shot.stats.fuelLate > 0);
	}

	@Test
	void nothingIsLateWithoutALitFlameOrWithNothingLeft() {
		Shot unlit = new Shot(1);
		unlit.model.ignition = IgnitionSource.NONE;
		unlit.combustion.inject();
		unlit.combustion.settle();
		assertEquals(0, unlit.stats.fuelLate, 0);
		Shot none = new Shot(1);
		none.model.rack = 0;
		none.lit();
		assertEquals(0, none.stats.fuelLate, 0);
	}

	@Test
	void aMafSensorGivesNoShotIntoAirTooThinToLightButTheLeastThatCountsGetsOne() {
		Shot thin = new Shot(CylinderModel.MIN_FRESH_AIR / 2);
		thin.model.airMatch = 1;
		thin.combustion.inject();
		assertEquals(0, thin.stats.fuelInjected, 0);
		assertEquals(1, thin.stats.mafCut, 0);
		Shot least = new Shot(CylinderModel.MIN_FRESH_AIR);
		least.model.airMatch = 1;
		least.combustion.inject();
		assertEquals(true, least.stats.fuelInjected > 0);
	}

	@Test
	void theThinAirRuleNeedsAMafSensorAShotAndAPlug() {
		Shot noSensor = new Shot(CylinderModel.MIN_FRESH_AIR / 2);
		noSensor.combustion.inject();
		assertEquals(true, noSensor.stats.fuelInjected > 0, "a fixed shot is still the player's");
		Shot compression = new Shot(CylinderModel.MIN_FRESH_AIR / 2);
		compression.model.airMatch = 1;
		compression.model.ignition = IgnitionSource.NONE;
		compression.combustion.inject();
		assertEquals(true, compression.stats.fuelInjected > 0, "a compression engine lights a thin charge");
		Shot closed = new Shot(CylinderModel.MIN_FRESH_AIR / 2);
		closed.model.airMatch = 1;
		closed.model.rack = 0;
		closed.combustion.inject();
		assertEquals(0, closed.stats.mafCut, 0, "a shut rack was no shot to cut");
	}
}
