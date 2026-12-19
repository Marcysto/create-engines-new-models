package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.engine.sim.DifferentialSplit.Split;

/** The center differential's uneven torque split and viscous coupling. */
class DrivelineSplitTest {

	@Test
	void anEvenTorqueSplitIsThePlainLaw() {
		for (double bias : new double[] {0, 0.4, 1})
			for (double left : new double[] {0, 1, 7.3, 40})
				assertEquals(DifferentialSplit.split(left, 8, bias), DifferentialSplit.split(left, 8, bias, 0.5));
	}

	@Test
	void theSideGivenMoreTorqueTurnsFasterOnEqualLoads() {
		Split split = DifferentialSplit.split(8, 8, 0, 0.625);
		assertEquals(new Split(1.25, 0.75), split);
		assertEquals(new Split(0.75, 1.25), DifferentialSplit.split(8, 8, 0, 0.375));
	}

	@Test
	void loadsInTheTorqueRatioTurnTogether() {
		assertEquals(Split.EVEN, DifferentialSplit.split(5, 3, 0, 0.625));
	}

	@Test
	void lockedIsEvenWhateverTheSplit() {
		assertEquals(Split.EVEN, DifferentialSplit.split(8, 8, 1, 0.3));
	}

	@Test
	void theTorqueSplitIsHeldToItsRangeAndNotFiniteReadsAsEqual() {
		assertEquals(DifferentialSplit.split(8, 8, 0, 0.7), DifferentialSplit.split(8, 8, 0, 2));
		assertEquals(DifferentialSplit.split(8, 8, 0, 0.3), DifferentialSplit.split(8, 8, 0, -1));
		assertEquals(Split.EVEN, DifferentialSplit.split(8, 8, 0, Double.NaN));
		assertEquals(Split.EVEN, DifferentialSplit.split(0, 0, 0, 0.7));
	}

	@Test
	void theCouplingDoesNothingWhileTheSidesTurnTogether() {
		assertEquals(0, DifferentialSplit.viscousBias(8, 8, 0.5));
		assertEquals(0, DifferentialSplit.viscousBias(5, 3, 0.625));
		assertEquals(Split.EVEN, DifferentialSplit.viscous(8, 8, 0.5));
	}

	@Test
	void theCouplingGripsHarderTheFasterTheSidesDiffer() {
		double last = 0;
		for (double left : new double[] {7, 6, 4, 2, 1, 0}) {
			double bias = DifferentialSplit.viscousBias(left, 8, 0.5);
			assertTrue(bias > last, "load " + left + ": " + bias + " against " + last);
			last = bias;
		}
		assertEquals(0.75, last, 1e-12);
	}

	@Test
	void aSideWithNoLoadStillLeavesTheOtherThreeQuarterSpeed() {
		assertEquals(new Split(1.25, 0.75), DifferentialSplit.viscous(0, 8, 0.5));
		assertEquals(new Split(0.75, 1.25), DifferentialSplit.viscous(8, 0, 0.5));
	}

	@Test
	void theCouplingAlsoReinsInTheTorqueSplit() {
		Split open = DifferentialSplit.split(8, 8, 0, 0.7);
		Split coupled = DifferentialSplit.viscous(8, 8, 0.7);
		assertTrue(coupled.left() > coupled.right() && coupled.slip() < open.slip(), coupled.toString());
	}

	@Test
	void noLoadOrNoFiniteLoadLeavesTheCouplingSlack() {
		assertEquals(0, DifferentialSplit.viscousBias(0, 0, 0.5));
		assertEquals(0, DifferentialSplit.viscousBias(Double.NaN, -1, 0.5));
		assertEquals(0, DifferentialSplit.viscousBias(Double.MAX_VALUE, Double.MAX_VALUE, Double.NaN));
	}
}
