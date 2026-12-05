package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The slow drift in how hard the cylinders pull ({@link NoteWander}). */
class NoteWanderTest {

	private static double[] run(int seed, float rate, float depth, int firings) {
		NoteWander wander = new NoteWander(seed);
		double[] out = new double[firings];
		for (int i = 0; i < firings; i++)
			out[i] = wander.next(rate, depth);
		return out;
	}

	private static double mean(double[] values) {
		double sum = 0;
		for (double v : values)
			sum += v;
		return sum / values.length;
	}

	private static double spread(double[] values) {
		double mean = mean(values);
		double sum = 0;
		for (double v : values)
			sum += (v - mean) * (v - mean);
		return Math.sqrt(sum / values.length);
	}

	@Test
	void noDepthIsNoDrift() {
		for (double v : run(5, 20, 0, 2000))
			assertEquals(1.0, v, 0.0);
	}

	@Test
	void driftsAboutOneAndByAboutTheDepth() {
		double[] values = run(11, 40, 0.2f, 20000);
		assertEquals(1.0, mean(values), 0.03);
		// Two drifts at unit strength, mixed 3 to 1: about 0.77 of the depth, less where it is clamped
		assertEquals(0.2 * 0.77 * 0.97, spread(values), 0.04);
	}

	@Test
	void neverStraysFarther() {
		for (double v : run(3, 40, 5f, 20000)) {
			assertTrue(v >= 0.6 - 1e-6 && v <= 1.4 + 1e-6, "strayed to " + v);
		}
	}

	@Test
	void isAnEbbAndNotAScatter() {
		// Next to each other the firings are alike: the drift moves over tenths of a second, not from one firing to the next
		double[] values = run(8, 30, 0.2f, 20000);
		double sum = 0;
		for (int i = 1; i < values.length; i++)
			sum += Math.abs(values[i] - values[i - 1]);
		double step = sum / (values.length - 1);
		assertTrue(step < 0.6 * spread(values), "steps " + step + " against a spread of " + spread(values));
	}

	@Test
	void veryFastFiringsDriftLess() {
		assertTrue(spread(run(4, 2000, 0.2f, 20000)) < 0.4 * spread(run(4, 40, 0.2f, 20000)));
	}

	@Test
	void slowEnginesKeepLittleOfIt() {
		assertTrue(spread(run(4, 4, 0.2f, 20000)) < 0.3 * spread(run(4, 40, 0.2f, 20000)));
	}

	@Test
	void sameSeedSameDrift_otherSeedOther() {
		double[] a = run(9, 25, 0.2f, 500);
		double[] b = run(9, 25, 0.2f, 500);
		double[] c = run(10, 25, 0.2f, 500);
		boolean differs = false;
		for (int i = 0; i < a.length; i++) {
			assertEquals(a[i], b[i], 0.0);
			differs |= a[i] != c[i];
		}
		assertTrue(differs);
	}

	@Test
	void aStoppedEngineStillGivesAUsableStrength() {
		NoteWander wander = new NoteWander(2);
		for (int i = 0; i < 100; i++) {
			float v = wander.next(0f, 0.3f);
			assertTrue(Float.isFinite(v) && v > 0);
		}
	}
}
