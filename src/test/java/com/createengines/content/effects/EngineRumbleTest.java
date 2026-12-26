package com.createengines.content.effects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The close-range rumble: felt beside a big slow engine under load, a diesel most, not felt from a small, fast, stopped or
 * distant one, the strongest engine and not the sum, nothing with Distortion Effects at 0, and never past its few tenths
 * of a degree. Pure Java.
 */
class EngineRumbleTest {

	/** A V12 diesel at idle speed, under full load, standing against it. */
	private static float bigDiesel(double distance) {
		return EngineRumble.strength(distance, true, 12, 200, 1, 0.4f, true);
	}

	@Test
	void thePlayersStrengthScalesTheShake() {
		float roll = EngineRumble.roll(1, 0.3);
		assertEquals(roll, EngineRumble.adjusted(roll, 1), 0, "1 is how it always shook");
		assertEquals(roll * 3, EngineRumble.adjusted(roll, 3), 1e-6);
		for (double none : new double[] {0, -2, Double.NaN, Double.POSITIVE_INFINITY})
			assertEquals(0, EngineRumble.adjusted(roll, none), 0);
		assertEquals(0, EngineRumble.adjusted(Float.NaN, 1), 0);
	}

	@Test
	void aBigSlowDieselUnderLoadIsFeltInFull() {
		assertEquals(1, bigDiesel(1), 1e-6);
	}

	@Test
	void itFadesWithDistanceAndIsGoneAtItsReach() {
		float before = 2;
		for (double d = 0; d <= EngineRumble.REACH + 2; d += 0.25) {
			float now = bigDiesel(d);
			assertTrue(now <= before, "Stronger at " + d + " blocks than nearer");
			before = now;
		}
		assertEquals(0, bigDiesel(EngineRumble.REACH));
		assertEquals(0, bigDiesel(40));
	}

	@Test
	void smallFastStoppedOrLightEnginesAreFeltLess() {
		assertEquals(0, EngineRumble.strength(1, false, 12, 200, 1, 0.4f, true), "a stopped engine");
		assertEquals(0, EngineRumble.strength(1, true, 2, 200, 1, 0.4f, true), "a twin");
		assertEquals(0, EngineRumble.strength(1, true, 12, 1000, 1, 0.4f, true), "a fast engine");
		float spark = EngineRumble.strength(1, true, 12, 200, 1, 0.4f, false);
		assertTrue(spark < bigDiesel(1) && spark > 0, "A spark engine should be felt, less than a diesel: " + spark);
		float idle = EngineRumble.strength(1, true, 12, 200, 0, 0.4f, true);
		assertTrue(idle < bigDiesel(1) && idle > 0, "An unloaded engine should be felt less: " + idle);
		float four = EngineRumble.strength(1, true, 4, 200, 1, 0.4f, true);
		assertTrue(four < 0.25f, "A four should barely be felt: " + four);
	}

	@Test
	void noReadingIsEverAShake() {
		assertEquals(0, EngineRumble.strength(Double.NaN, true, 12, 200, 1, 0.4f, true));
		assertEquals(0, EngineRumble.strength(1, true, 12, Float.NaN, 1, 0.4f, true));
		assertEquals(0, EngineRumble.strength(1, true, 12, 200, Float.POSITIVE_INFINITY, 0.4f, true));
		float wild = EngineRumble.strength(-5, true, 1000, -200, 50, 9, true);
		assertTrue(wild >= 0 && wild <= 1, "" + wild);
	}

	@Test
	void theStrongestEngineCountsNotTheSum() {
		assertEquals(0.6f, EngineRumble.together(EngineRumble.together(0, 0.4f), 0.6f));
		assertEquals(0.6f, EngineRumble.together(0.6f, 0.6f));
		assertEquals(0.3f, EngineRumble.together(Float.NaN, 0.3f));
	}

	@Test
	void distortionEffectsAtZeroIsNoShake() {
		assertEquals(0, EngineRumble.scaled(1, 0));
		assertEquals(0.5f, EngineRumble.scaled(1, 0.5), 1e-6);
		assertEquals(1, EngineRumble.scaled(1, 7), 1e-6);
		assertEquals(0, EngineRumble.scaled(Float.NaN, 1));
		assertEquals(0, EngineRumble.scaled(1, Double.NaN));
	}

	@Test
	void itNeverShakesPastItsFewTenthsOfADegree() {
		for (int i = 0; i < 20000; i++) {
			double seconds = i * 0.0137;
			float roll = EngineRumble.roll(1, seconds);
			float pitch = EngineRumble.pitch(1, seconds);
			assertTrue(Math.abs(roll) <= EngineRumble.MOST_DEGREES + 1e-6, "roll " + roll);
			assertTrue(Math.abs(pitch) <= EngineRumble.MOST_DEGREES + 1e-6, "pitch " + pitch);
		}
		assertTrue(EngineRumble.MOST_DEGREES < 0.25f, "Very subtle is the bar");
		assertEquals(0, EngineRumble.roll(0, 3.3));
		assertEquals(0, EngineRumble.pitch(0, 3.3));
		assertEquals(0, EngineRumble.roll(Float.NaN, 3.3));
		assertEquals(0, EngineRumble.roll(1, Double.NaN));
	}

	@Test
	void itRunsOnSeamlesslyWhenTheGameClockWrapsRound() {
		// The client gives the time within a thousand-second round; the shake must not jump where the round starts again
		assertEquals(EngineRumble.roll(1, 0), EngineRumble.roll(1, 1000), 1e-4);
		assertEquals(EngineRumble.pitch(1, 0.02), EngineRumble.pitch(1, 1000.02), 1e-4);
	}

	@Test
	void itSwellsAndDiesAwaySmoothly() {
		float felt = 0;
		for (int tick = 0; tick < 40; tick++) {
			float next = EngineRumble.settle(felt, 1);
			assertTrue(next >= felt && next - felt <= EngineRumble.SETTLE + 1e-6);
			felt = next;
		}
		assertTrue(felt > 0.99f);
		assertEquals(0, EngineRumble.settle(0, Float.NaN));
		assertTrue(EngineRumble.settle(Float.NaN, 1) <= EngineRumble.SETTLE + 1e-6);
	}
}
