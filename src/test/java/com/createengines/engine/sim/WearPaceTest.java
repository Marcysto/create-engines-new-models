package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** How the wear rate setting and the engine's RPM limit change how fast parts wear. */
class WearPaceTest {

	private final double before = Tuning.wearRate;

	@AfterEach
	void restore() {
		Tuning.wearRate = before;
	}

	@Test
	void atCreatesDefaultLimitTheSpeedIsTheRealOne() {
		for (double rpm : new double[] {0, 1, 73.5, 128, 256})
			assertEquals(rpm, WearPace.rpm(rpm, OutputGearing.KEPT_RPM), 0);
	}

	@Test
	void aShareOfARaisedOrLoweredLimitWearsAsThatShareOfTheDefault() {
		assertEquals(128, WearPace.rpm(256, 512), 1e-12);
		assertEquals(256, WearPace.rpm(1024, 1024), 1e-12);
		assertEquals(256, WearPace.rpm(128, 128), 1e-12);
	}

	@Test
	void aShaftScaleThatUsesTheRaisedLimitLeavesTheEngineWearingAsBefore() {
		// rpmScale 2 under a limit of 512: the engine still runs to 256, so its wear is unchanged
		double limit = OutputGearing.engineLimit(OutputGearing.scale(2, 512), 512);
		assertEquals(128, WearPace.rpm(128, limit), 1e-12);
	}

	@Test
	void aLimitThatIsNoLimitChangesNothing() {
		assertEquals(100, WearPace.rpm(100, 0), 0);
		assertEquals(100, WearPace.rpm(100, -1), 0);
		assertEquals(100, WearPace.rpm(100, Double.NaN), 0);
		assertEquals(100, WearPace.rpm(100, Double.POSITIVE_INFINITY), 0);
	}

	@Test
	void theWearRateScalesEveryPartsWear() {
		Tuning.wearRate = 1;
		double usual = Wear.pistonWear(128, Thermal.NORMAL, 1, WearPace.seconds(1));
		assertEquals(Wear.pistonWear(128, Thermal.NORMAL, 1, 1), usual, 0);
		Tuning.wearRate = 3;
		assertEquals(3 * usual, Wear.pistonWear(128, Thermal.NORMAL, 1, WearPace.seconds(1)), 1e-15);
		Tuning.wearRate = 0;
		assertEquals(0, Wear.pistonWear(128, Thermal.NORMAL, 0, WearPace.seconds(1)), 0);
	}
}
