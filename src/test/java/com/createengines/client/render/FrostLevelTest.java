package com.createengines.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FrostLevelTest {

	@Test
	void buildsToFullInAFewSecondsAndMeltsBackSlower() {
		float level = 0;
		int ticks = 0;
		while (level < 1 && ticks < 1000) {
			level = FrostLevel.step(level, true, 1);
			ticks++;
		}
		assertTrue(ticks >= 60 && ticks <= 61, "build ticks " + ticks);
		int melt = 0;
		while (level > 0 && melt < 1000) {
			level = FrostLevel.step(level, false, 1);
			melt++;
		}
		assertTrue(melt >= 100 && melt <= 101, "melt ticks " + melt);
		assertTrue(melt > ticks);
	}

	@Test
	void aStepIsTheSameInOneOrManyPieces() {
		float whole = FrostLevel.step(0.2f, true, 20);
		float parts = 0.2f;
		for (int i = 0; i < 20; i++)
			parts = FrostLevel.step(parts, true, 1);
		assertEquals(whole, parts, 1e-5);
	}

	@Test
	void neverNonFiniteOrOutsideZeroToOne() {
		float[] odd = {Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -5, 5, 0, 1, Float.MAX_VALUE};
		for (float level : odd)
			for (float ticks : odd)
				for (boolean cold : new boolean[] {true, false}) {
					float out = FrostLevel.step(level, cold, ticks);
					assertTrue(out >= 0 && out <= 1, level + " " + ticks + " " + cold + " -> " + out);
					float alpha = FrostLevel.alpha(out);
					assertTrue(alpha >= 0 && alpha <= 1);
				}
		assertEquals(0, FrostLevel.alpha(Float.NaN));
	}

	@Test
	void noTimePassedChangesNothing() {
		assertEquals(0.4f, FrostLevel.step(0.4f, true, 0));
		assertEquals(0.4f, FrostLevel.step(0.4f, false, -3));
	}
}
