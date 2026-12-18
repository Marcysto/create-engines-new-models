package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** The quicker mean as an engine feeds it, and the edges of what it is fed. */
class SlidingSpeedEngineTest {

	private static final double MAX_OMEGA = EngineSimulation.rpmToOmega(256);
	private static final double DT = EngineSimulation.TICK;

	private static EngineSimulation single() {
		CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		cylinder.fuelSupply = new EngineSimulationTest.Tank(100000, FuelSpec.DIESEL);
		return new EngineSimulation(List.of(cylinder), 0.05, 0.02);
	}

	private static EngineSimulation running() {
		EngineSimulation engine = single();
		for (int i = 0; i < 200; i++)
			engine.tickCranked(0, MAX_OMEGA, EngineSimulation.rpmToOmega(32), 1);
		for (int i = 0; i < 2400; i++)
			engine.tickFree(0, MAX_OMEGA);
		return engine;
	}

	@Test
	void aRunningEnginesIsSteadyWhereItsCrankSurges() {
		EngineSimulation engine = running();
		double least = Double.MAX_VALUE, most = 0, slowest = Double.MAX_VALUE, fastest = 0;
		for (int i = 0; i < 600; i++) {
			engine.tickFree(0, MAX_OMEGA);
			least = Math.min(least, engine.slidingRpm());
			most = Math.max(most, engine.slidingRpm());
			slowest = Math.min(slowest, engine.rpm());
			fastest = Math.max(fastest, engine.rpm());
		}
		assertTrue(fastest - slowest > 10, "the crank should surge: " + slowest + " to " + fastest);
		assertTrue(most - least < (fastest - slowest) / 5, "the mean should not: " + least + " to " + most);
		assertEquals(engine.meanRpm(), engine.slidingRpm(), engine.meanRpm() * 0.03);
	}

	@Test
	void whileCrankedRestoredOrStoppedItIsTheInstantSpeed() {
		EngineSimulation cranked = single();
		for (int i = 0; i < 100; i++) {
			cranked.tickCranked(5, MAX_OMEGA, EngineSimulation.rpmToOmega(32), 1);
			if (cranked.crankingTorque() > 0)
				assertEquals(cranked.rpm(), cranked.slidingRpm(), 1e-9, "tick " + i);
		}

		EngineSimulation engine = running();
		engine.restore(0, EngineSimulation.rpmToOmega(190), 1);
		assertEquals(190, engine.slidingRpm(), 1e-9, "a restored engine has no cycle yet");
		engine.restore(0, 0, 1);
		assertEquals(0, engine.slidingRpm());
	}

	@Test
	void aRebuiltEngineCarriesItOn() {
		EngineSimulation old = running();
		EngineSimulation rebuilt = single();
		rebuilt.restore(old.angle(), old.omega(), old.direction());
		rebuilt.carryMeanSpeed(old);
		assertEquals(old.slidingRpm(), rebuilt.slidingRpm(), 0);
		rebuilt.tickFree(0, MAX_OMEGA);
		assertEquals(old.slidingRpm(), rebuilt.slidingRpm(), old.slidingRpm() * 0.02, "its window came with it");
	}

	/** A crank that has turned a whole cycle at 120 RPM, slice by slice. */
	private static SlidingSpeed turned() {
		SlidingSpeed mean = new SlidingSpeed();
		for (int i = 0; i < 72; i++)
			mean.turn(10, 10 / (120 * 6.0));
		mean.update(150, true);
		return mean;
	}

	@Test
	void aCycleIsWholeAsSoonAsItsLastSliceIs() {
		assertEquals(120, turned().rpm(), 1e-9);
		SlidingSpeed atOnce = new SlidingSpeed();
		atOnce.turn(SimMath.CYCLE, 6);
		atOnce.update(150, true);
		assertEquals(20, atOnce.rpm(), 1e-9, "a step of exactly one cycle is one");
	}

	@Test
	void aStepWithNoLengthOrNoTimeForgetsTheCycle() {
		for (double[] step : new double[][] {{0, DT}, {10, 0}}) {
			SlidingSpeed mean = turned();
			mean.turn(step[0], step[1]);
			mean.update(90, true);
			assertEquals(90, mean.rpm(), 0, step[0] + " degrees in " + step[1] + " s");
		}
	}

	@Test
	void aCrankAtNoSpeedHasNoMeanWhateverItTurned() {
		SlidingSpeed mean = turned();
		mean.update(0, true);
		assertEquals(0, mean.rpm(), 0);
	}

	@Test
	void aCopyHasTheWholeWindow() {
		SlidingSpeed copy = new SlidingSpeed();
		copy.copyFrom(turned());
		assertEquals(120, copy.rpm(), 1e-9);
		copy.update(50, true);
		assertEquals(120, copy.rpm(), 1e-9);
	}

	@Test
	void aTappedThrottleIsNotCarriedPastWhereTheCrankSettles() {
		EngineSimulation engine = running();
		engine.cylinders().forEach(c -> c.governor = 0.6);
		for (int i = 0; i < 1500; i++)
			engine.tickFree(0, MAX_OMEGA);
		double base = engine.meanRpm(), peak = 0, settled = 0;
		for (int i = 0; i < 400; i++) {
			boolean moving = i < 10;
			engine.cylinders().forEach(c -> c.governor = moving ? 1 : 0.6);
			engine.noteThrottle(moving);
			engine.tickFree(0, MAX_OMEGA);
			peak = Math.max(peak, engine.slidingRpm());
			settled = Math.max(settled, engine.meanRpm());
		}
		assertTrue(settled > base * 1.03, "the tap should have raised the speed: " + base + " to " + settled);
		assertTrue(peak <= settled * 1.02, "the figure should not pass where it settles: " + peak + " against " + settled);
	}
}
