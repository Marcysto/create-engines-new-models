package com.createengines.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/** The config has been regrouped twice; no setting resets. */
class ConfigCarryOverTest {

	private static List<String> keys(String file) throws IOException {
		return Files.readAllLines(Path.of("src/test/resources/compat/" + file))
			.stream()
			.filter(line -> !line.isBlank())
			.toList();
	}

	@Test
	void everyServerKeyTheFirstVersionShippedHasANewHome() throws IOException {
		for (String key : keys("config-keys-1x-server.txt"))
			assertTrue(ConfigCarryOver.SERVER.containsKey(key), key + " would reset");
		assertEquals(keys("config-keys-1x-server.txt").size(), ConfigCarryOver.SERVER.size());
	}

	@Test
	void everyKeyOfTheFileBeforeItWasGroupedByTopicHasItsOwnNewHome() throws IOException {
		List<String> before = keys("config-keys-2x-server.txt");
		for (String key : before)
			assertTrue(ConfigCarryOver.REGROUP.containsKey(key), key + " would reset");
		assertEquals(before.size(), ConfigCarryOver.REGROUP.size());
		assertEquals(before.size(), Set.copyOf(ConfigCarryOver.REGROUP.values()).size());
	}

	/** The table is spelt by hand, so each end of it is held to the settings the source defines. */
	@Test
	void theTableLandsOnExactlyTheSettingsThereAre() throws IOException {
		Set<String> defined = Pattern.compile("value\\(\"([\\w.]+)\"")
			.matcher(Files.readString(Path.of("src/main/java/com/createengines/config/CEConfig.java")))
			.results()
			.map(found -> found.group(1))
			.collect(Collectors.toSet());
		Set<String> accounted = new HashSet<>(ConfigCarryOver.REGROUP.values());
		for (String added : ConfigCarryOver.ADDED_SINCE_REGROUP)
			assertTrue(accounted.add(added), added + " had an older key, so it is not a new setting");
		assertEquals(defined, accounted);
		ConfigCarryOver.REGROUP.forEach((from, to) -> assertEquals(from.substring(from.indexOf('.')),
			to.substring(to.indexOf('.')), "a setting moves section, it is not renamed"));
	}

	@Test
	void aFileFromBeforeTheTopicsIsMovedValueForValue() {
		Map<String, Object> file = Map.of("calibration.stressPerTorque", 40.0, "features.wearMode", true,
			"limits.maxCrankSegments", 128, "meta.carriedOver", true);
		Map<String, Object> defaults = new LinkedHashMap<>();
		defaults.put("meta.carriedOver", false);
		defaults.put("power.stressPerTorque", 78.7);
		defaults.put("wear.wearMode", false);
		defaults.put("wear.wearRate", 1.0);
		defaults.put("limits.maxCrankSegments", 64);
		Map<String, Object> now = ConfigCarryOver.regrouped(file::get, defaults).orElseThrow();
		assertEquals(List.copyOf(defaults.keySet()), List.copyOf(now.keySet()), "in the new file's order");
		assertEquals(40.0, now.get("power.stressPerTorque"));
		assertEquals(true, now.get("wear.wearMode"));
		assertEquals(1.0, now.get("wear.wearRate"), "a setting the old file did not have takes its default");
		assertEquals(128, now.get("limits.maxCrankSegments"));
		assertEquals(true, now.get("meta.carriedOver"), "or the 1.x file would be read again over these");
		assertTrue(ConfigCarryOver.regrouped(now::get, defaults).isEmpty(), "a file already grouped by topic is left alone");
	}

	@Test
	void aValueAlreadyUnderItsNewKeyWins() {
		Map<String, Object> file = Map.of("balance.fuelConsumption", 3.0, "fuel.fuelConsumption", 2.0);
		assertEquals(2.0, ConfigCarryOver.regrouped(file::get, Map.of("fuel.fuelConsumption", 1.0))
			.orElseThrow()
			.get("fuel.fuelConsumption"));
	}

	@Test
	void everyClientKeyTheFirstVersionShippedHasANewHome() throws IOException {
		for (String key : keys("config-keys-1x-client.txt"))
			assertTrue(ConfigCarryOver.CLIENT.containsKey(key), key + " would reset");
		assertEquals(keys("config-keys-1x-client.txt").size(), ConfigCarryOver.CLIENT.size());
	}

	@Test
	void noTwoOldKeysShareANewOne() {
		Set<String> seen = new HashSet<>();
		for (String now : ConfigCarryOver.SERVER.values())
			assertTrue(seen.add(now), now);
		seen.clear();
		for (String now : ConfigCarryOver.CLIENT.values())
			assertTrue(seen.add(now), now);
	}

	@Test
	void valuesFollowTheirKeysAndKeepTheirTypes() {
		Map<String, Object> old = new LinkedHashMap<>();
		old.put("engine.stressPerTorque", 40.0);
		old.put("engine.maxCrankSegments", 128);
		old.put("balance.fuelConsumption", 0.6);
		old.put("features.sparkFouling", false);
		ConfigCarryOver.Result result = ConfigCarryOver.carry(ConfigCarryOver.SERVER, old);
		assertEquals(40.0, result.moved().get("power.stressPerTorque"));
		assertEquals(128, result.moved().get("limits.maxCrankSegments"));
		assertEquals(0.6, result.moved().get("fuel.fuelConsumption"));
		assertEquals(false, result.moved().get("electrical.sparkFouling"));
		assertTrue(result.skipped().isEmpty());
	}

	@Test
	void anUnknownKeyIsLeftBehindAndSaid() {
		Map<String, Object> old = new LinkedHashMap<>();
		old.put("engine.somethingElse", 1);
		old.put("balance.fuelConsumption", 2.0);
		ConfigCarryOver.Result result = ConfigCarryOver.carry(ConfigCarryOver.SERVER, old);
		assertEquals(List.of("engine.somethingElse"), result.skipped());
		assertEquals(1, result.moved().size());
	}

	@Test
	void anEmptyOrNullFileCarriesNothing() {
		assertTrue(ConfigCarryOver.carry(ConfigCarryOver.CLIENT, Map.of()).moved().isEmpty());
		Map<String, Object> old = new LinkedHashMap<>();
		old.put("effects.bangVolume", null);
		assertFalse(ConfigCarryOver.carry(ConfigCarryOver.CLIENT, old).moved().containsKey("volume.bang"));
	}

	@Test
	void theNewNamesAreTheGroupedOnes() {
		assertEquals("volume.bang", ConfigCarryOver.CLIENT.get("effects.bangVolume"));
		assertEquals("effects.particles", ConfigCarryOver.CLIENT.get("effects.engineParticles"));
		assertEquals("limits.maxCouplingWalk", ConfigCarryOver.SERVER.get("engine.maxCouplingWalk"));
	}
}
