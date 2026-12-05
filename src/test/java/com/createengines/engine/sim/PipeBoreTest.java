package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Hi-flow pipe (2.8): a wide run carries more at high speed and a little less at low speed, a standard run is exactly as it
 * always was, and the four shapes a run can take (thin, wide, thin mouth on a wide body, wide mouth on a thin body) each
 * behave as their real counterparts do.
 */
class PipeBoreTest {

	@Test
	void aStandardRunIsExactlyAsItAlwaysWas() {
		assertSame(PipeBore.THIN, PipeBore.of(0, 2, 0, 9));
		assertSame(PipeBore.THIN, PipeBore.of(0, 0, 0, 0));
		assertEquals(1.0, PipeBore.THIN.capacity());
		assertEquals(0.0, PipeBore.THIN.lowSpeedLoss());
		assertFalse(PipeBore.THIN.wide());
	}

	@Test
	void theFourShapesOfARun() {
		PipeBore wide = new PipeBore(1, 1);
		assertEquals(1 + PipeBore.GAIN, wide.capacity(), 1e-12);
		assertEquals(PipeBore.LOW_SPEED_LOSS, wide.lowSpeedLoss(), 1e-12);
		// A restrictive inlet: some of the gain, half the loss
		PipeBore chamber = new PipeBore(0, 1);
		assertEquals(1 + PipeBore.GAIN * PipeBore.THIN_MOUTH_SHARE, chamber.capacity(), 1e-12);
		assertEquals(PipeBore.LOW_SPEED_LOSS / 2, chamber.lowSpeedLoss(), 1e-12);
		// A flared mouth: a small gain and nothing lost when slow
		PipeBore flare = new PipeBore(1, 0);
		assertEquals(1 + PipeBore.GAIN * PipeBore.FLARE_SHARE, flare.capacity(), 1e-12);
		assertEquals(0, flare.lowSpeedLoss());
		assertTrue(wide.capacity() > chamber.capacity() && chamber.capacity() > flare.capacity() && flare.capacity() > 1);
	}

	@Test
	void theGainGrowsWithTheShareOfWidePipe() {
		double previous = 1;
		for (int wide = 1; wide <= 8; wide++) {
			double capacity = PipeBore.of(wide >= 8 ? 2 : wide / 4, 2, wide, 8).capacity();
			assertTrue(capacity > previous, wide + " of 8 wide carries more than " + (wide - 1));
			previous = capacity;
		}
		assertEquals(1 + PipeBore.GAIN, previous, 1e-12);
	}

	@Test
	void aRunWithOnlyAMouthOrOnlyABodyIsJudgedOnWhatItHas() {
		assertEquals(new PipeBore(1, 1), PipeBore.of(1, 1, 0, 0));
		assertEquals(new PipeBore(1, 1), PipeBore.of(0, 0, 3, 3));
	}

	@Test
	void sharesAreWidePipesOverAllPipes() {
		assertEquals(new PipeBore(0.5, 0.25), PipeBore.of(1, 2, 1, 4));
		assertEquals(new PipeBore(0.5, 0.5), PipeBore.of(0, 0, 1, 2));
		assertEquals(new PipeBore(0.25, 0.25), PipeBore.of(1, 4, 0, 0));
	}

	@Test
	void sharesStayBetweenNoneAndAll() {
		assertEquals(new PipeBore(1, 0), new PipeBore(7, -2));
		assertEquals(PipeBore.THIN, new PipeBore(Double.NaN, Double.NaN));
	}

	@Test
	void theLowSpeedLossFadesOutWithSpeed() {
		assertEquals(1, PipeBore.lowSpeedShare(0));
		assertEquals(0.5, PipeBore.lowSpeedShare(PipeBore.LOW_SPEED_FADE_RPM / 2), 1e-12);
		assertEquals(0, PipeBore.lowSpeedShare(PipeBore.LOW_SPEED_FADE_RPM));
		assertEquals(0, PipeBore.lowSpeedShare(1000));
		assertEquals(0.5, PipeBore.lowSpeedShare(-PipeBore.LOW_SPEED_FADE_RPM / 2), 1e-12);
	}

	/** On the dynamometer: nothing gained slow, more gained the faster it turns, and a little lost at the bottom. */
	@Test
	void aWideV8GainsWithSpeedAndGivesALittleAtTheBottom() {
		Tuning.reset();
		CylinderSpec spec = CylinderSpec.build(true, true, true, true);
		double[] thin = v8Torque(spec, PipeBore.THIN);
		double[] wide = v8Torque(spec, new PipeBore(1, 1));
		int top = thin.length - 1;
		assertTrue(wide[top] > thin[top] * 1.02, "a wide V8 makes more at 256 RPM: " + wide[top] + " against " + thin[top]);
		assertTrue(wide[top] / thin[top] > wide[7] / thin[7], "the gain at 256 RPM is more than at 128");
		assertTrue(wide[0] < thin[0], "and a little less at 16 RPM: " + wide[0] + " against " + thin[0]);
		assertTrue(wide[0] > thin[0] * 0.95, "but only a little: " + wide[0] + " against " + thin[0]);
	}

	/** A flared mouth loses nothing anywhere: no low-speed loss, and capacity never takes away. */
	@Test
	void aFlaredMouthNeverCostsTorque() {
		Tuning.reset();
		CylinderSpec spec = CylinderSpec.build(true, true, true, true);
		double[] thin = v8Torque(spec, PipeBore.THIN);
		double[] flare = v8Torque(spec, new PipeBore(1, 0));
		for (int i = 0; i < thin.length; i++)
			assertTrue(flare[i] >= thin[i] - 1e-6 * Math.abs(thin[i]), Dynamometer.SPEEDS[i] + " RPM: " + flare[i] + " against " + thin[i]);
	}

	private static double[] v8Torque(CylinderSpec spec, PipeBore bore) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			CylinderModel model = new CylinderModel(spec, CamProfile.BASIC, i * 90 % 360, cam, i * 45);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = IgnitionSource.UNLIMITED;
			model.intakeFactor = PortFlow.factor(2, 8) * bore.capacity();
			model.exhaustFactor = PortFlow.factor(2, 8) * bore.capacity();
			model.intakeLowSpeedLoss = bore.lowSpeedLoss();
			model.exhaustLowSpeedLoss = bore.lowSpeedLoss();
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, 8 * 0.35 + 1, 17 * 0.01);
		for (CylinderModel model : models)
			model.resetGas(0);
		return Dynamometer.torqueCurve(sim);
	}
}
