package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The faint glow of an exhaust pipe on a run hotter than it takes (2.8): when it lights, when it goes out, and the Hi-flow margin. */
class ManifoldHeatTest {

	@Test
	void aHiFlowPipeTakesHalfAsMuchAgain() {
		assertEquals(ManifoldHeat.LIMIT * 1.5, ManifoldHeat.limit(true), 1e-12);
		double between = ManifoldHeat.LIMIT * 1.2;
		assertTrue(ManifoldHeat.hot(between, false, false), "a standard pipe glows");
		assertFalse(ManifoldHeat.hot(between, true, false), "a Hi-flow one on the same run does not");
	}

	@Test
	void aNaturallyAspiratedCylinderAtSpeedDoesNotGlow() {
		// About 3 heat a second per cylinder at speed (HeatRecovery: six for two cylinders, twenty for seven)
		assertFalse(ManifoldHeat.hot(HeatRecovery.KINDLED / 2, false, false));
		assertFalse(ManifoldHeat.hot(HeatRecovery.SEETHING / 7, false, false));
	}

	@Test
	void aGlowHoldsUntilTheHeatFallsClearlyBelowTheLimit() {
		double limit = ManifoldHeat.limit(false);
		assertFalse(ManifoldHeat.hot(limit, false, false), "at the limit it has not lit");
		assertTrue(ManifoldHeat.hot(limit * 1.01, false, false));
		assertTrue(ManifoldHeat.hot(limit * 0.9, false, true), "held just under the limit");
		assertFalse(ManifoldHeat.hot(limit * 0.8, false, true), "out once well under it");
	}

	@Test
	void theEdgesOfTheGlow() {
		assertFalse(ManifoldHeat.glows(1, false), "exactly at the limit does not light it");
		assertTrue(ManifoldHeat.glows(ManifoldHeat.HOLD, true), "exactly at the hold keeps it lit");
		assertFalse(ManifoldHeat.glows(Math.nextDown(ManifoldHeat.HOLD), true));
	}

	@Test
	void noHeatIsNoLoad() {
		assertEquals(0, ManifoldHeat.load(0, false));
		assertEquals(0, ManifoldHeat.load(-3, true));
	}
}
