package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The goggles name the most fixable cause of rough running first. */
class RoughCauseTest {

	@Test
	void misfiringCylindersComeFirst() {
		assertEquals(RoughCause.MISFIRING, RoughCause.of(4, 3, new float[] {240, 240, 240}));
		assertEquals(RoughCause.MISFIRING, RoughCause.of(2, 0, new float[0]));
	}

	@Test
	void unevenSpacingIsBlamedBeforeTheCylinderCount() {
		// two cylinders 90 and 630 degrees apart
		assertEquals(RoughCause.UNEVEN, RoughCause.of(2, 2, new float[] {90, 630}));
		assertEquals(RoughCause.UNEVEN, RoughCause.of(4, 4, new float[] {100, 100, 100, 420}));
	}

	@Test
	void cylindersFiringTogetherAreUnevenEvenWhenNoGapIsLong() {
		// six cylinders, two together: the longest gap, 144, is under the ratio's 150
		assertEquals(RoughCause.UNEVEN, RoughCause.of(6, 6, new float[] {0, 144, 144, 144, 144, 144}));
	}

	@Test
	void theLimitsThemselvesAreNotBlamed() {
		// a degree apart is two firings, and a longest gap of exactly 1.25 times the even one is allowed
		assertEquals(RoughCause.LIGHT, RoughCause.of(6, 6, new float[] {1, 143, 144, 144, 144, 144}));
		assertEquals(RoughCause.LIGHT, RoughCause.of(4, 4, new float[] {225, 165, 165, 165}));
	}

	@Test
	void fewEvenCylindersAreBlamedOnTheCount() {
		assertEquals(RoughCause.FEW_CYLINDERS, RoughCause.of(1, 1, new float[0]));
		assertEquals(RoughCause.FEW_CYLINDERS, RoughCause.of(2, 2, new float[] {360, 360}));
	}

	@Test
	void anEvenMultiCylinderEngineNeedsMass() {
		assertEquals(RoughCause.LIGHT, RoughCause.of(4, 4, new float[] {180, 180, 180, 180}));
		// a little spacing error under the ratio is not blamed
		assertEquals(RoughCause.LIGHT, RoughCause.of(4, 4, new float[] {200, 160, 200, 160}));
	}
}
