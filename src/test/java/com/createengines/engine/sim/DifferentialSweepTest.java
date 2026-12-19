package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.engine.sim.DifferentialSplit.Split;

/** The differential laws swept over many loads, dials and speeds: what must hold for every one of them. */
class DifferentialSweepTest {

	private static final double[] LOADS = {0, 0.01, 0.5, 1, 3, 8, 8.001, 16, 256, 1e9};
	private static final double[] DIALS = {0, 0.25, 0.5, 0.99, 1};
	private static final double[] FRONTS = {0.3, 0.4, 0.5, 0.6, 0.7};

	@Test
	void noSideIsEverThrownPastTheSpeedLimitAtAnyInputSpeed() {
		Split[] worst = {new Split(2, DifferentialSplit.CREEP), new Split(DifferentialSplit.CREEP, 2), Split.EVEN};
		for (double limit : new double[] {256, 384, 512})
			for (double input = 1; input <= limit; input += 0.5)
				for (Split split : worst) {
					Split held = DifferentialSplit.capped(split, DifferentialSplit.ceiling(input, limit));
					assertTrue(held.left() * input <= limit && held.right() * input <= limit,
						input + " RPM under " + limit + ": " + held);
				}
	}

	@Test
	void theCapLeavesASplitWithinTheLimitAlone() {
		Split split = new Split(1.5, 0.5);
		for (double input = 1; input <= 256 / 1.5; input++)
			assertEquals(split, DifferentialSplit.capped(split, DifferentialSplit.ceiling(input, 256)), input + " RPM");
	}

	@Test
	void everySplitIsInWholeStepsWithinRange() {
		for (double l : LOADS)
			for (double r : LOADS)
				for (double dial : DIALS)
					for (double front : FRONTS)
						for (Split split : new Split[] {DifferentialSplit.split(l, r, dial, front),
							DifferentialSplit.viscous(l, r, front), DifferentialSplit.torsen(l, r, 1.5 + 3.5 * dial)})
							for (double share : new double[] {split.left(), split.right()}) {
								assertTrue(share >= DifferentialSplit.CREEP && share <= DifferentialSplit.MOST,
									l + " " + r + " " + dial + " " + front + ": " + split);
								assertEquals(share, DifferentialSplit.share(share), "A whole step");
							}
	}

	@Test
	void swappingTheSidesSwapsTheShares() {
		for (double l : LOADS)
			for (double r : LOADS)
				for (double dial : DIALS) {
					Split one = DifferentialSplit.split(l, r, dial);
					Split other = DifferentialSplit.split(r, l, dial);
					assertEquals(new Split(one.right(), one.left()), other, l + " " + r + " " + dial);
					Split torsen = DifferentialSplit.torsen(l, r, 3);
					assertEquals(new Split(torsen.right(), torsen.left()), DifferentialSplit.torsen(r, l, 3), l + " " + r);
				}
	}

	@Test
	void theSidesAlwaysShareTwiceTheInputButForRoundingAndTheCreep() {
		for (double l : LOADS)
			for (double r : LOADS)
				for (double dial : DIALS) {
					Split split = DifferentialSplit.split(l, r, dial);
					assertEquals(2, split.left() + split.right(), 2 * DifferentialSplit.STEP, l + " " + r + " " + dial);
				}
	}

	@Test
	void settlingIsStableAndNeverLeavesALockWaiting() {
		for (double l : LOADS)
			for (double r : LOADS) {
				Split wanted = DifferentialSplit.split(l, r, 0);
				Split settled = DifferentialSplit.settle(Split.EVEN, wanted);
				assertEquals(settled, DifferentialSplit.settle(settled, wanted), "Asked twice, nothing more moves");
				assertEquals(Split.EVEN, DifferentialSplit.settle(settled, Split.EVEN));
			}
	}

	@Test
	void anEvenlySharedOutputIsNeverAskedOfAnEnginePastWhatItOffers() {
		for (double a : LOADS)
			for (double b : LOADS)
				for (double share : FRONTS) {
					double capacity = DifferentialSum.outputCapacity(a, b, share);
					// Loaded to the output's capacity, each engine's part is within its own
					assertTrue(capacity * share <= a * (1 + 1e-12), a + " " + b + " " + share);
					assertTrue(capacity * (1 - share) <= b * (1 + 1e-12), a + " " + b + " " + share);
					double asked = DifferentialSum.engineLoad(capacity, a, share) + DifferentialSum.engineLoad(capacity, b, 1 - share);
					assertEquals(capacity, asked, capacity * 1e-9, "Between them they carry it all");
				}
	}

	@Test
	void oneEngineAtBothSidesOffersItsCapacityOnce() {
		for (double whole : LOADS)
			for (double share : FRONTS) {
				double capacity = DifferentialSum.outputCapacity(whole * share, whole * (1 - share), share);
				assertEquals(whole, capacity, whole * 1e-9, whole + " " + share);
			}
	}
}
