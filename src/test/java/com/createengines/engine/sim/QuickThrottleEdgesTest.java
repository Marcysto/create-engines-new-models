package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Exact trapped-air figures while a throttle opens with {@code quickThrottle}: the top-up's sums and its limits. */
class QuickThrottleEdgesTest {

	private static final double MAX_OMEGA = EngineSimulation.rpmToOmega(256);

	@BeforeEach
	@AfterEach
	void reset() {
		Tuning.reset();
	}

	/** The moles in every cylinder, tick by tick for 120 ticks, while the throttle goes from {@code from} to {@code to}. */
	private static double[] trace(double from, double to) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180d;
			CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.DIESEL);
			model.airMatch = 1;
			model.metering = 1.5;
			model.ignition = IgnitionSource.NONE;
			model.intakeFactor = from;
			model.fuelTrim = Throttle.fuelTrim(from);
			models.add(model);
		}
		EngineSimulation engine = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		engine.restore(0, EngineSimulation.rpmToOmega(50), 1);
		for (int i = 0; i < 3000; i++)
			engine.tickFree(1, MAX_OMEGA);
		for (CylinderModel model : models) {
			model.intakeFactor = to;
			model.fuelTrim = Throttle.fuelTrim(to);
		}
		double[] moles = new double[120];
		for (int tick = 0; tick < moles.length; tick++) {
			engine.noteThrottle(true);
			engine.tickFree(1, MAX_OMEGA);
			double sum = 0, fresh = 0;
			for (CylinderModel model : models) {
				sum += model.charge.moles;
				fresh += model.charge.fresh;
			}
			moles[tick] = sum * 1000 + fresh;
		}
		return moles;
	}

	private static double sum(double[] values) {
		double total = 0;
		for (double v : values)
			total += v;
		return total;
	}

	/** Golden sums of the trace (moles x 1000 plus fresh share, over the cylinders and ticks), measured from the shipped model. */
	@Test
	void aThrottleOpenedFromThirtyPercentFillsTheTrappedAirAsMeasured() {
		assertEquals(313968.04806214815, sum(trace(0.3, 1)), 1e-6);
	}

	@Test
	void aThrottleOpenedFromFifteenPercentFillsTheTrappedAirAsMeasured() {
		assertEquals(333867.504067479, sum(trace(0.15, 1)), 1e-6);
	}

	@Test
	void aPartialOpeningFillsNoMoreThanItsOwnWidth() {
		assertEquals(280222.02760462667, sum(trace(0.5, 0.8)), 1e-6);
	}

	@Test
	void withTheOptionOffNothingIsToppedUp() {
		Tuning.quickThrottle = false;
		double off = sum(trace(0.3, 1));
		Tuning.quickThrottle = true;
		assertEquals(false, Math.abs(off - sum(trace(0.3, 1))) < 1e-6, "the option changes the figures it was measured with");
	}
}
