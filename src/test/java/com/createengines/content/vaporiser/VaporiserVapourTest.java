package com.createengines.content.vaporiser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VaporiserVapourTest {

	@Test
	void emptyDrumShedsNothingAndAFullerOneShedsMore() {
		assertEquals(0, VaporiserVapour.perTick(0, true));
		assertEquals(0, VaporiserVapour.perTick(0, false));
		assertTrue(VaporiserVapour.perTick(0.01f, false) > 0);
		assertTrue(VaporiserVapour.perTick(1, false) > VaporiserVapour.perTick(0.2f, false));
	}

	@Test
	void sprayingPoursHeavierThanIdling() {
		assertEquals(VaporiserVapour.perTick(0.5f, false) * VaporiserVapour.SPRAY_FACTOR, VaporiserVapour.perTick(0.5f, true), 1e-6);
	}

	@Test
	void neverNegativeOrNonFiniteAndCountAveragesTheRate() {
		float[] odd = {Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -3, 0, 1, 7, Float.MAX_VALUE};
		for (float f : odd)
			for (boolean on : new boolean[] {true, false}) {
				float rate = VaporiserVapour.perTick(f, on);
				assertTrue(Float.isFinite(rate) && rate >= 0, f + " -> " + rate);
			}
		int total = 0;
		for (int i = 0; i < 1000; i++)
			total += VaporiserVapour.count(0.4f, i / 1000f);
		assertEquals(400, total);
		assertEquals(2, VaporiserVapour.count(2, 0.99f));
		assertEquals(0, VaporiserVapour.count(Float.NaN, 0));
	}
}
