package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BatteryEnergyTest {

	@Test
	void sparksConvertToWholeEnergyAndBack() {
		assertEquals(200, BatteryEnergy.toEnergy(1));
		assertEquals(100, BatteryEnergy.toEnergy(0.5));
		assertEquals(1.0, BatteryEnergy.toSparks(200), 1e-9);
	}

	@Test
	void fillingRoomRoundsUpSoThatABatteryCanBeFilled() {
		assertEquals(200, BatteryEnergy.toEnergyNeeded(1));
		assertEquals(1, BatteryEnergy.toEnergyNeeded(0.001));
		assertEquals(101, BatteryEnergy.toEnergyNeeded(0.501));
		assertEquals(0, BatteryEnergy.toEnergyNeeded(0));
		assertEquals(0, BatteryEnergy.toEnergyNeeded(-5));
		assertEquals(0, BatteryEnergy.toEnergyNeeded(Double.NaN));
		assertEquals(Integer.MAX_VALUE, BatteryEnergy.toEnergyNeeded(Double.POSITIVE_INFINITY));
	}

	@Test
	void chargeIsShownAsWholeGroupedEnergy() {
		assertEquals("40,000", BatteryEnergy.shown(200));
		assertEquals("160,000", BatteryEnergy.shown(800));
		assertEquals("100", BatteryEnergy.shown(0.5));
		// A float sum a hair under a full battery still reads as full
		assertEquals("40,000", BatteryEnergy.shown(199.99999f));
		assertEquals("0", BatteryEnergy.shown(-1));
		assertEquals("0", BatteryEnergy.shown(Double.NaN));
	}

	@Test
	void hostileValuesGiveNothingAndNeverOverflow() {
		assertEquals(0, BatteryEnergy.toEnergy(-5));
		assertEquals(0, BatteryEnergy.toEnergy(Double.NaN));
		assertEquals(Integer.MAX_VALUE, BatteryEnergy.toEnergy(Double.POSITIVE_INFINITY));
		assertEquals(Integer.MAX_VALUE, BatteryEnergy.toEnergy(1e30));
		assertEquals(0, BatteryEnergy.toSparks(-1));
		assertEquals(0, BatteryEnergy.toSparks(0));
	}

	@Test
	void anAlternatorsDefaultOutputBuysBackExactlyWhatItCharged() {
		// 2 FE per RPM a tick (default alternatorEnergy) against 0.01 sparks per RPM a tick
		assertEquals(BatteryEnergy.FE_PER_SPARK, Math.round(2.0 / 0.01));
	}
}
