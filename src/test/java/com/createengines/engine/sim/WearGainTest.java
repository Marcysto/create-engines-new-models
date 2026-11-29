package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WearGainTest {

	@Test
	void aStepAddsWhatTheTotalClimbedByWhileThePartsWore() {
		WearGain gain = new WearGain();
		assertEquals(WearTotal.NONE, gain.added());
		gain.step(0.2, 0.201, 0, 4);
		assertEquals(0.001, gain.added(), 1e-7);
		// The total fell between steps (a repair): only the step's own difference counts
		gain.step(0.05, 0.052, 0, 4);
		assertEquals(0.002, gain.added(), 1e-7);
	}

	@Test
	void aStepWithAFailureOrNoPartsHasNoReading() {
		WearGain gain = new WearGain();
		gain.step(0.2, WearTotal.NONE, 0, 4);
		assertEquals(WearTotal.NONE, gain.added());
		gain.step(WearTotal.NONE, WearTotal.NONE, 0, 0);
		assertEquals(WearTotal.NONE, gain.added());
	}

	@Test
	void aBrandNewBuildHasAReading() {
		WearGain gain = new WearGain();
		gain.step(0, 0, 0, 4);
		assertEquals(0, gain.added(), 1e-7);
		gain.step(0, 0.001, 0, 4);
		assertEquals(0.001, gain.added(), 1e-7);
	}

	@Test
	void withNoPartsToShareItOverBatteryWearAddsNothing() {
		WearGain gain = new WearGain();
		gain.step(0.2, 0.2, 0.5, 0);
		gain.step(0.2, 0.2, 0.6, 0);
		assertEquals(0, gain.added(), 1e-7);
	}

	@Test
	void batteryWearSinceTheLastStepIsSharedOverTheParts() {
		WearGain gain = new WearGain();
		// Nothing to measure from on the first step
		gain.step(0.2, 0.2, 0.5, 5);
		assertEquals(0, gain.added(), 1e-7);
		gain.step(0.2, 0.2, 0.51, 5);
		assertEquals(0.002, gain.added(), 1e-7);
		// A battery that left took its count with it
		gain.step(0.2, 0.2, 0.1, 4);
		assertEquals(0, gain.added(), 1e-7);
	}
}
