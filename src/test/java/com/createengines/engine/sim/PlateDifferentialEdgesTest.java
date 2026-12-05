package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Exact edges of the 2.8 code (Maker's Plate class and figures, the differential, the dynamometer's rating window) and a few
 * older ones (soot share, dyno comparison), each
 * pinned at the value where a comparison flips, so a boundary slip shows (the mutation gate, SMOKE.md).
 */
class PlateDifferentialEdgesTest {

	@Test
	void noPowerOrNoTorqueRatesNothing() {
		assertEquals(0, PlateClass.rating(0, 5));
		assertEquals(0, PlateClass.rating(5, 0));
	}

	@Test
	void theLowestRatingIsClassDAndOneUnderHasNoBadge() {
		assertSame(PlateClass.Tier.D, PlateClass.tier(PlateClass.MIN_RATING));
		assertNull(PlateClass.tier(PlateClass.MIN_RATING - 1));
		assertEquals("[ D 100 ]", PlateClass.badge(PlateClass.MIN_RATING));
		assertEquals("", PlateClass.badge(PlateClass.MIN_RATING - 1));
		for (PlateClass.Tier tier : PlateClass.Tier.values())
			assertSame(tier, PlateClass.tier(tier.from), tier + " starts at its own figure");
	}

	@Test
	void aStampIsStaleOnlyPastTheShareNotAtIt() {
		// 2% of 50 is exactly 1: a move of exactly that is not yet stale
		PlateFigures stamped = new PlateFigures(10, 64, 50, 128);
		assertFalse(PlateClass.stale(stamped, new PlateFigures(10, 64, 51, 128)));
		assertTrue(PlateClass.stale(stamped, new PlateFigures(10, 64, 52, 128)));
	}

	@Test
	void aCurveWithTorqueButNoSpeedIsNotStamped() {
		assertNull(PlateFigures.of(new float[] {0, 0}, new float[] {5, 5}));
	}

	@Test
	void aStillInputLeavesTheMostShareEvenWithNoLimit() {
		assertEquals(DifferentialSplit.MOST, DifferentialSplit.ceiling(0, 0));
	}

	@Test
	void aHangingWheelCountsSixteenTimesItsMountWhenThatIsMore() {
		assertEquals(100 * DifferentialSplit.AIRBORNE_FACTOR, DifferentialSplit.airborneStress(100, 0), 1e-9);
	}

	@Test
	void theRatingWindowIncludesTheSpeedItIsAskedAt() {
		double[] curve = {1, 3};
		double[] smooth = {0, 0};
		assertEquals(3, Dynamometer.peakTorque(curve, 32), 1e-9);
		assertEquals(3, Dynamometer.ratedTorque(curve, smooth, 32), 1e-9);
	}

	@Test
	void anEngineAtTheCrawlFloorIsNotJudgedByTheSpeedBelowIt() {
		// The crawl point is big and rough; at exactly the floor it is left out, so nothing is lost to roughness
		assertEquals(0, Dynamometer.roughnessLoss(new double[] {10, 5}, new double[] {1, 0}, Dynamometer.CRAWL_RPM), 1e-9);
	}

	@Test
	void aCurveLongerThanTheSpeedTableStopsAtItsEnd() {
		// One point past the last measured speed: the window must stop at the table's end, not read past it
		double[] curve = new double[30];
		double[] ripples = new double[30];
		java.util.Arrays.fill(curve, 2);
		curve[29] = 9;
		assertEquals(2, Dynamometer.peakTorque(curve, 1e9), 1e-9);
		assertEquals(2, Dynamometer.ratedTorque(curve, ripples, 1e9), 1e-9);
		assertEquals(0, Dynamometer.roughnessLoss(curve, ripples, 1e9), 1e-9);
	}

	@Test
	void theBestTorqueMustBeAboveNothing() {
		// The best power is at a backwards point; the best torque is exactly zero, which is not worth stamping
		assertNull(PlateFigures.of(new float[] {5, -3}, new float[] {0, -2}));
	}

	@Test
	void anEngineWithNoHeadsOnAnyRunCatchesNothing() {
		assertEquals(0, SootCollector.share(10, 1, 0, 1f, 1), 1e-9);
	}

	@Test
	void aTieForPeakPowerKeepsTheSlowerSpeed() {
		// Both points make 64: the first, slower one stays the peak, so the peak has not moved
		RunComparison tie = RunComparison.between(new float[] {32, 64}, new float[] {2, 0.5f}, new float[] {32, 64},
			new float[] {2, 1});
		assertEquals(0, tie.peakShift(), 1e-6);
	}
}
