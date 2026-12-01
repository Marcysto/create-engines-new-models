package com.createengines.smoke;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The Diesel Generators row's own ignore list covers the one loot table its jar cannot load, and nothing wider. */
class DieselGeneratorsLogAllowlistTest {

	private static final String ERROR = "[01Dec2026 02:44:06.595] [Worker-Main-3/ERROR] "
		+ "[net.minecraft.world.level.storage.loot.LootDataType/]: Couldn't parse element "
		+ "ResourceKey[minecraft:root / minecraft:loot_table]:";

	private static String missing(String table, String item) {
		return ERROR + table + " - Unknown registry key in ResourceKey[minecraft:root / minecraft:item]: " + item;
	}

	private static final String LEFTOVER = missing("createdieselgenerators:blocks/andesite_girder_strut",
		"createdieselgenerators:andesite_girder_strut");

	private static List<LogScanner.Finding> scan(String list, String line) throws IOException {
		return new LogScanner().configure(Files.readString(Path.of("src/smoke", list), StandardCharsets.UTF_8))
			.scan(List.of(line));
	}

	@Test
	void theLeftoverLootTableIsIgnored() throws IOException {
		assertTrue(scan("log-allowlist-diesel-generators.txt", LEFTOVER).isEmpty());
	}

	@Test
	void anyOtherLootTableThatFailsToLoadStillFails() throws IOException {
		for (String line : new String[] {
			missing("createdieselgenerators:blocks/pumpjack_hole", "createdieselgenerators:pumpjack_hole"),
			missing("create_engines:blocks/battery", "create_engines:battery"),
			// The same table failing over something else is a different fault
			missing("createdieselgenerators:blocks/andesite_girder_strut", "create_engines:battery")})
			assertFalse(scan("log-allowlist-diesel-generators.txt", line).isEmpty(), line);
	}

	@Test
	void theSharedListDoesNotIgnoreIt() throws IOException {
		assertFalse(scan("log-allowlist.txt", LEFTOVER).isEmpty());
	}

	@Test
	void theCompatibilityScoreUsesTheList() throws IOException {
		String rows = Files.readString(Path.of("src/smoke/compat-rows.json"), StandardCharsets.UTF_8);
		assertTrue(rows.contains("src/smoke/log-allowlist-diesel-generators.txt"));
	}
}
