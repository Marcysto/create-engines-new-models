package com.createengines.content.transmission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Thirteen forward gears from twelve to one, neutral, reverse, and a panel setting past them for auto. */
class GearsTest {

	@Test
	void firstIsTwelveToOneAndThirteenthIsDirect() {
		assertEquals(12, Gears.ratio(Gears.FIRST), 1e-9);
		assertEquals(1, Gears.ratio(Gears.TOP), 1e-9);
	}

	@Test
	void configuredRatiosMoveFirstAndReverseAndTheSpreadBetween() {
		try {
			Gears.configure(6, 2);
			assertEquals(6, Gears.ratio(Gears.FIRST), 1e-9);
			assertEquals(1, Gears.ratio(Gears.TOP), 1e-9);
			assertEquals(2, Gears.ratio(Gears.REVERSE), 1e-9);
			assertEquals(-0.5f, Gears.speedModifier(Gears.REVERSE), 1e-6);
			for (int gear = Gears.FIRST + 1; gear <= Gears.TOP; gear++)
				assertTrue(Gears.ratio(gear) < Gears.ratio(gear - 1));
		} finally {
			Gears.configure(Gears.DEFAULT_LOWEST_RATIO, Gears.DEFAULT_REVERSE_RATIO);
		}
		assertEquals(12, Gears.ratio(Gears.FIRST), 1e-9);
	}

	@Test
	void nonsenseRatiosFallBackToTheDefaults() {
		try {
			Gears.configure(Double.NaN, -1);
			assertEquals(Gears.DEFAULT_LOWEST_RATIO, Gears.ratio(Gears.FIRST), 1e-9);
			assertEquals(Gears.DEFAULT_REVERSE_RATIO, Gears.ratio(Gears.REVERSE), 1e-9);
			Gears.configure(1, 0);
			assertEquals(Gears.DEFAULT_LOWEST_RATIO, Gears.ratio(Gears.FIRST), 1e-9);
		} finally {
			Gears.configure(Gears.DEFAULT_LOWEST_RATIO, Gears.DEFAULT_REVERSE_RATIO);
		}
	}

	@Test
	void everyGearIsTallerThanTheLastByAboutAQuarter() {
		for (int gear = Gears.FIRST + 1; gear <= Gears.TOP; gear++) {
			double step = Gears.ratio(gear - 1) / Gears.ratio(gear);
			assertTrue(step > 1.18 && step < 1.28, "Gear " + gear + " steps by " + step);
		}
	}

	@Test
	void neutralPassesNothingAndReverseTurnsBack() {
		assertEquals(0, Gears.speedModifier(Gears.NEUTRAL));
		assertTrue(Gears.speedModifier(Gears.REVERSE) < 0);
		assertEquals(1f, Gears.speedModifier(Gears.TOP), 1e-6);
		assertEquals(1 / 12f, Gears.speedModifier(Gears.FIRST), 1e-4);
	}

	@Test
	void autoIsASettingAndNotAPosition() {
		assertEquals("A", Gears.label(Gears.AUTO));
		assertEquals(Gears.POSITIONS - 1, Gears.clamp(Gears.AUTO));
		assertEquals(Gears.AUTO, Gears.clampSetting(99));
	}

	@Test
	void labelsAreNumbersExceptNeutralAndReverse() {
		assertEquals("N", Gears.label(Gears.NEUTRAL));
		assertEquals("R", Gears.label(Gears.REVERSE));
		assertEquals("7", Gears.label(7));
	}

	@Test
	void aDisplayLinkNamesNeutralAndReverseAndNumbersTheRest() {
		assertEquals("display.transmission.neutral", Gears.displayKey(Gears.NEUTRAL));
		assertEquals("display.transmission.reverse", Gears.displayKey(Gears.REVERSE));
		for (int gear = Gears.FIRST; gear <= Gears.TOP; gear++)
			assertEquals("display.transmission.gear", Gears.displayKey(gear));
		// A position past the end is kept in range like every other use of one
		assertEquals("display.transmission.reverse", Gears.displayKey(99));
		assertEquals("display.transmission.neutral", Gears.displayKey(-3));
	}

	@Test
	void redstoneStrengthIsTheGearThenReverseThenAuto() {
		assertEquals(-1, Gears.fromSignal(0));
		for (int gear = Gears.FIRST; gear <= Gears.TOP; gear++)
			assertEquals(gear, Gears.fromSignal(gear));
		assertEquals(Gears.REVERSE, Gears.fromSignal(14));
		assertEquals(Gears.AUTO, Gears.fromSignal(15));
	}

	@Test
	void noRedstoneStrengthIsNeutralAndNoneRunsPastAuto() {
		for (int signal = 1; signal <= 15; signal++)
			assertTrue(Gears.fromSignal(signal) != Gears.NEUTRAL, "Strength " + signal);
		assertEquals(-1, Gears.fromSignal(-4));
		assertEquals(Gears.AUTO, Gears.fromSignal(99));
	}

	@Test
	void anOldBlocksGearsLandOnTheSameRatios() {
		// Old first to fourth were 4, 2.5, 1.6 and 1 to one
		assertEquals(4, Gears.ratio(Gears.fromLegacy(1)), 0.3);
		assertEquals(2.5, Gears.ratio(Gears.fromLegacy(2)), 0.3);
		assertEquals(1.6, Gears.ratio(Gears.fromLegacy(3)), 0.15);
		assertEquals(1, Gears.ratio(Gears.fromLegacy(4)), 1e-9);
		assertEquals(Gears.REVERSE, Gears.fromLegacy(5));
		assertEquals(Gears.NEUTRAL, Gears.fromLegacy(0));
	}

	@Test
	void onlyTheThirteenAreForward() {
		assertTrue(Gears.isForward(Gears.FIRST) && Gears.isForward(Gears.TOP));
		assertTrue(!Gears.isForward(Gears.NEUTRAL) && !Gears.isForward(Gears.REVERSE));
	}

	@Test
	void ratiosThatWouldOverflowAFloatOrTheTableFallBackToTheDefaults() {
		try {
			// 1/1e-300 is past a float: the reverse output would turn infinitely fast
			Gears.configure(6, 1e-300);
			assertEquals(Gears.DEFAULT_REVERSE_RATIO, Gears.ratio(Gears.REVERSE), 1e-9);
			assertTrue(Float.isFinite(Gears.speedModifier(Gears.REVERSE)));
			// A first gear this tall has a speed of nothing as a float, which would read as neutral
			Gears.configure(1e300, 3);
			assertEquals(Gears.DEFAULT_LOWEST_RATIO, Gears.ratio(Gears.FIRST), 1e-9);
			Gears.configure(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);
			assertEquals(Gears.DEFAULT_LOWEST_RATIO, Gears.ratio(Gears.FIRST), 1e-9);
			assertEquals(Gears.DEFAULT_REVERSE_RATIO, Gears.ratio(Gears.REVERSE), 1e-9);
			// The edges of what is taken are taken
			Gears.configure(Gears.MAX_RATIO, Gears.MIN_REVERSE_RATIO);
			assertEquals(Gears.MAX_RATIO, Gears.ratio(Gears.FIRST), 1e-9);
			assertEquals(Gears.MIN_REVERSE_RATIO, Gears.ratio(Gears.REVERSE), 1e-9);
			for (int gear = Gears.FIRST; gear <= Gears.TOP; gear++)
				assertTrue(Gears.speedModifier(gear) > 0, "Gear " + gear);
		} finally {
			Gears.configure(Gears.DEFAULT_LOWEST_RATIO, Gears.DEFAULT_REVERSE_RATIO);
		}
	}

	@Test
	void everyConfigurableFirstGearGivesFiniteDistinctlyOrderedRatios() {
		try {
			for (double first : new double[] {1.5, 2, 12, 40}) {
				Gears.configure(first, 3);
				assertEquals(1, Gears.ratio(Gears.TOP), 1e-9);
				for (int gear = Gears.FIRST + 1; gear <= Gears.TOP; gear++)
					assertTrue(Gears.ratio(gear) <= Gears.ratio(gear - 1), "First " + first + ", gear " + gear);
			}
		} finally {
			Gears.configure(Gears.DEFAULT_LOWEST_RATIO, Gears.DEFAULT_REVERSE_RATIO);
		}
	}

	@Test
	void positionsOutOfRangeAreKeptInRangeForRatioAndSpeed() {
		assertEquals(0, Gears.ratio(-5), 0);
		assertEquals(Gears.ratio(Gears.REVERSE), Gears.ratio(500), 0);
		assertEquals(0f, Gears.speedModifier(-1), 0);
		assertTrue(Gears.speedModifier(Integer.MAX_VALUE) < 0);
		assertEquals("N", Gears.label(-1));
		assertEquals("A", Gears.label(Integer.MAX_VALUE));
		assertEquals(0, Gears.clampSetting(-9));
	}

	@Test
	void anOldBlocksUnknownPositionsBecomeNeutral() {
		assertEquals(Gears.NEUTRAL, Gears.fromLegacy(6));
		assertEquals(Gears.NEUTRAL, Gears.fromLegacy(-1));
	}
}
