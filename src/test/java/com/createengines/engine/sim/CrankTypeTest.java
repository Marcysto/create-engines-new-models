package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Random;

import org.junit.jupiter.api.Test;

/** Crank throw types: a standard line is exactly as it was, a light one flexes sooner and a heavy one later. */
class CrankTypeTest {

	/** The flex loss of one unbroken line of {@code throwCount} throws of one type. */
	private static double loss(int throwCount, CrankType type) {
		return Torsion.loss(new int[] {throwCount}, new double[] {throwCount * type.flex});
	}

	@Test
	void theStandardThrowScalesNothing() {
		assertEquals(1.0, CrankType.STANDARD.inertia);
		assertEquals(1.0, CrankType.STANDARD.flex);
		assertTrue(CrankType.LIGHT.inertia < 1 && CrankType.LIGHT.flex > 1);
		assertTrue(CrankType.HEAVY.inertia > 1 && CrankType.HEAVY.flex < 1);
	}

	@Test
	void standardLinesLoseExactlyWhatTheyDid() {
		Random random = new Random(7);
		for (int run = 0; run < 500; run++) {
			int blocks = 1 + random.nextInt(60);
			boolean[] isThrow = new boolean[blocks];
			boolean[] starts = new boolean[blocks];
			double[] flex = new double[blocks];
			Arrays.fill(flex, CrankType.STANDARD.flex);
			for (int i = 0; i < blocks; i++) {
				isThrow[i] = random.nextInt(4) > 0;
				starts[i] = random.nextInt(25) == 0;
			}
			int[] counts = Torsion.throwsPerLine(isThrow, starts);
			assertEquals(Torsion.loss(counts), Torsion.loss(counts, Torsion.weightPerLine(isThrow, starts, flex)));
		}
	}

	@Test
	void lightThrowsFlexSoonerAndHeavyOnesLater() {
		assertEquals(0.0, loss(5, CrankType.LIGHT));
		assertTrue(loss(6, CrankType.LIGHT) > 0);
		assertEquals(0.0, loss(8, CrankType.STANDARD));
		assertTrue(loss(9, CrankType.STANDARD) > 0);
		assertEquals(0.0, loss(16, CrankType.HEAVY));
		assertTrue(loss(17, CrankType.HEAVY) > 0);
		assertEquals(Torsion.MAX_LOSS, loss(60, CrankType.LIGHT));
	}

	@Test
	void aMixedLineAddsUpEachThrow() {
		boolean[] isThrow = {true, false, true, true, true};
		boolean[] starts = {false, false, false, true, false};
		double[] flex = {1.5, 99, 0.5, 1.5, 1};
		assertArrayEquals(new double[] {2, 2.5}, Torsion.weightPerLine(isThrow, starts, flex));
	}

	@Test
	void noThrowsLoseNothing() {
		assertEquals(0.0, Torsion.loss(new int[] {0}, new double[] {0}));
		assertEquals(0.0, Torsion.loss(new int[0], new double[0]));
	}
}
