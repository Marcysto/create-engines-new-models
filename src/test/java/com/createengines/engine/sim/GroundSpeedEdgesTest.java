package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Exact figures for the ground-speed shares a differential turns its sides at in a corner (the edges mutants hide in). */
class GroundSpeedEdgesTest {

	private static void assertSplit(double left, double right, DifferentialSplit.Split split) {
		assertEquals(left, split.left(), 1e-12);
		assertEquals(right, split.right(), 1e-12);
	}

	@Test
	void groundSpeedIsTheVelocityAlongTheRollDirection() {
		// roll (1, 2, 2) has length 3; velocity (3, 1, -2) along it is (3 + 2 - 4) / 3, and a length from squares added
		assertEquals(1d / 3, DifferentialSplit.groundSpeed(new double[] {3, 1, -2}, new double[] {1, 2, 2}), 1e-12);
		assertEquals(1d / 3, DifferentialSplit.groundSpeed(new double[] {-3, -1, 2}, new double[] {1, 2, 2}), 1e-12);
		// squares of mixed size and sign: a length of 3 only when every term is added
		assertEquals(4d, DifferentialSplit.groundSpeed(new double[] {0, 0, 6}, new double[] {-2, 1, 2}), 1e-12);
		assertEquals(0, DifferentialSplit.groundSpeed(new double[] {1, 2, 3}, new double[] {0, 0, 0}), 0);
	}

	@Test
	void aSideAtRestStillSteersWhenTheOtherMoves() {
		assertSplit(0, 2, DifferentialSplit.rolling(0, 1));
		assertSplit(2, 0, DifferentialSplit.rolling(1, 0));
	}

	@Test
	void theSpeedsAreAddedToTellWhetherTheBodyMoves() {
		// 0.3 and 0.5 add to 0.8 (moving) but differ by 0.2 (the least that steers is 0.2 added, not subtracted)
		assertSplit(0.75, 1.25, DifferentialSplit.rolling(0.3, 0.5));
		assertSplit(1.25, 0.75, DifferentialSplit.rolling(0.5, 0.3));
	}

	@Test
	void exactlyTheLeastGroundSpeedSteers() {
		assertSplit(0, 2, DifferentialSplit.rolling(0, DifferentialSplit.GROUND_MIN));
		assertSplit(1, 1, DifferentialSplit.rolling(0, DifferentialSplit.GROUND_MIN * 0.99));
	}
}
