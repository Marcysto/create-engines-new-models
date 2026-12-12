package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.createengines.engine.sim.DifferentialSplit.Split;

/** The centre differential's uneven torque split. */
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
}
