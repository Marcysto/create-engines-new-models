package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * A cycle records how much of a MAF sensor's shot the injector's limit held back, which is what tells the goggles to suggest a
 * Precision Injector or an Injector Assist instead of more metering.
 */
class InjectorCapTest {

	private static CycleStats run(double boost, double airMatch, InjectorAssist assist) {
		CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		cylinder.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
		cylinder.ignition = IgnitionSource.UNLIMITED;
		cylinder.metering = 2;
		cylinder.airMatch = airMatch;
		cylinder.intakePressure = boost;
		cylinder.assist = assist;
		EngineSimulation engine = new EngineSimulation(List.of(cylinder), 1, 0.02);
		cylinder.resetGas(0);
		for (int i = 0; i < 20 * 20; i++)
			engine.tickDriven(EngineSimulation.rpmToOmega(64), 1);
		return cylinder.lastCycle();
	}

	@Test
	void aBoostedMafShotPastTheInjectorsLimitIsRecordedAsCapped() {
		CycleStats capped = run(2, 1, InjectorAssist.NONE);
		assertTrue(capped.result.fired(), "it should still fire: " + capped.result);
		assertTrue(capped.injectorCapped > 0.05, "2 bar should ask more than a plain injector passes: " + capped.injectorCapped);
		assertTrue(capped.injectorCapped < 1);
	}

	@Test
	void anAssistRaisesTheLimitSoLessIsHeldBack() {
		double plain = run(2, 1, InjectorAssist.NONE).injectorCapped;
		double assisted = run(2, 1, InjectorAssist.UNLIMITED).injectorCapped;
		assertTrue(plain > 0.05, "2 bar should be capped without an assist: " + plain);
		assertTrue(assisted < plain, "an assist passes half again as much: " + assisted + " vs " + plain);
	}

	@Test
	void aShotSoCappedItCannotLightIsStillRecorded() {
		CycleStats starved = run(3, 1, InjectorAssist.NONE);
		assertEquals(CycleResult.TOO_LEAN, starved.result);
		assertTrue(starved.injectorCapped > 0.05, "a misfire the injector caused should say so: " + starved.injectorCapped);
	}

	@Test
	void unboostedAirIsWithinTheInjectorsReach() {
		assertEquals(0, run(1, 1, InjectorAssist.NONE).injectorCapped);
	}

	@Test
	void withoutAMafSensorNothingIsRecorded() {
		assertEquals(0, run(2, 0, InjectorAssist.NONE).injectorCapped);
	}
}
