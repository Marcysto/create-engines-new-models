package com.createengines.content.effects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Air is drawn into an intake as into a sink: slow a block out, rushing in at the mouth, quicker for a faster engine. */
class IntakeDrawTest {

	@Test
	void airAtTheMouthIsSlowerThanTheExhaust() {
		for (float rev : new float[] {0, 0.5f, 1})
			for (float work : new float[] {0, 1})
				assertTrue(IntakeDraw.mouthSpeed(rev, work) < ExhaustJet.exitSpeed(rev, work), rev + " " + work);
		assertTrue(IntakeDraw.mouthSpeed(1, 1) > IntakeDraw.mouthSpeed(0.2f, 0.3f), "faster flat out");
	}

	@Test
	void creepsInThenRushes() {
		int ticks = 20;
		assertEquals(1, IntakeDraw.left(0, ticks), 1e-6f);
		assertEquals(0, IntakeDraw.left(ticks, ticks), 1e-6f, "at the mouth when its time is up");
		// The first half of the time covers a fifth of the way; the last tenth of the time nearly half of it
		assertTrue(1 - IntakeDraw.left(ticks / 2f, ticks) < 0.25f, "slow at first");
		assertTrue(IntakeDraw.left(ticks * 0.9f, ticks) > 0.4f, "rushes over the last stretch");
		float last = 1;
		for (int age = 1; age <= ticks; age++) {
			float left = IntakeDraw.left(age, ticks);
			assertTrue(left < last, "always nearer, at " + age);
			last = left;
		}
		assertEquals(0, IntakeDraw.left(3, 0), "nothing odd with no time");
	}

	@Test
	void aFasterEngineDrawsItInSooner() {
		float idle = IntakeDraw.mouthSpeed(0.1f, 0.25f);
		float flatOut = IntakeDraw.mouthSpeed(1, 1);
		assertTrue(IntakeDraw.ticksToMouth(0.9f, flatOut) < IntakeDraw.ticksToMouth(0.9f, idle), "sooner flat out");
		assertTrue(IntakeDraw.ticksToMouth(1.1f, idle) >= IntakeDraw.ticksToMouth(0.6f, idle), "sooner from nearer");
		for (float from : new float[] {0, 0.3f, 1.2f, 50})
			for (float speed : new float[] {0, idle, flatOut, Float.NaN}) {
				int ticks = IntakeDraw.ticksToMouth(from, speed);
				assertTrue(ticks >= IntakeDraw.QUICKEST && ticks <= IntakeDraw.SLOWEST, from + " " + speed + ": " + ticks);
			}
	}
}
