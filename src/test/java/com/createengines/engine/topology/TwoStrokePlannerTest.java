package com.createengines.engine.topology;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.createengines.engine.topology.FiringPlanner.Cylinder;
import com.createengines.engine.topology.FiringPlanner.Plan;
import com.createengines.engine.topology.FiringPlanner.Style;

/** A two-stroke fires once a turn, so the planner counts it as two firings and has no revolution to choose for it. */
class TwoStrokePlannerTest {

	private static Cylinder two(int crank, double bore, int lobe) {
		return new Cylinder(crank, bore, lobe, 0, true);
	}

	/** Uniflow two-strokes, one to a throw, each on its own lobe. */
	private static List<Cylinder> uniflow(int count) {
		List<Cylinder> cylinders = new ArrayList<>();
		for (int i = 0; i < count; i++)
			cylinders.add(two(i, 90, i));
		return cylinders;
	}

	/** Crankcase two-strokes, one to a throw, with no lobe at all. */
	private static List<Cylinder> crankcase(int count) {
		List<Cylinder> cylinders = new ArrayList<>();
		for (int i = 0; i < count; i++)
			cylinders.add(two(i, 90, -1));
		return cylinders;
	}

	private static void assertGaps(Plan plan, double gap) {
		for (double found : FiringPlanner.intervals(plan.firings()))
			assertEquals(gap, found, 1e-6, "gaps of " + Arrays.toString(FiringPlanner.intervals(plan.firings())));
		assertTrue(plan.even());
	}

	@Test
	void anInlineFourOfTwoStrokesFiresEveryQuarterTurn() {
		Plan plan = FiringPlanner.solve(Style.SMOOTH, 1, new double[4], new double[4], uniflow(4));
		assertEquals(8, plan.firings().length);
		assertGaps(plan, 90);
		assertEquals(4, plan.order().length, "one turn says the whole order: " + Arrays.toString(plan.order()));
		for (int i = 0; i < 4; i++) {
			assertTrue(plan.fireAngles()[i] < 360, "first firing " + plan.fireAngles()[i]);
			assertEquals(plan.fireAngles()[i], plan.lobeAngles()[i], 1e-9, "a cam at crank speed is set to the angle itself");
		}
	}

	@Test
	void crankcaseCylindersAreTimedByTheirThrowsAlone() {
		Plan plan = FiringPlanner.solve(Style.SMOOTH, 1, new double[6], new double[0], crankcase(6));
		assertGaps(plan, 60);
		for (int i = 0; i < 6; i++)
			assertEquals(((90 - plan.throwAngles()[i]) % 360 + 360) % 360, plan.fireAngles()[i], 1e-9, "cylinder " + i);
	}

	@Test
	void theCrankWayRoundMirrorsACrankcaseFiring() {
		Plan plan = FiringPlanner.solve(Style.SMOOTH, -1, new double[4], new double[0], crankcase(4));
		assertGaps(plan, 90);
		for (int i = 0; i < 4; i++)
			assertEquals(((plan.throwAngles()[i] - 90) % 360 + 360) % 360, plan.fireAngles()[i], 1e-9, "cylinder " + i);
	}

	@Test
	void withNothingToMoveACrankcaseEngineIsLeftAsItIs() {
		// More cylinders than are searched one revolution at a time, and no throw may move
		double[] throwAngles = new double[20];
		Plan plan = FiringPlanner.solve(Style.CAMS_ONLY, 1, throwAngles, new double[0], crankcase(20));
		assertArrayEquals(throwAngles, plan.throwAngles());
		assertEquals(40, plan.firings().length);
		assertEquals(20, plan.order().length);
	}

	@Test
	void aMixedEngineCountsItsTwoStrokesTwice() {
		List<Cylinder> cylinders = List.of(new Cylinder(0, 90, 0), new Cylinder(1, 90, 1), two(2, 90, -1));
		Plan plan = FiringPlanner.solve(Style.SMOOTH, 1, new double[3], new double[2], cylinders);
		assertEquals(4, plan.firings().length);
		assertGaps(plan, 180);
		assertEquals(4, plan.order().length, "the two-stroke is in the cycle twice: " + Arrays.toString(plan.order()));
		assertEquals(2, Arrays.stream(plan.order())
			.filter(i -> i == 2)
			.count());
		assertEquals(plan.fireAngles()[0] / 2, plan.lobeAngles()[0], 1e-9, "a four-stroke's cam still turns at half speed");
	}

	@Test
	void aLobeSharedByTwoStrokesIsSetForTheFirstOfThem() {
		List<Cylinder> cylinders = List.of(two(0, 90, 0), two(0, 180, 0));
		Plan plan = FiringPlanner.solve(Style.SMOOTH, 1, new double[1], new double[1], cylinders);
		assertEquals(plan.fireAngles()[0], plan.lobeAngles()[0], 1e-9);
		assertEquals(90, ((plan.fireAngles()[1] - plan.fireAngles()[0]) % 360 + 360) % 360, 1e-9);
	}

	@Test
	void movingAndUndoingAgreesWithScoringAfresh() {
		int count = 12;
		int throwCount = 4;
		List<Cylinder> cylinders = new ArrayList<>();
		int[] leaders = new int[count];
		for (int i = 0; i < count; i++) {
			leaders[i] = i % 3 == 2 ? i - 1 : i;
			cylinders.add(new Cylinder(i % throwCount, 90 * (i / throwCount), leaders[i], 0, i % 2 == 0));
		}
		int[] steps = new int[throwCount];
		int[] splits = new int[throwCount];
		boolean[] revolution = new boolean[count];
		FiringScore score = new FiringScore(cylinders, leaders, 1, steps, splits, revolution);
		Random random = new Random(2);
		for (int move = 0; move < 500; move++) {
			double[] before = score.firings();
			double costBefore = score.cost();
			int index = random.nextInt(throwCount);
			int old = steps[index];
			steps[index] = random.nextInt(24);
			score.movedThrow(index);
			FiringScore fresh = new FiringScore(cylinders, leaders, 1, steps, splits, revolution);
			assertArrayEquals(fresh.firings(), score.firings(), "move " + move);
			assertEquals(fresh.cost(), score.cost(), "move " + move);
			if (random.nextBoolean()) {
				score.undo();
				steps[index] = old;
				assertArrayEquals(before, score.firings(), "undo " + move);
				assertEquals(costBefore, score.cost(), "undo " + move);
			}
		}
	}
}
