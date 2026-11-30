package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Port count: every opening helps, each less than the last, and since 2.5 one for four heads is nearly all of it. */
class PortFlowTest {

	@Test
	void noOpeningsOrNoHeadsMeansNoBreathing() {
		assertEquals(0, PortFlow.factor(0, 4));
		assertEquals(0, PortFlow.factor(3, 0));
		assertEquals(0, PortFlow.factor(-1, 4));
		assertEquals(0, PortFlow.factor(Double.NaN, 4));
	}

	@Test
	void oneOpeningForFourHeadsIsNearlyFullAndOneForEightIsAboutNineTenths() {
		assertTrue(PortFlow.factor(2, 8) > 0.985, "a V8 with two openings");
		assertTrue(PortFlow.factor(1, 8) > 0.89 && PortFlow.factor(1, 8) < 0.91);
		assertTrue(PortFlow.factor(8, 8) - PortFlow.factor(2, 8) < 0.015);
	}

	@Test
	void everyExtraOpeningHelpsButLessThanTheLast() {
		double previous = 0;
		double previousGain = Double.MAX_VALUE;
		for (int openings = 1; openings <= 24; openings++) {
			double factor = PortFlow.factor(openings, 6);
			double gain = factor - previous;
			assertTrue(factor <= 1, "never more than full: " + factor);
			if (factor < 1) {
				assertTrue(gain > 0, "opening " + openings + " still adds something");
				assertTrue(gain < previousGain, "opening " + openings + " adds less than the one before");
			}
			previous = factor;
			previousGain = gain;
		}
	}

	@Test
	void anOpeningForManyHeadsStillStarvesThem() {
		assertTrue(PortFlow.factor(1, 16) < 0.7);
	}

	/** What the factor is for: the torque a V8 makes on the dynamometer. */
	@Test
	void aV8MakesVirtuallyTheSameTorqueOnTwoOpeningsAsOnEight() {
		Tuning.reset();
		for (CylinderSpec spec : new CylinderSpec[] {CylinderSpec.CRUDE, CylinderSpec.build(true, true, true, true)}) {
			double[] two = v8Torque(spec, PortFlow.factor(2, 8));
			double[] eight = v8Torque(spec, PortFlow.factor(8, 8));
			// 1.5 percent of the figure, or of half the stall torque where the curve crosses nothing
			for (int i = 0; i < two.length; i++)
				assertEquals(eight[i], two[i], 0.015 * Math.max(Math.abs(eight[i]), eight[0] / 2),
					Dynamometer.SPEEDS[i] + " RPM");
		}
	}

	private static double[] v8Torque(CylinderSpec spec, double breathing) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			CylinderModel model = new CylinderModel(spec, CamProfile.BASIC, i * 90 % 360, cam, i * 45);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = IgnitionSource.UNLIMITED;
			model.intakeFactor = breathing;
			model.exhaustFactor = breathing;
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, 8 * 0.35 + 1, 17 * 0.01);
		for (CylinderModel model : models)
			model.resetGas(0);
		return Dynamometer.torqueCurve(sim);
	}

	@Test
	void aForestOfOpeningsIsFullAndNeverAboveIt() {
		assertEquals(1, PortFlow.factor(1000, 2));
		assertEquals(1, PortFlow.factor(Double.POSITIVE_INFINITY, 2));
	}

	@Test
	void crowdedOpeningsCountForHalf() {
		assertEquals(4, PortFlow.effective(4, 4, 0));
		assertEquals(2, PortFlow.effective(4, 4, 4));
		assertEquals(3, PortFlow.effective(4, 4, 2));
		assertTrue(PortFlow.factor(PortFlow.effective(4, 4, 4), 4) < PortFlow.factor(4, 4));
	}

	@Test
	void crowdingNeverGoesNegativeOrPastTheOpeningsThereAre() {
		assertEquals(0, PortFlow.effective(0, 4, 4));
		assertEquals(0, PortFlow.effective(3, 0, 0));
		assertEquals(2, PortFlow.effective(4, 4, 99));
		assertEquals(4, PortFlow.effective(4, 4, -5));
	}
}
