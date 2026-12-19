package com.createengines.engine.topology;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.createengines.engine.topology.FiringPlanner.Cylinder;
import com.createengines.engine.topology.FiringPlanner.Plan;
import com.createengines.engine.topology.FiringPlanner.Style;

/**
 * A split pin gives a throw two pins, set round from each other by its split angle, half of it either side of the throw angle,
 * so that a vee whose banks are not at the angle its cylinder count wants can still fire evenly.
 */
class SplitPinPlannerTest {

	/** A vee of {@code throwCount} throws, a pair of cylinders on each, which ride the two pins of a split pin or one pin. */
	private static List<Cylinder> vee(int throwCount, double bankAngle, boolean split) {
		List<Cylinder> cylinders = new ArrayList<>();
		for (int i = 0; i < throwCount; i++) {
			cylinders.add(new Cylinder(i, 0, 2 * i, split ? -0.5 : 0));
			cylinders.add(new Cylinder(i, bankAngle, 2 * i + 1, split ? 0.5 : 0));
		}
		return cylinders;
	}

	private static Plan solve(Style style, int throwCount, List<Cylinder> cylinders) {
		return FiringPlanner.solve(style, 1, new double[throwCount], new double[throwCount], new double[2 * throwCount],
			cylinders);
	}

	@Test
	void aVTwinOnePinCannotFireEvenlyButASplitOneCan() {
		for (double bank : new double[] {45, 60, 75, 90}) {
			Plan plain = solve(Style.SMOOTH, 1, vee(1, bank, false));
			Plan split = solve(Style.SMOOTH, 1, vee(1, bank, true));
			assertFalse(plain.even(), bank + " degree V-twin on one pin is uneven, by " + plain.deviation());
			assertTrue(split.even(), bank + " degree V-twin on a split pin fires evenly, off by " + split.deviation());
		}
	}

	@Test
	void everyCommonVeeReachesAnEvenFiringOnSplitPins() {
		double[][] layouts = {{2, 60}, {2, 90}, {3, 60}, {3, 90}, {4, 60}, {4, 90}};
		for (double[] layout : layouts) {
			Plan plan = solve(Style.SMOOTH, (int) layout[0], vee((int) layout[0], layout[1], true));
			assertTrue(plan.even(), (int) layout[0] * 2 + " cylinders with banks " + layout[1] + " apart: off by " + plan.deviation());
		}
	}

	@Test
	void theSplitAngleItChoosesCanBeSetOnTheBlockAndIsWhatMakesItEven() {
		Plan plan = solve(Style.SMOOTH, 1, vee(1, 90, true));
		assertEquals(0, plan.splitAngles()[0] % FiringPlanner.SPLIT_STEP, 1e-9);
		assertTrue(plan.splitAngles()[0] >= 0 && plan.splitAngles()[0] < 360);
		// The rods' tops dead centre, 0 and 90 less half the split angle either way, must be a half turn of the cycle apart
		double gap = Math.abs(plan.fireAngles()[1] - plan.fireAngles()[0]);
		assertEquals(360, gap, 1e-6);
	}

	@Test
	void aThrowWithNoSplitCylinderKeepsItsSplitAngle() {
		double[] splits = {35, 0};
		List<Cylinder> cylinders = List.of(new Cylinder(0, 0, 0), new Cylinder(0, 90, 1), new Cylinder(1, 0, 2),
			new Cylinder(1, 180, 3));
		Plan plan = FiringPlanner.solve(Style.SMOOTH, 1, new double[2], splits, new double[4], cylinders);
		assertArrayEquals(splits, plan.splitAngles(), 1e-9);
	}

	@Test
	void onlyTheSmoothStyleMovesASplitAngle() {
		double[] splits = {20};
		for (Style style : new Style[] {Style.CROSS_PLANE, Style.FLAT_PLANE, Style.CAMS_ONLY}) {
			Plan plan = FiringPlanner.solve(style, 1, new double[1], splits, new double[2], vee(1, 90, true));
			assertArrayEquals(splits, plan.splitAngles(), 1e-9, style + " leaves the split angle as built");
		}
	}

	@Test
	void aSplitCylinderIsTimedFromItsSplitAngleAndTheOthersNot() {
		// With the split angle fixed at 90 (cams only), the two rods of a 90 degree bank are at top dead centre together
		Plan plan = FiringPlanner.solve(Style.CAMS_ONLY, 1, new double[1], new double[] {90}, new double[2], vee(1, 90, true));
		assertEquals(plan.fireAngles()[0] % 360, plan.fireAngles()[1] % 360, 1e-9);
	}

	@Test
	void withoutSplitCylindersThePlanIsTheOneItWasBeforeSplitPinsExisted() {
		List<Cylinder> cylinders = vee(3, 90, false);
		Plan before = FiringPlanner.solve(Style.SMOOTH, 1, new double[3], new double[6], cylinders);
		Plan again = solve(Style.SMOOTH, 3, cylinders);
		assertArrayEquals(before.throwAngles(), again.throwAngles(), 0);
		assertArrayEquals(before.fireAngles(), again.fireAngles(), 0);
		assertArrayEquals(new double[3], again.splitAngles(), 0);
	}
}
