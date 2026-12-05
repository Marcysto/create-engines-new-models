package com.createengines.content.airflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.content.PartBoxes;

/** The throttle body's dials stay on its outline, where a cursor can reach them. */
class ThrottleDialsTest {

	private static final double[] HOUSING_BOX = PartBoxes.THROTTLE_BODY[0];

	@Test
	void dialsSitOnTheHousingFace() {
		assertEquals(HOUSING_BOX[5], ThrottleDials.HOUSING, 0);
	}

	@Test
	void bothDialsAreWithinTheHousingHeightAndApartFromEachOther() {
		for (double h : new double[] {ThrottleDials.IDLE_HEIGHT, ThrottleDials.WIDE_HEIGHT})
			assertTrue(h >= HOUSING_BOX[1] && h <= HOUSING_BOX[4], "dial at " + h + " is off the housing");
		// Create's hit radius is 0.4 / 2 blocks = 3.2 sixteenths, so the dials must not overlap each other
		assertTrue(ThrottleDials.WIDE_HEIGHT - ThrottleDials.IDLE_HEIGHT >= 6.4);
	}
}
