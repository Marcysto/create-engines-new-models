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
	void aViscousCouplingPullsALosingAxleBackTowardEvenInACorner() {
		// The rear lost its load: the coupling grips, so the split sits nearer even than the rolling shares alone
		Split rolling = DifferentialSplit.rolling(11, 9);
		Split s = DifferentialSplit.viscous(8, 0.5, 0.5, 11, 9);
		assertTrue(Math.abs(s.left() - 1) < Math.abs(rolling.left() - 1), s + " vs rolling " + rolling);
		assertTrue(s.left() > s.right(), "the corner is still let through: " + s);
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
