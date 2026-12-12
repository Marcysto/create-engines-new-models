package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DifferentialSumTest {

	@Test
	void outputTurnsAtTheMeanOfTheInputs() {
		assertEquals(150, DifferentialSum.outputRpm(100, 200), 1e-9);
		assertEquals(100, DifferentialSum.outputRpm(100, 100), 1e-9);
	}

	@Test
	void aStoppedEngineHalvesTheOutput() {
		assertEquals(60, DifferentialSum.outputRpm(120, 0), 1e-9);
	}

	@Test
	void directionOfAnInputDoesNotFlipTheOutput() {
		assertEquals(150, DifferentialSum.outputRpm(-100, 200), 1e-9);
	}

	@Test
	void powerInIsPowerOut() {
		double a = 80, b = 200, torque = 3;
		double out = DifferentialSum.outputRpm(a, b);
		double each = DifferentialSum.engineLoad(torque, 100);
		assertEquals(torque * out, each * a + each * b, 1e-9);
	}

	@Test
	void theWeakerEngineSetsTheCapacity() {
		assertEquals(6, DifferentialSum.outputCapacity(3, 10), 1e-9);
		assertEquals(0, DifferentialSum.outputCapacity(0, 10), 1e-9);
	}

	@Test
	void anEngineIsNeverAskedPastItsCapacity() {
		assertEquals(4, DifferentialSum.engineLoad(100, 4), 1e-9);
		assertEquals(0, DifferentialSum.engineLoad(100, 0), 1e-9);
	}

	@Test
	void anEvenShareIsTodaysFigures() {
		assertEquals(DifferentialSum.outputCapacity(3, 10), DifferentialSum.outputCapacity(3, 10, 0.5), 0);
		assertEquals(DifferentialSum.engineLoad(7, 100), DifferentialSum.engineLoad(7, 100, 0.5), 0);
		assertEquals(DifferentialSum.outputRpm(80, 200), DifferentialSum.outputRpm(80, 200, 0.5, DifferentialSum.Dropped.NONE), 0);
	}

	@Test
	void aShareWeightsTheCapacityAndTheLoad() {
		// A big engine (capacity 14) at 70%, a helper (6) at 30%: 14/0.7 = 20 and 6/0.3 = 20, both just carry 20
		assertEquals(20, DifferentialSum.outputCapacity(14, 6, 0.7), 1e-9);
		// A 50/50 split would have capped it at 12
		assertEquals(12, DifferentialSum.outputCapacity(14, 6, 0.5), 1e-9);
		assertEquals(7, DifferentialSum.engineLoad(10, 100, 0.7), 1e-9);
		assertEquals(3, DifferentialSum.engineLoad(10, 100, 0.3), 1e-9);
		assertEquals(4, DifferentialSum.engineLoad(10, 4, 0.7), 1e-9);
	}

	@Test
	void sharesSumToTheOutputAndPowerIsKept() {
		double a = 80, b = 200, torque = 3;
		double each = DifferentialSum.engineLoad(torque, 100, 0.7) * a + DifferentialSum.engineLoad(torque, 100, 0.3) * b;
		assertEquals(torque, DifferentialSum.engineLoad(torque, 100, 0.7) + DifferentialSum.engineLoad(torque, 100, 0.3), 1e-9);
		// The output turns at the weighted mean, 116: no more power leaves it than the two engines are asked for
		double out = DifferentialSum.outputRpm(a, b, 0.7, DifferentialSum.Dropped.NONE);
		assertEquals(116, out, 1e-9);
		assertEquals(torque * out, each, 1e-9);
	}

	@Test
	void theShareIsHeldToTheDialsRange() {
		assertEquals(0.3, DifferentialSum.shareOfA(0.01), 0);
		assertEquals(0.7, DifferentialSum.shareOfA(5), 0);
		assertEquals(0.5, DifferentialSum.shareOfA(Double.NaN), 0);
		assertEquals(DifferentialSum.outputCapacity(10, 10, 0.7), DifferentialSum.outputCapacity(10, 10, 0.99), 0);
	}

	@Test
	void theClutchDropsTheSlowerEngineBelowSixtyPercentAndHoldsItUntilSeventyFive() {
		var none = DifferentialSum.Dropped.NONE;
		var a = DifferentialSum.Dropped.A;
		assertEquals(none, DifferentialSum.overrun(100, 100, none));
		assertEquals(none, DifferentialSum.overrun(61, 100, none));
		assertEquals(a, DifferentialSum.overrun(59, 100, none));
		assertEquals(a, DifferentialSum.overrun(70, 100, a), "held between 60 and 75");
		assertEquals(none, DifferentialSum.overrun(75, 100, a));
		assertEquals(DifferentialSum.Dropped.B, DifferentialSum.overrun(100, 10, none));
		assertEquals(DifferentialSum.Dropped.B, DifferentialSum.overrun(-100, 10, none), "direction does not matter");
	}

	@Test
	void theClutchThresholdsAreExact() {
		var none = DifferentialSum.Dropped.NONE;
		assertEquals(none, DifferentialSum.overrun(DifferentialSum.DROP_BELOW * 100, 100, none));
		assertEquals(DifferentialSum.Dropped.A, DifferentialSum.overrun(DifferentialSum.DROP_BELOW * 100 - 0.001, 100, none));
		assertEquals(none, DifferentialSum.overrun(100, DifferentialSum.DROP_BELOW * 100, none));
		assertEquals(DifferentialSum.Dropped.B, DifferentialSum.overrun(100, DifferentialSum.PICK_UP_ABOVE * 100 - 0.001, DifferentialSum.Dropped.B));
		assertEquals(none, DifferentialSum.overrun(100, DifferentialSum.PICK_UP_ABOVE * 100, DifferentialSum.Dropped.B));
		assertEquals(none, DifferentialSum.overrun(0, 0, DifferentialSum.Dropped.B));
		assertEquals(none, DifferentialSum.overrun(0, 0, none));
	}

	@Test
	void theClutchNeverDropsAnythingAtAStopOrOnJunk() {
		var none = DifferentialSum.Dropped.NONE;
		assertEquals(none, DifferentialSum.overrun(0, 0, none));
		assertEquals(none, DifferentialSum.overrun(Double.NaN, Double.NaN, DifferentialSum.Dropped.A));
		assertEquals(DifferentialSum.Dropped.A, DifferentialSum.overrun(Double.NaN, 100, none));
		// The dropped engine became the faster one: nothing is held against it
		assertEquals(none, DifferentialSum.overrun(100, 90, DifferentialSum.Dropped.A));
	}

	@Test
	void aDroppedEngineLeavesTheOutputToTheRunningOne() {
		var a = DifferentialSum.Dropped.A;
		var b = DifferentialSum.Dropped.B;
		assertEquals(120, DifferentialSum.outputRpm(10, 120, 0.7, a), 0);
		assertEquals(10, DifferentialSum.outputRpm(10, 120, 0.3, b), 0);
		assertEquals(9, DifferentialSum.outputCapacity(3, 9, 0.5, a), 0);
		assertEquals(3, DifferentialSum.outputCapacity(3, 9, 0.5, b), 0);
		assertEquals(0, DifferentialSum.engineLoad(8, 100, 0.5, true, false), 0);
		assertEquals(8, DifferentialSum.engineLoad(8, 100, 0.5, false, true), 0);
		assertEquals(5, DifferentialSum.engineLoad(8, 5, 0.5, false, true), 0, "still never past its capacity");
		assertEquals(4, DifferentialSum.engineLoad(8, 100, 0.5, false, false), 0);
	}

	@Test
	void junkReadsAsNothing() {
		assertEquals(0, DifferentialSum.outputImpact(Double.NaN, 10), 1e-9);
		assertEquals(0, DifferentialSum.outputImpact(500, 0), 1e-9);
		assertEquals(5, DifferentialSum.outputImpact(500, 100), 1e-9);
		assertEquals(0, DifferentialSum.engineLoad(Double.POSITIVE_INFINITY, Double.NaN), 1e-9);
		assertEquals(0, DifferentialSum.outputRpm(Double.NaN, Double.NaN), 1e-9);
	}
}
