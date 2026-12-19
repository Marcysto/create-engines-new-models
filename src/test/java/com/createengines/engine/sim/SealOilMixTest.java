package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The figures of one injection with a leaking turbo seal: what the oil is counted as, the mixture it makes and the soot it leaves. */
class SealOilMixTest {

	private static final double EPS = 1e-12;
	private static final FuelSpec USED_OIL = new FuelSpec(22, 1.85, 1.6);
	private static final double SHARE = 0.5;

	/** One cylinder at its injection with a charge of {@code fresh} air, and what that injection recorded. */
	private static final class Shot {
		final CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		final Charge charge = new Charge();
		final CycleStats stats = new CycleStats();
		final double oil = SHARE * CylinderSpec.CRUDE.maxFuelPerShot();
		int draws;

		Shot(FuelSpec fuel, double fresh) {
			model.fuelSupply = MixtureTest.unlimited(fuel);
			model.sealFuel = USED_OIL;
			model.sealOil = mb -> {
				draws++;
				return mb;
			};
			model.sealLeak = SHARE;
			charge.moles = 1;
			charge.temperature = 3;
			charge.fresh = fresh;
		}

		Shot inject() {
			new Combustion(new CylinderInputs(model), charge, stats, new Soiling()).inject();
			return this;
		}
	}

	@Test
	void withAShotTheOilCountsAsTheFuelThatHoldsTheSameEnergy() {
		Shot shot = new Shot(FuelSpec.DIESEL, 1).inject();
		double worth = shot.oil * 22 / FuelSpec.DIESEL.energyPerMb();
		assertEquals(worth, shot.stats.oilBled, EPS);
		assertEquals((shot.stats.fuelInjected + worth) * FuelSpec.DIESEL.airPerMb(), shot.stats.equivalence, EPS);
	}

	@Test
	void withNoShotItIsItself() {
		Shot shot = new Shot(FuelSpec.DIESEL, 0.5);
		shot.model.rack = 0;
		shot.inject();
		assertEquals(0, shot.stats.fuelInjected, 0);
		assertEquals(shot.oil, shot.stats.oilBled, EPS);
		assertEquals(shot.oil * USED_OIL.airPerMb() / 0.5, shot.stats.equivalence, EPS);
	}

	@Test
	void theLeastAirThatCountsStillGivesAMixtureAndLessGivesNone() {
		Shot least = new Shot(FuelSpec.DIESEL, CylinderModel.MIN_FRESH_AIR);
		least.model.rack = 0;
		least.inject();
		assertEquals(least.oil * USED_OIL.airPerMb() / CylinderModel.MIN_FRESH_AIR, least.stats.equivalence, EPS);
		Shot none = new Shot(FuelSpec.DIESEL, CylinderModel.MIN_FRESH_AIR / 2);
		none.model.rack = 0;
		none.inject();
		assertEquals(0, none.stats.equivalence, 0);
	}

	@Test
	void aMeteredShotIntoTheLeastAirThatCountsHasAMixtureWithOrWithoutALeak() {
		Shot sound = new Shot(FuelSpec.DIESEL, CylinderModel.MIN_FRESH_AIR);
		sound.model.sealLeak = 0;
		sound.inject();
		assertEquals(sound.stats.fuelInjected * FuelSpec.DIESEL.airPerMb() / CylinderModel.MIN_FRESH_AIR, sound.stats.equivalence, EPS);
	}

	@Test
	void aShotOfAFuelWithNoEnergyTakesNoneOfTheOil() {
		Shot shot = new Shot(new FuelSpec(0, 1.55, 1.7), 1).inject();
		assertEquals(0, shot.stats.oilBled, 0);
	}

	@Test
	void withNoLeakTheOilIsNeverAskedFor() {
		Shot shot = new Shot(FuelSpec.DIESEL, 1);
		shot.model.sealLeak = 0;
		shot.inject();
		assertEquals(0, shot.draws);
		assertEquals(0, shot.stats.oilBled, 0);
	}

	@Test
	void theOilCountsAmongWhatDidNotBurnAndInTheSoot() {
		CycleStats cycle = new CycleStats();
		cycle.result = CycleResult.FIRED;
		cycle.fuelInjected = 1;
		cycle.oilBled = 0.5;
		cycle.fuelBurned = 0.75;
		assertEquals(0.5, cycle.unburnedFraction(), EPS);
		Soiling soiling = new Soiling();
		soiling.endCycle(cycle, false, FuelSpec.DIESEL);
		assertEquals(SootCollector.sootFrom(1.5, 0.5, FuelSpec.DIESEL.sootFactor()), soiling.takeSoot(), EPS);
		cycle.fuelInjected = 0;
		cycle.fuelBurned = 0.1;
		soiling.endCycle(cycle, false, USED_OIL);
		assertEquals(SootCollector.sootFrom(0.5, 0.8, USED_OIL.sootFactor()), soiling.takeSoot(), EPS);
	}
}
