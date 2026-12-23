package com.createengines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.createengines.compat.sable.PropWash;
import com.createengines.engine.sim.Radiator;

class PropWashTest {

	@Test
	void aSmallPropellerAtItsDefaultScaleStandsForAFanAtTheSameRpm() {
		// Aeronautics' small propellers give 0.1 airflow a unit of RPM
		assertEquals(64, PropWash.rpm(6.4), 1e-9);
		assertEquals(16, PropWash.rpm(-1.6), 1e-9);
	}

	@Test
	void noAirflowAndNoNumberAreNoFan() {
		assertEquals(0, PropWash.rpm(0));
		assertEquals(0, PropWash.rpm(Double.NaN));
	}

	@Test
	void noPropellerCountsForMoreThanFullFan() {
		assertEquals(Radiator.FAN_FULL_RPM, PropWash.MAX_RPM);
		assertEquals(PropWash.MAX_RPM, PropWash.rpm(1e9));
		assertEquals(PropWash.MAX_RPM, PropWash.rpm(Double.POSITIVE_INFINITY));
	}

	@Test
	void aWideWashReachesBesideItsAxisAndANarrowOneDoesNot() {
		assertEquals(true, PropWash.reaches(2, 0, 2.5));
		assertEquals(true, PropWash.reaches(2, 2, 3));
		assertEquals(false, PropWash.reaches(2, 2, 2.5));
		assertEquals(false, PropWash.reaches(1, 0, 0));
		assertEquals(false, PropWash.reaches(1, 0, Double.NaN));
	}
}
