package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Exact figures for the speed carried forward as the throttle settles, and a dead plug's torque on the dyno. */
class LeadAndPlugEdgesTest {

	private static void set(SlidingSpeed speed, String name, double value) throws ReflectiveOperationException {
		Field field = SlidingSpeed.class.getDeclaredField(name);
		field.setAccessible(true);
		field.setDouble(speed, value);
	}

	@Test
	void theCarryForwardIsTakenBackOverTheTimeTheMeanNeedsToCatchUp() throws Exception {
		SlidingSpeed speed = new SlidingSpeed();
		set(speed, "value", 1000);
		set(speed, "slope", 100);
		set(speed, "lag", 1);
		set(speed, "still", 0.5);
		Method lead = SlidingSpeed.class.getDeclaredMethod("leadRpm");
		lead.setAccessible(true);
		// 100 per second over a lag of 1 s, a quarter of the 2 s it takes to catch up already gone: 75, less the 1% dead band (10)
		assertEquals(1000 + 75 - 10, (double) lead.invoke(speed), 1e-9);
	}

	/** A plug that is fitted but has no power: it fires on the bench only when the engine is rated as new. */
	private static final IgnitionSource DEAD_PLUG = new IgnitionSource() {
		@Override
		public boolean installed() {
			return true;
		}

		@Override
		public boolean powered() {
			return false;
		}

		@Override
		public boolean spark() {
			return false;
		}
	};

	private static EngineSimulation sparkEngine(IgnitionSource ignition) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180d;
			CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.airMatch = 1;
			model.metering = 1;
			model.ignition = ignition;
			models.add(model);
		}
		return new EngineSimulation(models, 2.4, 0.09);
	}

	private static double peak(double[] curve) {
		double peak = 0;
		for (double value : curve)
			peak = Math.max(peak, value);
		return peak;
	}

	@Test
	void anUnpoweredPlugGivesNoTorqueAsBuiltButFullTorqueAsNew() {
		double asBuilt = peak(Dynamometer.torqueCurve(sparkEngine(DEAD_PLUG), 64));
		double asNew = peak(Dynamometer.asNewTorqueCurve(sparkEngine(DEAD_PLUG), 64));
		double powered = peak(Dynamometer.torqueCurve(sparkEngine(IgnitionSource.UNLIMITED), 64));
		assertTrue(powered > 0, "a powered plug fires");
		assertEquals(powered, asNew, 1e-9);
		assertTrue(asBuilt < powered * 0.5, "a dead plug does not: " + asBuilt + " against " + powered);
	}
}
