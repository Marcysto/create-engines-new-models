package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.createengines.engine.sim.DifferentialSplit.Split;

/** The centre differential's uneven torque split and the steering differential's forced one. */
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
	void steeringMovesSpeedFromOneSideToTheOtherAndKeepsTheMean() {
		assertEquals(Split.EVEN, DifferentialSplit.steer(0, 0.5));
		assertEquals(new Split(0.5, 1.5), DifferentialSplit.steer(15, 0.5));
		assertEquals(new Split(1.5, 0.5), DifferentialSplit.steer(-15, 0.5));
		for (int signal = -15; signal <= 15; signal++)
			for (int percent = 10; percent <= 90; percent++) {
				Split split = DifferentialSplit.steer(signal, percent / 100d);
				assertEquals(2, split.left() + split.right(), "signal " + signal + " at " + percent);
				assertEquals(split.right(), DifferentialSplit.steer(-signal, percent / 100d).left(), 0.04);
			}
	}

	@Test
	void steeringIsHeldToItsRange() {
		assertEquals(DifferentialSplit.steer(15, 0.9), DifferentialSplit.steer(99, 5));
		assertEquals(DifferentialSplit.steer(-15, 0.9), DifferentialSplit.steer(-99, 5));
		assertEquals(Split.EVEN, DifferentialSplit.steer(15, Double.NaN));
		assertEquals(Split.EVEN, DifferentialSplit.steer(15, -1));
	}
}
