package com.createengines.engine;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.createengines.engine.sim.CamProfile;
import com.createengines.engine.sim.Camshaft;
import com.createengines.engine.sim.CylinderModel;
import com.createengines.engine.sim.CylinderSpec;
import com.createengines.engine.sim.EngineSimulation;
import com.createengines.engine.sim.FuelSpec;
import com.createengines.engine.sim.FuelSupply;

/** The speed shown and sent when the quicker mean is let go of after a throttle change. */
class ShownSpeedTest {

	private static final double MAX_OMEGA = EngineSimulation.rpmToOmega(256);

	private static FuelSupply unlimited() {
		return new FuelSupply() {
			@Override
			public double draw(double mb) {
				return mb;
			}

			@Override
			public FuelSpec fuel() {
				return FuelSpec.DIESEL;
			}
		};
	}

	@Test
	void aClimbIsNotShownFallingBackWhenTheQuickerMeanIsLetGo() {
		CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		cylinder.fuelSupply = unlimited();
		EngineSimulation sim = new EngineSimulation(List.of(cylinder), 0.05, 0.02);
		cylinder.governor = 0.6;
		for (int i = 0; i < 200; i++)
			sim.tickCranked(0, MAX_OMEGA, EngineSimulation.rpmToOmega(32), 1);
		for (int i = 0; i < 2400; i++)
			sim.tickFree(0, MAX_OMEGA);
		ShownSpeed shaft = new ShownSpeed();
		double most = 0;
		for (int i = 0; i < 180; i++) {
			cylinder.governor = 1;
			sim.noteThrottle(i < 5);
			sim.tickFree(0, MAX_OMEGA);
			shaft.tick(i < 5, sim.slidingRpm(), sim.meanRpm());
			double shown = shaft.rpm(sim.slidingRpm(), sim.meanRpm());
			assertTrue(shown >= most * 0.99, "tick " + i + ": " + shown + " after " + most);
			most = Math.max(most, shown);
		}
	}

	@Test
	void theHandOverIsContinuousAndEndsOnTheSteadierMean() {
		ShownSpeed shown = new ShownSpeed();
		shown.tick(true, 200, 100);
		for (int i = 0; i < ShownSpeed.EAGER_TICKS - 1; i++)
			shown.tick(false, 200, 100);
		assertTrue(shown.eager());
		assertTrue(shown.rpm(200, 100) == 200);
		shown.tick(false, 200, 100);
		assertTrue(!shown.eager());
		assertTrue(shown.rpm(200, 100) == 200, "no step at the switch");
		double last = 200;
		for (int i = 0; i < ShownSpeed.HAND_OFF_TICKS; i++) {
			shown.tick(false, 200, 100);
			double now = shown.rpm(200, 100);
			assertTrue(now < last && last - now <= 100.0 / ShownSpeed.HAND_OFF_TICKS + 1e-9, "tick " + i);
			last = now;
		}
		assertTrue(shown.rpm(200, 100) == 100);
		shown.tick(true, 200, 100);
		assertTrue(shown.rpm(200, 100) == 200, "a new throttle move brings the quicker mean back whole");
	}
}
