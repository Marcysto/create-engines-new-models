package com.createengines.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.config.Temperatures.Unit;

class TemperaturesTest {

	@Test
	void celsiusIsTheNumberWithItsSign() {
		assertEquals("90°C", Temperatures.format(90, Unit.CELSIUS));
		assertEquals("-273°C", Temperatures.format(-273, Unit.CELSIUS));
	}

	@Test
	void fahrenheitConvertsAbsoluteTemperatures() {
		assertEquals("32°F", Temperatures.format(0, Unit.FAHRENHEIT));
		assertEquals("212°F", Temperatures.format(100, Unit.FAHRENHEIT));
		assertEquals("68°F", Temperatures.format(20, Unit.FAHRENHEIT));
		assertEquals("194°F", Temperatures.format(90, Unit.FAHRENHEIT));
		assertEquals("-40°F", Temperatures.format(-40, Unit.FAHRENHEIT));
	}

	@Test
	void aDifferenceTakesNoOffset() {
		assertEquals(10, Temperatures.difference(10, Unit.CELSIUS));
		assertEquals(18, Temperatures.difference(10, Unit.FAHRENHEIT));
		assertEquals(0, Temperatures.difference(0, Unit.FAHRENHEIT));
	}

	@Test
	void theDefaultUnitIsCelsius() {
		assertEquals(Unit.CELSIUS, Unit.values()[0]);
	}

	@Test
	void aSavedChoiceNamesItsUnitAndAnythingUnknownIsCelsius() {
		assertEquals(Unit.CELSIUS, Temperatures.unitOf(0));
		assertEquals(Unit.FAHRENHEIT, Temperatures.unitOf(1));
		assertEquals(Unit.CELSIUS, Temperatures.unitOf(2));
		assertEquals(Unit.CELSIUS, Temperatures.unitOf(-1));
		assertEquals(Unit.CELSIUS, Temperatures.unitOf(Integer.MIN_VALUE));
		assertEquals(Unit.CELSIUS, Temperatures.unitOf(Integer.MAX_VALUE));
	}

	@Test
	void aDisplayLinkMadeBeforeTheChoiceExistedReadsInCelsius() {
		// An unset key reads as 0 from a compound tag.
		assertEquals("90\u00b0C", Temperatures.format(90, Temperatures.unitOf(0)));
		assertEquals("194\u00b0F", Temperatures.format(90, Temperatures.unitOf(1)));
	}

	@Test
	void fahrenheitRoundsToWholeDegrees() {
		assertEquals(1, Temperatures.fahrenheit(-17)); // 1.4 -> 1 (-17 C is 1.4 F)
		assertEquals(34, Temperatures.fahrenheit(1)); // 33.8
		assertEquals(37, Temperatures.fahrenheit(3)); // 37.4
		assertEquals(39, Temperatures.fahrenheit(4)); // 39.2
		assertEquals(41, Temperatures.fahrenheit(5));
		assertEquals(-459, Temperatures.fahrenheit(-273)); // -459.4
	}

	@Test
	void fahrenheitNeverRunsBackwardsAsCelsiusRises() {
		int last = Temperatures.fahrenheit(-300);
		for (int c = -299; c <= 2000; c++) {
			int f = Temperatures.fahrenheit(c);
			assertTrue(f > last, "Fahrenheit must rise with Celsius at " + c);
			assertTrue(f - last <= 2, "no gap wider than two degrees at " + c);
			last = f;
		}
	}

	@Test
	void theGaugeRangeStaysReadableInBothUnits() {
		for (int c : new int[] {20, 90, 130, 150, 200}) {
			assertTrue(Temperatures.format(c, Unit.CELSIUS).endsWith("\u00b0C"));
			assertTrue(Temperatures.format(c, Unit.FAHRENHEIT).endsWith("\u00b0F"));
		}
		assertEquals("68\u00b0F", Temperatures.format(20, Unit.FAHRENHEIT));
		assertEquals("302\u00b0F", Temperatures.format(150, Unit.FAHRENHEIT));
	}

	@Test
	void aDifferenceKeepsItsSignAndScalesOnlyInFahrenheit() {
		assertEquals(-18, Temperatures.difference(-10, Unit.FAHRENHEIT));
		assertEquals(-10, Temperatures.difference(-10, Unit.CELSIUS));
		assertEquals(Temperatures.fahrenheit(100) - Temperatures.fahrenheit(0), Temperatures.difference(100, Unit.FAHRENHEIT));
	}

	@Test
	void everyUnitFormatsToItsOwnSign() {
		for (Unit unit : Unit.values()) {
			String text = Temperatures.format(37, unit);
			assertTrue(text.endsWith(unit == Unit.CELSIUS ? "\u00b0C" : "\u00b0F"), text);
		}
	}
}
