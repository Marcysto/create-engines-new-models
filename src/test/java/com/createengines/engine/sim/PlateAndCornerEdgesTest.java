package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Edges of the plate staleness check (a changed rpmScale is not a changed engine) and the corner split with no load. */
class PlateAndCornerEdgesTest {

	@Test
	void anUnscaledPlateAgainstAScaledOneComparesTheRawTorque() {
		PlateFigures plain = new PlateFigures(100, 3000, 50, 4000, 0);
		assertFalse(PlateClass.stale(plain, new PlateFigures(100, 3000, 50, 4000, 2)));
		assertFalse(PlateClass.stale(new PlateFigures(100, 3000, 50, 4000, 2), plain));
	}

	@Test
	void aScaleChangeIsNotAChangedEngineWhenTheTorquePerRpmHolds() {
		assertFalse(PlateClass.stale(new PlateFigures(100, 3000, 50, 4000, 2), new PlateFigures(50, 3000, 50, 4000, 4)));
		assertFalse(PlateClass.stale(new PlateFigures(50, 3000, 50, 4000, 4), new PlateFigures(100, 3000, 50, 4000, 2)));
		assertTrue(PlateClass.stale(new PlateFigures(100, 3000, 50, 4000, 2), new PlateFigures(100, 3000, 50, 4000, 4)));
	}

	@Test
	void aCornerWithNothingLoadedStillTurnsTheSidesAtTheirGroundSpeeds() {
		DifferentialSplit.Split split = DifferentialSplit.viscous(0, 0, 0.5, 1.2, 0.8);
		assertTrue(Double.isFinite(split.left()) && Double.isFinite(split.right()));
		assertEquals(1.1875, split.left(), 1e-9);
		assertEquals(0.8125, split.right(), 1e-9);
	}
}
