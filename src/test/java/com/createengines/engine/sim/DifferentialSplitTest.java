package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DifferentialSplitTest {

	@Test
	void equalLoadsTurnBothSidesAtTheInputWhateverTheBias() {
		for (double bias : new double[] {0, 0.5, 1}) {
			DifferentialSplit.Split s = DifferentialSplit.split(8, 8, bias);
			assertEquals(1, s.left());
			assertEquals(1, s.right());
			assertEquals(0, s.slip());
		}
	}

	@Test
	void noLoadsAtAllTurnBothSidesAtTheInput() {
		assertEquals(DifferentialSplit.Split.EVEN, DifferentialSplit.split(0, 0, 0));
	}

	@Test
	void openSendsTheSpeedToTheLighterSide() {
		DifferentialSplit.Split s = DifferentialSplit.split(1, 3, 0);
		// Twice the input, shared inversely to the loads: three quarters of it to the light side
		assertEquals(1.5, s.left());
		assertEquals(0.5, s.right());
		assertEquals(1, s.slip());
	}

	@Test
	void openGivesBothSidesTheSameTorque() {
		// Torque out is load times share; the same on both sides while neither is clamped
		DifferentialSplit.Split s = DifferentialSplit.split(2, 6, 0);
		assertEquals(2 * s.left(), 6 * s.right(), 1e-12);
	}

	@Test
	void openWithOneSideUnloadedSpinsItAtTwiceTheInputAndTheOtherCreeps() {
		DifferentialSplit.Split s = DifferentialSplit.split(0, 10, 0);
		assertEquals(DifferentialSplit.MOST, s.left());
		assertEquals(DifferentialSplit.CREEP, s.right());
	}

	@Test
	void lockedTurnsBothSidesAtTheInputLikeAShaft() {
		DifferentialSplit.Split s = DifferentialSplit.split(0, 10, 1);
		assertEquals(1, s.left());
		assertEquals(1, s.right());
	}

	@Test
	void limitedSlipLiesBetweenOpenAndLocked() {
		DifferentialSplit.Split open = DifferentialSplit.split(0, 10, 0);
		DifferentialSplit.Split half = DifferentialSplit.split(0, 10, 0.5);
		DifferentialSplit.Split locked = DifferentialSplit.split(0, 10, 1);
		assertEquals(1.5, half.left());
		assertEquals(0.5, half.right());
		assertTrue(open.slip() > half.slip() && half.slip() > locked.slip());
	}

	@Test
	void sharesComeInWholeSteps() {
		DifferentialSplit.Split s = DifferentialSplit.split(1, 2, 0.1);
		assertEquals(0, s.left() % DifferentialSplit.STEP);
		assertEquals(0, s.right() % DifferentialSplit.STEP);
		// A load that wavers a little leaves the split where it was
		assertEquals(s, DifferentialSplit.split(1.001, 2, 0.1));
	}

	@Test
	void hostileLoadsAndBiasAreTreatedAsNothing() {
		assertEquals(DifferentialSplit.Split.EVEN, DifferentialSplit.split(Double.NaN, -5, Double.NaN));
		// An endless load reads as none, as an unloaded side
		assertEquals(DifferentialSplit.MOST, DifferentialSplit.split(Double.POSITIVE_INFINITY, 1, 0).left());
		assertEquals(1, DifferentialSplit.split(0, 10, 7).left());
		assertEquals(DifferentialSplit.MOST, DifferentialSplit.split(0, 10, -7).left());
	}

	@Test
	void shareIsRoundedAndKeptInRange() {
		assertEquals(DifferentialSplit.CREEP, DifferentialSplit.share(0));
		assertEquals(DifferentialSplit.CREEP, DifferentialSplit.share(-3));
		assertEquals(DifferentialSplit.MOST, DifferentialSplit.share(9));
		assertEquals(1, DifferentialSplit.share(Double.NaN));
		assertEquals(0.5, DifferentialSplit.share(0.51));
	}

	@Test
	void ceilingKeepsTheFastSideUnderCreatesLimit() {
		// 256 max, 200 input: 1.28 of the input at most, rounded down to a step
		double ceiling = DifferentialSplit.ceiling(200, 256);
		assertTrue(ceiling * 200 <= 256);
		assertEquals(1.25, ceiling);
		assertEquals(DifferentialSplit.MOST, DifferentialSplit.ceiling(64, 256));
		assertEquals(DifferentialSplit.MOST, DifferentialSplit.ceiling(0, 256));
		assertEquals(DifferentialSplit.MOST, DifferentialSplit.ceiling(Double.NaN, 256));
		assertEquals(DifferentialSplit.CREEP, DifferentialSplit.ceiling(100_000, 256));
		assertEquals(DifferentialSplit.ceiling(-200, 256), ceiling);
	}
}
