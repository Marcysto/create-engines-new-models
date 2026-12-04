package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The low-speed loss of a wide (Hi-flow) run in {@link CylinderModel#step} (2.8): each side's loss counts on its own, costs
 * torque when slow, fades out by {@link PipeBore#LOW_SPEED_FADE_RPM} of the shaft (a rotor's chamber included, whose cycle
 * runs faster than its shaft), and leaves the engine exactly as it was above that.
 */
class LowSpeedLossTest {

	private static final double LOSS = PipeBore.LOW_SPEED_LOSS;
	/** Index of 16 RPM and of 112 RPM in {@link Dynamometer#SPEEDS}; from 144 RPM up the loss has faded out. */
	private static final int SLOW = 0, BELOW_FADE = 6, FIRST_FADED = 8;

	@Test
	void anIntakeLossAloneCostsTorqueWhenSlowAndNothingOnceFaded() {
		Tuning.reset();
		assertSlowLossOnly(v8(0, 0), v8(LOSS, 0), "intake");
	}

	@Test
	void anExhaustLossAloneCostsTorqueWhenSlowAndNothingOnceFaded() {
		Tuning.reset();
		assertSlowLossOnly(v8(0, 0), v8(0, LOSS), "exhaust");
	}

	/** A rotor's chamber runs its cycle faster than the shaft: the fade is judged on the shaft, so it still costs at 112 RPM. */
	@Test
	void aRotorFadesTheLossByItsShaftSpeed() {
		Tuning.reset();
		double[] plain = rotor(0);
		double[] wide = rotor(LOSS);
		assertTrue(wide[BELOW_FADE] < plain[BELOW_FADE], "still a loss at 112 RPM: " + wide[BELOW_FADE] + " against " + plain[BELOW_FADE]);
		for (int i = FIRST_FADED; i < plain.length; i++)
			assertEquals(plain[i], wide[i], 1e-9 * Math.abs(plain[i]), Dynamometer.SPEEDS[i] + " RPM");
	}

	private static void assertSlowLossOnly(double[] plain, double[] lossy, String side) {
		assertTrue(lossy[SLOW] < plain[SLOW], "an " + side + " loss costs at 16 RPM: " + lossy[SLOW] + " against " + plain[SLOW]);
		assertTrue(lossy[SLOW] > plain[SLOW] * 0.9, "but only a little: " + lossy[SLOW] + " against " + plain[SLOW]);
		for (int i = FIRST_FADED; i < plain.length; i++)
			assertEquals(plain[i], lossy[i], 1e-9 * Math.abs(plain[i]), side + " at " + Dynamometer.SPEEDS[i] + " RPM");
	}

	private static double[] v8(double intakeLoss, double exhaustLoss) {
		CylinderSpec spec = CylinderSpec.build(true, true, true, true);
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			CylinderModel model = new CylinderModel(spec, CamProfile.BASIC, i * 90 % 360, cam, i * 45);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = IgnitionSource.UNLIMITED;
			model.intakeLowSpeedLoss = intakeLoss;
			model.exhaustLowSpeedLoss = exhaustLoss;
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, 8 * 0.35 + 1, 17 * 0.01);
		for (CylinderModel model : models)
			model.resetGas(0);
		return Dynamometer.torqueCurve(sim);
	}

	private static double[] rotor(double loss) {
		List<CylinderModel> models = new ArrayList<>();
		for (int chamber = 0; chamber < 3; chamber++) {
			CylinderModel model = CylinderModel.rotary(CylinderSpec.ROTARY, CamProfile.ROTARY, 0, chamber);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = IgnitionSource.UNLIMITED;
			model.intakeLowSpeedLoss = loss;
			model.exhaustLowSpeedLoss = loss;
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, 1.2, 0.04);
		sim.restore(0, 0, 1);
		for (CylinderModel model : models)
			model.resetGas(model.pistonAngle(0, 1));
		return Dynamometer.torqueCurve(sim);
	}
}
