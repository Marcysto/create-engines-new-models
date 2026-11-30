package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SensorsTest {

	@Test
	void aBoreFullToItsBottomDeadCentreVolumeReadsAsOne() {
		double full = CylinderSpec.CRUDE.volumeAt(180);
		assertEquals(1, Sensors.airCharge(CylinderSpec.CRUDE, full), 1e-12);
		assertEquals(0.5, Sensors.airCharge(CylinderSpec.CRUDE, full / 2), 1e-12);
	}

	@Test
	void pushedAirReadsAboveOneAndNoAirReadsZero() {
		double full = CylinderSpec.CRUDE.volumeAt(180);
		assertTrue(Sensors.airCharge(CylinderSpec.CRUDE, full * 1.4) > 1);
		assertEquals(0, Sensors.airCharge(CylinderSpec.CRUDE, 0), 0);
		assertEquals(0, Sensors.airCharge(CylinderSpec.CRUDE, -3), 0, "a negative reading is clamped");
	}

}
