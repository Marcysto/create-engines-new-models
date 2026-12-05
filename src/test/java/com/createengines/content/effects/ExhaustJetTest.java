package com.createengines.content.effects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Exhaust leaves a pipe at real speeds and the air stops it within a block or two, sooner for a lone puff than a jet. */
class ExhaustJetTest {

	/** Blocks a tick in metres a second. */
	private static final float MS = 20;

	@Test
	void leavesAtRealSpeeds() {
		float idle = ExhaustJet.exitSpeed(0.1f, 0);
		float flatOut = ExhaustJet.exitSpeed(1, 1);
		assertTrue(idle * MS > 2.5 && idle * MS < 5, "idle: " + idle * MS + " m/s");
		assertTrue(flatOut * MS > 13 && flatOut * MS < 17, "flat out: " + flatOut * MS + " m/s");
		assertTrue(ExhaustJet.exitSpeed(1, 0.5f) > ExhaustJet.exitSpeed(0.5f, 0.5f), "faster when turning faster");
		assertTrue(ExhaustJet.exitSpeed(0.5f, 1) > ExhaustJet.exitSpeed(0.5f, 0), "faster when working harder");
		assertEquals(ExhaustJet.exitSpeed(1, 1.1f), ExhaustJet.exitSpeed(5, 9), 1e-6f, "held to its range");
		assertEquals(ExhaustJet.IDLE, ExhaustJet.exitSpeed(Float.NaN, Float.NaN), 1e-6f, "nothing odd from NaN");
	}

	@Test
	void puffsAtFewFiringsJetAtMany() {
		assertEquals(ExhaustJet.PUFF_DECAY, ExhaustJet.decay(1), 1e-6f);
		assertEquals(ExhaustJet.JET_DECAY, ExhaustJet.decay(40), 1e-6f);
		float between = ExhaustJet.decay(6);
		assertTrue(between < ExhaustJet.PUFF_DECAY && between > ExhaustJet.JET_DECAY, "eases between: " + between);
		// A single at 60 RPM fires once every two seconds; a six at 256 RPM through one pipe almost thirteen times a second
		assertEquals(0.5f, ExhaustJet.firingsPerSecond(1, 60, 1), 1e-6f);
		assertEquals(12.8f, ExhaustJet.firingsPerSecond(6, -256, 1), 1e-4f);
		assertEquals(6.4f, ExhaustJet.firingsPerSecond(6, 256, 2), 1e-4f, "shared over two pipes");
		assertEquals(0, ExhaustJet.firingsPerSecond(4, 100, 0) - 4 * 100 / 120f, 1e-4f, "no pipe counts as one");
	}

	@Test
	void keepsItsSpeedThroughTheCoreThenSlows() {
		float exit = 0.5f;
		assertEquals(exit * 0.4f, ExhaustJet.distance(exit, 3, 0.4f), 1e-6f, "straight on inside the core");
		float last = Float.MAX_VALUE;
		for (int age = 0; age < 60; age++) {
			float step = ExhaustJet.step(exit, 3, age);
			assertTrue(step <= last + 1e-6f && step <= exit + 1e-6f, "never speeds up, at " + age);
			last = step;
		}
		assertEquals(0, ExhaustJet.step(exit, 3, 200), "spent long before ten seconds");
		assertEquals(0, ExhaustJet.distance(0, 3, 10));
		assertEquals(0, ExhaustJet.distance(exit, 3, -1));
	}

	@Test
	void theAirStopsItWithinABlockOrTwo() {
		// A puff blown out flat out has gone about a block and a half in two seconds, one at idle about a block
		float flatOut = ExhaustJet.exitSpeed(1, 1);
		float puff = ExhaustJet.distance(flatOut, ExhaustJet.PUFF_DECAY, 40);
		assertTrue(puff > 1 && puff < 2.2f, "flat-out puff: " + puff);
		float idlePuff = ExhaustJet.distance(ExhaustJet.exitSpeed(0.1f, 0), ExhaustJet.PUFF_DECAY, 40);
		assertTrue(idlePuff > 0.6f && idlePuff < puff, "idle puff: " + idlePuff);
		// A steady jet carries further, as a hand held behind a running exhaust feels
		float jet = ExhaustJet.distance(flatOut, ExhaustJet.JET_DECAY, 40);
		assertTrue(jet > puff * 2 && jet < 7, "jet: " + jet);
		// Most of the way is covered at once: the first tick goes further than the next ten
		assertTrue(ExhaustJet.distance(flatOut, ExhaustJet.PUFF_DECAY, 1) > ExhaustJet.distance(flatOut, ExhaustJet.PUFF_DECAY, 11)
			- ExhaustJet.distance(flatOut, ExhaustJet.PUFF_DECAY, 1), "fast out, then hangs");
	}
}
