package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

/**
 * The temperature unit setting ({@code units.temperature}) works because a line that shows a temperature takes one finished
 * string from {@code Temperatures.format}, unit sign inside. A language line that puts a degree sign after an argument
 * would show Celsius to a player who chose Fahrenheit, and the English and every translation must agree.
 */
class TemperatureLangGuardTest {

	private static final Path ENGLISH = Path.of("src/generated/resources/assets/create_engines/lang/en_us.json");
	private static final Path SHIPPED = Path.of("src/main/resources/assets/create_engines/lang");

	/** An argument followed (with at most a space between) by a degree sign and C or F. */
	private static final Pattern BARE_UNIT = Pattern.compile("%(\\d+\\$)?s ?°\\s?[CF]");

	/**
	 * Lines that are meant to stay Celsius, each with its reason. The Display Link summary board is built on the server for
	 * every player who reads it, so one player's client setting cannot reach it; only the Engine Temperature source has its own
	 * unit choice (saved with the link) and it builds its text through {@code Temperatures.format}, not through this line.
	 */
	private static final Set<String> CELSIUS_ON_PURPOSE = Set.of("create_engines.display.engine.temperature");

	@Test
	void noLineHasADegreeSignAfterAnArgumentExceptTheOnesThatStayCelsius() throws IOException {
		List<String> bad = new ArrayList<>();
		check(ENGLISH, bad);
		try (Stream<Path> files = Files.list(SHIPPED)) {
			for (Path file : files.filter(f -> f.toString()
				.endsWith(".json"))
				.sorted()
				.toList())
				check(file, bad);
		}
		assertTrue(bad.isEmpty(), "Put the unit inside the argument (Temperatures.format) instead of after it: " + bad);
	}

	@Test
	void theExemptLinesStillExistAndStillSayCelsius() throws IOException {
		Map<String, String> english = read(ENGLISH);
		for (String key : CELSIUS_ON_PURPOSE) {
			String value = english.get(key);
			assertTrue(value != null, "An exemption for a line that is gone: " + key);
			assertTrue(BARE_UNIT.matcher(value)
				.find(), "The line no longer needs its exemption, so remove it: " + key);
			assertTrue(value.contains("°C"), key + " is exempt because it stays Celsius: " + value);
		}
	}

	@Test
	void theGuardSeesWhatItIsFor() {
		for (String text : List.of("Temp %1$s°C", "Hot: %s°F", "%2$s °C", "Charge %1$s° C"))
			assertTrue(BARE_UNIT.matcher(text)
				.find(), text);
		for (String text : List.of("Temp %1$s", "Settles near 90°C", "%1$s° early", "%1$s cylinders, %2$s°: %3$s",
			"%1$s degrees Celsius", "Press C to continue"))
			assertEquals(false, BARE_UNIT.matcher(text)
				.find(), text);
	}

	private static void check(Path file, List<String> bad) throws IOException {
		read(file).forEach((key, value) -> {
			if (!CELSIUS_ON_PURPOSE.contains(key) && BARE_UNIT.matcher(value)
				.find())
				bad.add(file.getFileName() + " " + key + ": " + value);
		});
	}

	private static Map<String, String> read(Path file) throws IOException {
		return new Gson().fromJson(Files.readString(file, StandardCharsets.UTF_8), new TypeToken<TreeMap<String, String>>() {
		}.getType());
	}
}
