package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@code crankshaft.quickThrottle}: a throttle opened further tops up trapped air, no further than the intake would have filled. */
class QuickThrottleTest {

	private static final double MAX_OMEGA = EngineSimulation.rpmToOmega(256);
	private List<CylinderModel> models;

	@BeforeEach
	@AfterEach
	void reset() {
		Tuning.reset();
	}

	/** An even four, run to a steady idle at {@code opening}. */
	private EngineSimulation idling(double opening) {
		Camshaft cam = new Camshaft();
		models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180d;
			CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.DIESEL);
			model.airMatch = 1;
			model.metering = 1.5;
			model.ignition = IgnitionSource.NONE;
			model.intakeFactor = opening;
			model.fuelTrim = Throttle.fuelTrim(opening);
			models.add(model);
		}
		EngineSimulation engine = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		engine.restore(0, EngineSimulation.rpmToOmega(50), 1);
		for (int i = 0; i < 3000; i++)
			engine.tickFree(1, MAX_OMEGA);
		return engine;
	}

	/** Ticks after the throttle opens fully until the quick speed is {@code share} above where it idled; -1 if never within 300. */
	private int ticksToRise(double opening, double share) {
		EngineSimulation engine = idling(opening);
		double base = engine.slidingRpm();
		for (CylinderModel model : models) {
			model.intakeFactor = 1;
			model.fuelTrim = Throttle.fuelTrim(1);
		}
		for (int tick = 1; tick <= 300; tick++) {
			engine.noteThrottle(true);
			engine.tickFree(1, MAX_OMEGA);
			if (engine.slidingRpm() > base * (1 + share))
				return tick;
		}
		return -1;
	}

	@Test
	void onByDefault() {
		assertTrue(Tuning.quickThrottle);
	}

	@Test
	void anEngineAnswersAnOpeningThrottleSooner() {
		Tuning.quickThrottle = false;
		int slow = ticksToRise(0.3, 0.01), quick;
		Tuning.quickThrottle = true;
		quick = ticksToRise(0.3, 0.01);
		assertTrue(quick > 0 && quick <= slow - 5, "first answer in " + quick + " ticks, was " + slow);
		Tuning.quickThrottle = false;
		int slowFive = ticksToRise(0.3, 0.05);
		Tuning.quickThrottle = true;
		assertTrue(ticksToRise(0.3, 0.05) < slowFive, "and it keeps its lead on the way up");
	}

	@Test
	void anEngineAlreadyBreathingFreelyIsUnchanged() {
		Tuning.quickThrottle = false;
		int off = ticksToRise(0.5, 0.05);
		Tuning.quickThrottle = true;
		assertEquals(off, ticksToRise(0.5, 0.05), "air is capped at what the intake would have drawn");
	}

	@Test
	void aClosingOrSteadyThrottleChangesNothing() {
		for (double opening : new double[] { 0.3, 1 }) {
			Tuning.quickThrottle = false;
			EngineSimulation off = idling(opening);
			Tuning.quickThrottle = true;
			EngineSimulation on = idling(opening);
			assertEquals(off.omega(), on.omega(), 1e-12, "steady at " + opening);
		}
	}

	/** The highest pressure any cylinder reaches while the throttle opens fully from {@code from}. */
	private double peakWhileOpening(boolean quick, double from) {
		Tuning.quickThrottle = quick;
		EngineSimulation engine = idling(from);
		for (CylinderModel model : models) {
			model.intakeFactor = 1;
			model.fuelTrim = Throttle.fuelTrim(1);
		}
		double peak = 0;
		for (int i = 0; i < 400; i++) {
			engine.tickFree(1, MAX_OMEGA);
			for (CylinderModel model : models)
				peak = Math.max(peak, model.currentCycle().peakPressure);
		}
		return peak;
	}

	@Test
	void nothingEverHoldsMoreAirThanTheIntakeFills() {
		for (double from : new double[] { 0.15, 0.3 })
			assertTrue(peakWhileOpening(true, from) <= peakWhileOpening(false, from) * 1.02,
				"from " + from + ": the climb peaks no higher than it does without the option");
	}
}
