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

	@Test
	void frostClimbsFromTheBottomAndFillsEverythingAtFullLevel() {
		for (float frac = 0; frac <= 1; frac += 0.1f)
			assertEquals(1, FrostLevel.creep(1, frac), 1e-5);
		assertEquals(0, FrostLevel.creep(0, 0), 1e-6);
		float level = 0.5f;
		assertTrue(FrostLevel.creep(level, 0) > FrostLevel.creep(level, 0.5f));
		assertTrue(FrostLevel.creep(level, 0.5f) > FrostLevel.creep(level, 1));
		float last = 0;
		for (float l = 0; l <= 1; l += 0.05f) {
			float a = FrostLevel.creep(l, 0.7f);
			assertTrue(a >= last - 1e-6, "monotonic at " + l);
			last = a;
		}
	}

	@Test
	void creepAndGlintStayInRangeForOddInput() {
		float[] odd = {Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -5, 5, 0, 1, Float.MAX_VALUE};
		for (float a : odd)
			for (float b : odd) {
				float c = FrostLevel.creep(a, b), g = FrostLevel.glint(a, b);
				assertTrue(c >= 0 && c <= 1, a + " " + b);
				assertTrue(g >= 0 && g <= 1, a + " " + b);
			}
	}

	@Test
	void glintMovesOverTimeAndDiffersBetweenBlocks() {
		assertTrue(Math.abs(FrostLevel.glint(0, 0) - FrostLevel.glint(20, 0)) > 0.05f);
		assertTrue(Math.abs(FrostLevel.glint(5, 0) - FrostLevel.glint(5, 2)) > 0.05f);
	}

	@Test
	void reachIsFullAtTheLiquidAndFadesAboveIt() {
		assertEquals(1f, FrostLevel.reach(0.2f, 0.5f, 0.4f), 1e-6f);
		assertEquals(1f, FrostLevel.reach(0.5f, 0.5f, 0.4f), 1e-6f);
		assertEquals(0f, FrostLevel.reach(0.9f, 0.5f, 0.4f), 1e-6f);
		float last = 1;
		for (float f = 0.5f; f <= 0.9f; f += 0.02f) {
			float r = FrostLevel.reach(f, 0.5f, 0.4f);
			assertTrue(r <= last + 1e-6f, "falls at " + f);
			last = r;
		}
		assertEquals(1f, FrostLevel.reach(0.9f, -1f, 0.4f), 1e-6f, "no liquid line shows everything");
	}

	@Test
	void reachStaysInRangeForOddInput() {
		float[] odd = {Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -5, 5, 0, 1};
		for (float a : odd)
			for (float b : odd)
				for (float c : odd) {
					float r = FrostLevel.reach(a, b, c);
					assertTrue(r >= 0 && r <= 1, a + " " + b + " " + c);
				}
	}

	@Test
	void aDropOfLiquidFrostsAsFarAsAHalfFullTwoHighTank() {
		assertEquals(0.5f, FrostLevel.plateau(0.0005f, 2), 1e-6f);
		assertEquals(0.5f, FrostLevel.plateau(0.5f, 2), 1e-6f);
		assertEquals(0.9f, FrostLevel.plateau(0.9f, 2), 1e-6f);
		assertEquals(1f, FrostLevel.plateau(0.01f, 1), 1e-6f);
		assertEquals(0.25f, FrostLevel.plateau(0f, 4), 1e-6f);
		assertEquals(1f, FrostLevel.plateau(Float.NaN, Float.NaN), 1e-6f);
		assertEquals(0.625f, FrostLevel.fade(4), 1e-6f);
		assertEquals(1f, FrostLevel.fade(1), 1e-6f);
	}
}
