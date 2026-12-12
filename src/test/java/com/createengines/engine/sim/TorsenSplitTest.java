package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The torque-sensing differential's law: locked within the bias ratio, letting a side go smoothly past it. */
class TorsenSplitTest {

	@Test
	void equalLoadsAreLockedAndEven() {
		assertEquals(1, DifferentialSplit.torsenBias(8, 8, 3));
		assertEquals(DifferentialSplit.Split.EVEN, DifferentialSplit.torsen(8, 8, 3));
	}

	@Test
	void ratioWithinTheBiasRatioStaysLocked() {
		assertEquals(1, DifferentialSplit.torsenBias(1, 3, 3));
		assertEquals(1, DifferentialSplit.torsenBias(3, 1, 3));
		assertEquals(DifferentialSplit.Split.EVEN, DifferentialSplit.torsen(1, 2.9, 3));
	}

	@Test
	void pastTheBiasRatioTheBiasFallsAsTbrOverRatio() {
		assertEquals(0.5, DifferentialSplit.torsenBias(1, 6, 3), 1e-12);
		assertEquals(0.5, DifferentialSplit.torsenBias(6, 1, 3), 1e-12);
		assertEquals(0.25, DifferentialSplit.torsenBias(1, 12, 3), 1e-12);
	}

	@Test
	void theBiasNeverRisesAsOneSideLosesItsLoad() {
		double last = 1;
		for (double light = 8; light >= 0.05; light /= 1.3) {
			double bias = DifferentialSplit.torsenBias(light, 8, 3);
			assertTrue(bias <= last + 1e-12, "bias rose at light load " + light);
			last = bias;
		}
	}

	@Test
	void theLoosenedSideTurnsFasterAndTheGrippySideSlower() {
		DifferentialSplit.Split s = DifferentialSplit.torsen(1, 6, 3);
		assertTrue(s.left() > 1, "lighter (left) side should spin up: " + s);
		assertTrue(s.right() < 1, "heavier (right) side should slow: " + s);
		assertTrue(s.slip() > 0);
	}

	@Test
	void aSideWithNoLoadIsLetGoFullyLikeAnOpenDifferential() {
		assertEquals(0, DifferentialSplit.torsenBias(0, 5, 3));
		assertEquals(DifferentialSplit.split(0, 5, 0), DifferentialSplit.torsen(0, 5, 3));
		assertEquals(DifferentialSplit.split(5, 0, 0), DifferentialSplit.torsen(5, 0, 3));
	}

	@Test
	void noLoadAtAllIsLockedAndEven() {
		assertEquals(1, DifferentialSplit.torsenBias(0, 0, 3));
		assertEquals(DifferentialSplit.Split.EVEN, DifferentialSplit.torsen(0, 0, 3));
	}

	@Test
	void aHigherBiasRatioHoldsAWiderLoadGapLocked() {
		double lowTbr = DifferentialSplit.torsenBias(1, 4, DifferentialSplit.MIN_TBR);
		double highTbr = DifferentialSplit.torsenBias(1, 4, DifferentialSplit.MAX_TBR);
		assertTrue(lowTbr < 1);
		assertEquals(1, highTbr);
	}

	@Test
	void theBiasRatioIsHeldToItsRange() {
		assertEquals(DifferentialSplit.torsenBias(1, 10, DifferentialSplit.MIN_TBR), DifferentialSplit.torsenBias(1, 10, 0.2));
		assertEquals(DifferentialSplit.torsenBias(1, 10, DifferentialSplit.MAX_TBR), DifferentialSplit.torsenBias(1, 10, 99));
		assertEquals(DifferentialSplit.torsenBias(1, 10, DifferentialSplit.MIN_TBR), DifferentialSplit.torsenBias(1, 10, Double.NaN));
		assertEquals(DifferentialSplit.torsenBias(1, 10, DifferentialSplit.MIN_TBR),
			DifferentialSplit.torsenBias(1, 10, Double.NEGATIVE_INFINITY));
	}

	@Test
	void nonFiniteAndNegativeLoadsReadAsNoLoad() {
		assertEquals(DifferentialSplit.torsen(0, 5, 3), DifferentialSplit.torsen(Double.NaN, 5, 3));
		assertEquals(DifferentialSplit.torsen(0, 5, 3), DifferentialSplit.torsen(-4, 5, 3));
		assertEquals(DifferentialSplit.Split.EVEN, DifferentialSplit.torsen(Double.NaN, Double.POSITIVE_INFINITY, 3));
	}

	@Test
	void aHugeRatioDoesNotOverflowTheBias() {
		double bias = DifferentialSplit.torsenBias(Double.MIN_VALUE, Double.MAX_VALUE, 3);
		assertEquals(0, bias);
	}

	@Test
	void aWheelHangingInTheAirGivesTheGrippySideAlmostNothing() {
		// A grounded wheel at 16 against one counted as AIRBORNE_TORQUE: the ratio is far past any bias ratio
		double bias = DifferentialSplit.torsenBias(16, DifferentialSplit.AIRBORNE_TORQUE, DifferentialSplit.MAX_TBR);
		assertTrue(bias < 1);
		DifferentialSplit.Split s = DifferentialSplit.torsen(16, DifferentialSplit.AIRBORNE_TORQUE, DifferentialSplit.MAX_TBR);
		assertTrue(s.right() < 0.5, "the hanging side should get little: " + s);
	}
}
