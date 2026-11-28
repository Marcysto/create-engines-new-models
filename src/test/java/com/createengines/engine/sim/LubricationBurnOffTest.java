package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** An engine fed an oil that burns off (plant oil) runs on fresh oil; engine oil still ages. */
class LubricationBurnOffTest {

	private static OilSupply supply(double share, boolean burnsOff) {
		return new OilSupply() {
			@Override
			public double draw(double mb) {
				return mb * share;
			}

			@Override
			public double lubricity() {
				return burnsOff ? 0.6 : 1;
			}

			@Override
			public boolean burnsOff() {
				return burnsOff;
			}
		};
	}

	/** A minute of an eight-part engine at ten revolutions a second, ageing as the controller ages it. */
	private static Lubrication run(OilSupply supply, double condition) {
		Lubrication oil = new Lubrication(1);
		oil.setCondition(condition);
		for (int tick = 0; tick < 1200; tick++) {
			oil.update(0.5, 0.05, 8, supply);
			oil.age(0.5, oil.stress(Thermal.NORMAL, false));
		}
		return oil;
	}

	@Test
	void plantOilKeepsTheConditionNew() {
		assertTrue(run(supply(1, true), 1).condition() > 0.999);
	}

	@Test
	void plantOilFreshensSpentOil() {
		assertTrue(run(supply(1, true), 0.1).condition() > 0.999);
	}

	@Test
	void engineOilStillAges() {
		assertTrue(run(supply(1, false), 1).condition() < 0.85);
	}

	@Test
	void anEmptySupplyFreshensNothing() {
		assertTrue(run(supply(0, true), 0.5).condition() <= 0.5);
	}

	@Test
	void freshnessReturnsGraduallyAndNeverPassesNew() {
		Lubrication oil = new Lubrication(1);
		oil.setCondition(0.5);
		oil.update(0.5, 0.05, 8, supply(1, true));
		assertEquals(0.5125, oil.condition(), 1e-12);
		oil.setCondition(0.999);
		oil.update(0.5, 0.05, 8, supply(1, true));
		assertEquals(1, oil.condition(), 0);
	}

	@Test
	void anOrdinarySupplyDoesNotBurnOff() {
		assertEquals(false, OilSupply.NONE.burnsOff());
	}
}
