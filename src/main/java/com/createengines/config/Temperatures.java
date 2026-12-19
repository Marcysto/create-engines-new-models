package com.createengines.config;

/**
 * Temperatures as a player reads them. The simulation, the saved data and the API stay in Celsius; only the text a player sees
 * changes, by the client setting {@code units.temperature}. Every figure passed in is an absolute temperature, never a difference.
 */
public final class Temperatures {

	public enum Unit {
		CELSIUS, FAHRENHEIT
	}

	private Temperatures() {
	}

	/** An absolute temperature in whole degrees Celsius, as text in the player's chosen unit, with its unit sign. */
	public static String format(int celsius) {
		return format(celsius, CEClientConfig.temperatureUnit());
	}

	public static String format(int celsius, Unit unit) {
		return unit == Unit.FAHRENHEIT ? fahrenheit(celsius) + "°F" : celsius + "°C";
	}

	/** Whole degrees Fahrenheit for an absolute temperature in whole degrees Celsius. */
	public static int fahrenheit(int celsius) {
		return (int) Math.round(celsius * 1.8 + 32);
	}

	/** The unit a saved choice index names: 1 is Fahrenheit, anything else (0, a missing key, a corrupt value) is Celsius. */
	public static Unit unitOf(int index) {
		return index == 1 ? Unit.FAHRENHEIT : Unit.CELSIUS;
	}

	/** A difference between two temperatures, in degrees of the chosen unit: only the 1.8 applies, with no offset. */
	public static int difference(int celsiusDifference, Unit unit) {
		return unit == Unit.FAHRENHEIT ? (int) Math.round(celsiusDifference * 1.8) : celsiusDifference;
	}
}
