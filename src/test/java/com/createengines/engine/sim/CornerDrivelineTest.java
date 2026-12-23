package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.engine.sim.DifferentialSplit.Split;

/** The Torsen and the viscous (Center) differential through a corner: they hold the sides to the rolling speeds. */
class CornerDrivelineTest {

	@Test
	void rollingSharesAreTheGroundSpeedsOverTheirMean() {
		Split s = DifferentialSplit.rolling(12, 8);
		assertEquals(1.2, s.left(), 1e-9);
		assertEquals(0.8, s.right(), 1e-9);
	}

	@Test
	void rollingIsEvenWhenUnknownOrAtRest() {
		assertEquals(Split.EVEN, DifferentialSplit.rolling(Double.NaN, 8));
		assertEquals(Split.EVEN, DifferentialSplit.rolling(-1, 8));
		assertEquals(Split.EVEN, DifferentialSplit.rolling(0.05, 0.05));
		assertEquals(Split.EVEN, DifferentialSplit.rolling(Double.POSITIVE_INFINITY, 1));
	}

	@Test
	void aTorsenWithBalancedLoadsLetsACornerThrough() {
		// Equal loads are inside any bias ratio: it used to lock, so the inner wheel scrubbed. Now it rolls.
		Split s = DifferentialSplit.torsen(8, 8, 3, 11.5, 8.5);
		assertTrue(s.left() > 1 && s.right() < 1, "outside faster, inside slower: " + s);
		assertEquals(11.5 / 8.5, s.left() / s.right(), 0.1);
		assertEquals(2.0, s.left() + s.right(), 0.1);
	}

	@Test
	void aTorsenStraightOnOrWithNoGroundReadingIsWhatItWas() {
		for (double[] loads : new double[][] {{8, 8}, {8, 4}, {8, 1}, {8, 0}, {0, 0}, {1, 20}}) {
			Split plain = DifferentialSplit.torsen(loads[0], loads[1], 3);
			assertEquals(plain, DifferentialSplit.torsen(loads[0], loads[1], 3, Double.NaN, Double.NaN), "unknown");
			assertEquals(plain, DifferentialSplit.torsen(loads[0], loads[1], 3, 0, 0), "at rest");
			if (loads[0] == loads[1])
				assertEquals(plain, DifferentialSplit.torsen(loads[0], loads[1], 3, 9, 9), "straight and balanced");
		}
	}

	@Test
	void aTorsenStillLetsGoOfASideThatLosesItsLoadInACorner() {
		// Left carries nothing: the bias is 0, the loads decide, and the grippy right side is not held back by the corner
		Split s = DifferentialSplit.torsen(0, 8, 3, 8.5, 11.5);
		assertEquals(DifferentialSplit.torsen(0, 8, 3), s);
	}

	@Test
	void aTorsenBlendsFromRollingToTheLoadsAsTheRatioPassesTheBias() {
		// The ratio 6 past a bias ratio of 3 gives a bias of a half: between the rolling shares and the open ones
		Split rolling = DifferentialSplit.rolling(11.5, 8.5);
		Split open = DifferentialSplit.split(1, 6, 0);
		Split s = DifferentialSplit.torsen(1, 6, 3, 11.5, 8.5);
		assertEquals(DifferentialSplit.share((rolling.left() + open.left()) / 2), s.left(), 1e-9);
		assertEquals(DifferentialSplit.share((rolling.right() + open.right()) / 2), s.right(), 1e-9);
	}

	@Test
	void aViscousCouplingHoldsTheAxlesToTheirRollingSpeedsInACorner() {
		// An even torque split with equal loads: the coupling has nothing to grip, so the axles roll at their own speeds
		Split s = DifferentialSplit.viscous(8, 8, 0.5, 8.4, 7.6);
		assertTrue(s.left() > 1 && s.right() < 1, "the outer axle turns faster: " + s);
	}

	@Test
	void aViscousCouplingWithNoGroundReadingIsWhatItWas() {
		for (double[] loads : new double[][] {{8, 8}, {8, 2}, {1, 12}, {0, 8}, {0, 0}}) {
			for (double front : new double[] {0.3, 0.5, 0.7}) {
				Split plain = DifferentialSplit.viscous(loads[0], loads[1], front);
				assertEquals(plain, DifferentialSplit.viscous(loads[0], loads[1], front, Double.NaN, 5), "unknown");
				assertEquals(plain, DifferentialSplit.viscous(loads[0], loads[1], front, 0.01, 0.01), "at rest");
			}
		}
	}

	@Test
	void theTorqueSplitStillCountsStraightOnAndInACorner() {
		// Straight on (equal ground speeds) it is just what it is at rest; in a corner the dial still tilts the split
		assertEquals(DifferentialSplit.viscous(8, 8, 0.7), DifferentialSplit.viscous(8, 8, 0.7, 9, 9));
		Split even = DifferentialSplit.viscous(8, 8, 0.5, 9.5, 8.5);
		Split tilted = DifferentialSplit.viscous(8, 8, 0.7, 9.5, 8.5);
		assertTrue(tilted.left() > even.left(), tilted + " vs " + even);
		assertTrue(tilted.left() > tilted.right(), "the corner is still let through: " + tilted);
	}

	@Test
	void aViscousCornerKeepsTheSidesSummingToTwice() {
		Split s = DifferentialSplit.viscous(8, 8, 0.5, 9.5, 8.5);
		assertEquals(2.0, s.left() + s.right(), DifferentialSplit.STEP);
	}

	@Test
	void aViscousCornerAddsTheCornerToWhatTheLoadsAsk() {
		// Equal loads ask for even; the corner then moves the sides by their rolling difference
		Split s = DifferentialSplit.viscous(8, 8, 0.5, 11, 9);
		assertEquals(DifferentialSplit.rolling(11, 9).left(), s.left(), DifferentialSplit.STEP);
	}

	@Test
	void noPreloadIsTheTorsenItWas() {
		for (double[] loads : new double[][] {{8, 8}, {8, 4}, {8, 1}, {8, 0}, {0, 0}, {1, 20}}) {
			assertEquals(DifferentialSplit.torsen(loads[0], loads[1], 3), DifferentialSplit.torsen(loads[0], loads[1], 3, 0, Double.NaN, Double.NaN));
			assertEquals(DifferentialSplit.torsenBias(loads[0], loads[1], 3), DifferentialSplit.torsenBias(loads[0], loads[1], 3, 0));
			assertEquals(DifferentialSplit.torsen(loads[0], loads[1], 3, 11, 9), DifferentialSplit.torsen(loads[0], loads[1], 3, 0, 11, 9));
		}
	}

	@Test
	void aPreloadKeepsASmallDifferenceFromMovingTheBias() {
		// Loads of 1 and 4 are past a ratio of 3; a preload of 4 makes them 5 and 8, within it: held locked
		assertTrue(DifferentialSplit.torsenBias(1, 4, 3) < 1);
		assertEquals(1, DifferentialSplit.torsenBias(1, 4, 3, 4));
		assertEquals(DifferentialSplit.Split.EVEN, DifferentialSplit.torsen(1, 4, 3, 4, Double.NaN, Double.NaN));
	}

	@Test
	void aPreloadStillLetsGoOfABigDifference() {
		double bias = DifferentialSplit.torsenBias(0, 256, 3, 16);
		assertTrue(bias < 0.5, "an airborne wheel is still let go: " + bias);
		var s = DifferentialSplit.torsen(256, 0, 3, 16, Double.NaN, Double.NaN);
		assertTrue(s.left() < 1 && s.right() > 1, s.toString());
	}

	@Test
	void preloadIsHeldInRangeAndSurvivesHostileInput() {
		assertEquals(DifferentialSplit.torsenBias(2, 9, 3, DifferentialSplit.MAX_PRELOAD), DifferentialSplit.torsenBias(2, 9, 3, 1e9));
		assertEquals(DifferentialSplit.torsenBias(2, 9, 3, 0), DifferentialSplit.torsenBias(2, 9, 3, -5));
		assertEquals(DifferentialSplit.torsenBias(2, 9, 3, 0), DifferentialSplit.torsenBias(2, 9, 3, Double.NaN));
		double[] values = {0, 1, 8, 1e9, Double.NaN, Double.POSITIVE_INFINITY, -4};
		for (double l : values)
			for (double r : values)
				for (double p : values) {
					double bias = DifferentialSplit.torsenBias(l, r, 3, p);
					assertTrue(bias >= 0 && bias <= 1, l + " " + r + " " + p + " " + bias);
					var s = DifferentialSplit.torsen(l, r, 3, p, 9, 11);
					assertTrue(s.left() >= DifferentialSplit.CREEP && s.right() <= DifferentialSplit.MOST, s.toString());
				}
	}

	@Test
	void everyCornerSplitStaysInRangeAndFiniteUnderHostileInput() {
		double[] values = {0, 1e-9, 0.5, 1, 8, 1e9, Double.NaN, Double.POSITIVE_INFINITY, -4};
		for (double l : values)
			for (double r : values)
				for (double gl : values)
					for (double gr : values) {
						for (Split s : new Split[] {DifferentialSplit.torsen(l, r, 3, gl, gr),
							DifferentialSplit.viscous(l, r, 0.4, gl, gr)}) {
							assertTrue(s.left() >= DifferentialSplit.CREEP && s.left() <= DifferentialSplit.MOST, s.toString());
							assertTrue(s.right() >= DifferentialSplit.CREEP && s.right() <= DifferentialSplit.MOST, s.toString());
						}
					}
	}
}
