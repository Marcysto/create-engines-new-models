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
	void junkReadsAsNothing() {
		assertEquals(0, DifferentialSum.outputImpact(Double.NaN, 10), 1e-9);
		assertEquals(0, DifferentialSum.outputImpact(500, 0), 1e-9);
		assertEquals(5, DifferentialSum.outputImpact(500, 100), 1e-9);
		assertEquals(0, DifferentialSum.engineLoad(Double.POSITIVE_INFINITY, Double.NaN), 1e-9);
		assertEquals(0, DifferentialSum.outputRpm(Double.NaN, Double.NaN), 1e-9);
	}
}
