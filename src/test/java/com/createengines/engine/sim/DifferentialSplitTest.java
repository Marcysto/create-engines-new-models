package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DifferentialSplitTest {

	@Test
	void equalLoadsTurnBothSidesAtTheInputWhateverTheBias() {
		for (double bias : new double[] {0, 0.5, 1}) {
			DifferentialSplit.Split s = DifferentialSplit.split(8, 8, bias);
			assertEquals(1, s.left());
			assertEquals(1, s.right());
			assertEquals(0, s.slip());
		}
	}

	@Test
	void noLoadsAtAllTurnBothSidesAtTheInput() {
		assertEquals(DifferentialSplit.Split.EVEN, DifferentialSplit.split(0, 0, 0));
	}

	@Test
	void openSendsTheSpeedToTheLighterSide() {
		DifferentialSplit.Split s = DifferentialSplit.split(1, 3, 0);
		// Twice the input, shared inversely to the loads: three quarters of it to the light side
		assertEquals(1.5, s.left());
		assertEquals(0.5, s.right());
		assertEquals(1, s.slip());
	}

	@Test
	void openGivesBothSidesTheSameTorque() {
		// Torque out is load times share; the same on both sides while neither is clamped
		DifferentialSplit.Split s = DifferentialSplit.split(2, 6, 0);
		assertEquals(2 * s.left(), 6 * s.right(), 1e-12);
	}

	@Test
	void openWithOneSideUnloadedSpinsItAtTwiceTheInputAndTheOtherCreeps() {
		DifferentialSplit.Split s = DifferentialSplit.split(0, 10, 0);
		assertEquals(DifferentialSplit.MOST, s.left());
		assertEquals(DifferentialSplit.CREEP, s.right());
	}

	@Test
	void lockedTurnsBothSidesAtTheInputLikeAShaft() {
		DifferentialSplit.Split s = DifferentialSplit.split(0, 10, 1);
		assertEquals(1, s.left());
		assertEquals(1, s.right());
	}

	@Test
	void limitedSlipLiesBetweenOpenAndLocked() {
		DifferentialSplit.Split open = DifferentialSplit.split(0, 10, 0);
		DifferentialSplit.Split half = DifferentialSplit.split(0, 10, 0.5);
		DifferentialSplit.Split locked = DifferentialSplit.split(0, 10, 1);
		assertEquals(1.5, half.left());
		assertEquals(0.5, half.right());
		assertTrue(open.slip() > half.slip() && half.slip() > locked.slip());
	}

	@Test
	void sharesComeInWholeSteps() {
		DifferentialSplit.Split s = DifferentialSplit.split(1, 2, 0.1);
		assertEquals(0, s.left() % DifferentialSplit.STEP);
		assertEquals(0, s.right() % DifferentialSplit.STEP);
		// A load that wavers a little leaves the split where it was
		assertEquals(s, DifferentialSplit.split(1.001, 2, 0.1));
	}

	@Test
	void hostileLoadsAndBiasAreTreatedAsNothing() {
		assertEquals(DifferentialSplit.Split.EVEN, DifferentialSplit.split(Double.NaN, -5, Double.NaN));
		// An endless load reads as none, as an unloaded side
		assertEquals(DifferentialSplit.MOST, DifferentialSplit.split(Double.POSITIVE_INFINITY, 1, 0).left());
		assertEquals(1, DifferentialSplit.split(0, 10, 7).left());
		assertEquals(DifferentialSplit.MOST, DifferentialSplit.split(0, 10, -7).left());
	}

	@Test
	void shareIsRoundedAndKeptInRange() {
		assertEquals(DifferentialSplit.CREEP, DifferentialSplit.share(0));
		assertEquals(DifferentialSplit.CREEP, DifferentialSplit.share(-3));
		assertEquals(DifferentialSplit.MOST, DifferentialSplit.share(9));
		assertEquals(1, DifferentialSplit.share(Double.NaN));
		assertEquals(0.5, DifferentialSplit.share(0.51));
	}

	@Test
	void ceilingKeepsTheFastSideUnderCreatesLimit() {
		// 256 max, 200 input: 1.28 of the input at most, rounded down to a step
		double ceiling = DifferentialSplit.ceiling(200, 256);
		assertTrue(ceiling * 200 <= 256);
		assertEquals(1.25, ceiling);
		assertEquals(DifferentialSplit.MOST, DifferentialSplit.ceiling(64, 256));
		assertEquals(DifferentialSplit.MOST, DifferentialSplit.ceiling(0, 256));
		assertEquals(DifferentialSplit.MOST, DifferentialSplit.ceiling(Double.NaN, 256));
		assertEquals(DifferentialSplit.CREEP, DifferentialSplit.ceiling(100_000, 256));
		assertEquals(DifferentialSplit.ceiling(-200, 256), ceiling);
	}

	@Test
	void theComparatorIsZeroOnlyWhileTheSidesTurnTogether() {
		assertEquals(0, DifferentialSplit.signal(0));
		assertEquals(0, DifferentialSplit.signal(-1));
		assertEquals(0, DifferentialSplit.signal(Double.NaN));
		assertEquals(1, DifferentialSplit.signal(DifferentialSplit.STEP));
		assertEquals(1, DifferentialSplit.signal(2 * DifferentialSplit.STEP));
		assertEquals(2, DifferentialSplit.signal(3 * DifferentialSplit.STEP));
		assertEquals(8, DifferentialSplit.signal(0.5));
		assertEquals(14, DifferentialSplit.signal(0.9));
		assertEquals(15, DifferentialSplit.signal(1));
		assertEquals(15, DifferentialSplit.signal(2));
		// Not a slip anything can have; read as none rather than trusted
		assertEquals(0, DifferentialSplit.signal(Double.POSITIVE_INFINITY));
	}

	@Test
	void theComparatorRisesWithTheSlip() {
		int last = 0;
		for (int steps = 0; steps <= 64; steps++) {
			int signal = DifferentialSplit.signal(steps * DifferentialSplit.STEP);
			assertTrue(signal >= last, "fell at " + steps + " steps");
			last = signal;
		}
	}

	@Test
	void aOneStepWobbleDoesNotMoveTheShares() {
		DifferentialSplit.Split current = new DifferentialSplit.Split(1.25, 0.75);
		double step = DifferentialSplit.STEP;
		assertEquals(current, DifferentialSplit.settle(current, new DifferentialSplit.Split(1.25 + step, 0.75 - step)));
		assertEquals(current, DifferentialSplit.settle(current, new DifferentialSplit.Split(1.25 - step, 0.75)));
		assertEquals(current, DifferentialSplit.settle(current, new DifferentialSplit.Split(1.25, 0.75 + step)));
		DifferentialSplit.Split far = new DifferentialSplit.Split(1.25 + 2 * step, 0.75 - 2 * step);
		assertEquals(far, DifferentialSplit.settle(current, far));
		// One side far is enough
		DifferentialSplit.Split oneFar = new DifferentialSplit.Split(1.25, 0.75 - 2 * step);
		assertEquals(oneFar, DifferentialSplit.settle(current, oneFar));
	}

	@Test
	void evenIsTakenAtOnceSoALockLocks() {
		DifferentialSplit.Split current = new DifferentialSplit.Split(1 + DifferentialSplit.STEP, 1 - DifferentialSplit.STEP);
		assertEquals(DifferentialSplit.Split.EVEN, DifferentialSplit.settle(current, DifferentialSplit.Split.EVEN));
		// And a split near even does not leave it
		assertEquals(DifferentialSplit.Split.EVEN, DifferentialSplit.settle(DifferentialSplit.Split.EVEN, current));
		assertEquals(current, DifferentialSplit.settle(null, current));
	}

	@Test
	void theCapHoldsBothSidesUnderTheSpeedLimit() {
		DifferentialSplit.Split s = DifferentialSplit.capped(new DifferentialSplit.Split(2, DifferentialSplit.CREEP), 1.5);
		assertEquals(1.5, s.left());
		assertEquals(DifferentialSplit.CREEP, s.right());
		assertEquals(new DifferentialSplit.Split(2, 1), DifferentialSplit.capped(new DifferentialSplit.Split(2, 1), Double.NaN));
		assertEquals(DifferentialSplit.CREEP, DifferentialSplit.capped(new DifferentialSplit.Split(1, 1), 0).left());
	}

	@Test
	void aFullBrakeAddsAPressesTorqueAndNoneAddsNothing() {
		assertEquals(0, DifferentialSplit.brakeStress(0, 64), 1e-9);
		assertEquals(8 * 64, DifferentialSplit.brakeStress(15, 64), 1e-9);
		assertEquals(8 * 64 / 15d * 5, DifferentialSplit.brakeStress(5, -64), 1e-9);
		assertEquals(0, DifferentialSplit.brakeStress(15, Double.NaN), 1e-9);
		assertEquals(DifferentialSplit.brakeStress(15, 10), DifferentialSplit.brakeStress(99, 10), 1e-9);
	}

	@Test
	void aBrakedSideCreepsAndTheOtherSpinsUp() {
		// Two wheels each asking 4 per RPM; the left braked fully adds 8
		DifferentialSplit.Split open = DifferentialSplit.split(4 + DifferentialSplit.BRAKE_TORQUE, 4, 0);
		org.junit.jupiter.api.Assertions.assertTrue(open.left() < 1 && open.right() > 1, "braked left slows, right speeds: " + open);
	}

	@Test
	void aWheelInTheAirCreepsAndTheOneThatGripsTakesTheSpeed() {
		double mount = 16;
		var split = DifferentialSplit.split(mount * DifferentialSplit.AIRBORNE_FACTOR, mount, 0.25);
		org.junit.jupiter.api.Assertions.assertTrue(split.left() < 0.5, "the hanging side creeps: " + split);
		org.junit.jupiter.api.Assertions.assertTrue(split.right() > 1.5, "the gripping side drives: " + split);
	}

	@Test
	void aWheelRollsAtTheSpeedOfItsPointAlongItsDirection() {
		assertEquals(10, DifferentialSplit.groundSpeed(new double[] {0, 0, 10}, new double[] {0, 0, 1}), 1e-9);
		assertEquals(10, DifferentialSplit.groundSpeed(new double[] {0, 0, -10}, new double[] {0, 0, 3}), 1e-9, "unsigned, any length");
		assertEquals(0, DifferentialSplit.groundSpeed(new double[] {10, 0, 0}, new double[] {0, 0, 1}), 1e-9, "sideways is not rolling");
	}

	@Test
	void aSteeredWheelOnlyCountsWhatRollsAlongItsOwnDirection() {
		// Turned 60 degrees from the way the body goes: it rolls cos(60) of the body's speed
		double[] turned = {Math.sin(Math.PI / 3), 0, Math.cos(Math.PI / 3)};
		assertEquals(5, DifferentialSplit.groundSpeed(new double[] {0, 0, 10}, turned), 1e-9);
	}

	@Test
	void hostileGroundSpeedInputsReadAsNoSpeed() {
		assertEquals(0, DifferentialSplit.groundSpeed(new double[] {Double.NaN, 0, 0}, new double[] {1, 0, 0}), 0);
		assertEquals(0, DifferentialSplit.groundSpeed(new double[] {1, 0, 0}, new double[] {0, 0, 0}), 0);
		assertEquals(0, DifferentialSplit.groundSpeed(new double[] {1, 0, 0}, new double[] {Double.NaN, 0, 0}), 0);
		assertEquals(0, DifferentialSplit.groundSpeed(new double[] {Double.POSITIVE_INFINITY, 0, 0}, new double[] {1, 0, 0}), 0);
	}

	@Test
	void anOpenDifferentialFollowsTheGroundSpeedsNotTheLoads() {
		// Equal loads would give an even split; the outside wheel rolling faster takes the speed, the inside slows
		var split = DifferentialSplit.split(8, 8, 0, 11.5, 8.5);
		assertTrue(split.left() > 1 && split.right() < 1, "the outside speeds up and the inside slows: " + split);
		assertEquals(2.0, split.left() + split.right(), 0.1, "the sides still share twice the input");
		assertEquals(11.5 / 8.5, split.left() / split.right(), 0.1);
	}

	@Test
	void groundSpeedsAreIgnoredAtRestOrWhenUnknown() {
		var byLoads = DifferentialSplit.split(1, 7, 0);
		assertEquals(byLoads, DifferentialSplit.split(1, 7, 0, 0.01, 0.0));
		assertEquals(byLoads, DifferentialSplit.split(1, 7, 0, Double.NaN, 5));
		assertEquals(byLoads, DifferentialSplit.split(1, 7, 0, -1, 5));
		assertEquals(byLoads, DifferentialSplit.split(1, 7, 0, Double.POSITIVE_INFINITY, 5));
	}

	@Test
	void aLockStillLocksWhateverTheGroundSpeeds() {
		assertEquals(DifferentialSplit.Split.EVEN, DifferentialSplit.split(8, 8, 1, 20, 3));
		var half = DifferentialSplit.split(8, 8, 0.5, 20, 3);
		var open = DifferentialSplit.split(8, 8, 0, 20, 3);
		assertTrue(half.slip() < open.slip(), "limited slip narrows the difference: " + half + " vs " + open);
	}

	@Test
	void aHangingWheelThatReportsNoMoreThanAGroundedOneStillCounts() {
		// Seen in game: both mounts reported the same stress, so a plain multiple left the sides level (16.00 and 16.00)
		double rpm = 32;
		double grounded = 16 * rpm;
		double hanging = DifferentialSplit.airborneStress(1 * rpm, rpm);
		org.junit.jupiter.api.Assertions.assertTrue(hanging > grounded * 4, "the hanging wheel outweighs the grounded one: " + hanging);
		var split = DifferentialSplit.split(hanging / rpm, grounded / rpm, 0.25);
		org.junit.jupiter.api.Assertions.assertTrue(split.left() < 0.5 && split.right() > 1.5, "hanging creeps, grounded drives: " + split);
	}
}
