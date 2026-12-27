package com.createengines.smoke;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The Connected row's own ignore list covers the dyeing catalysts' loot tables its jar cannot load, and nothing wider. */
class ConnectedLogAllowlistTest {

	private static final String LIST = "log-allowlist-connected.txt";

	private static String missing(String table, String item) {
		return "[26Dec2026 18:36:54.770] [Worker-Main-3/ERROR] [net.minecraft.world.level.storage.loot.LootDataType/]: "
			+ "Couldn't parse element ResourceKey[minecraft:root / minecraft:loot_table]:" + table
			+ " - Unknown registry key in ResourceKey[minecraft:root / minecraft:item]: " + item;
	}

	private static String catalyst(String colour) {
		return "create_connected:dye_depot_" + colour + "_fan_dyeing_catalyst";
	}

	private static String table(String item) {
		return item.replace(":", ":blocks/");
	}

	private static List<LogScanner.Finding> scan(String list, String line) throws IOException {
		return new LogScanner().configure(Files.readString(Path.of("src/smoke", list), StandardCharsets.UTF_8))
			.scan(List.of(line));
	}

	@Test
	void theCatalystsLootTablesAreIgnored() throws IOException {
		for (String colour : new String[] {"amber", "maroon", "navy"})
			assertTrue(scan(LIST, missing(table(catalyst(colour)), catalyst(colour))).isEmpty(), colour);
	}

	@Test
	void anyOtherLootTableThatFailsToLoadStillFails() throws IOException {
		for (String line : new String[] {
			missing("create_connected:blocks/item_silo", "create_connected:item_silo"),
			missing("create_engines:blocks/battery", "create_engines:battery"),
			// A catalyst's table failing over something else is a different fault
			missing(table(catalyst("amber")), "create_engines:battery"),
			missing(table(catalyst("amber")), catalyst("maroon"))})
			assertFalse(scan(LIST, line).isEmpty(), line);
	}

	@Test
	void theSharedListDoesNotIgnoreThem() throws IOException {
		assertFalse(scan("log-allowlist.txt", missing(table(catalyst("amber")), catalyst("amber"))).isEmpty());
	}

	@Test
	void theRowAndItsScoreUseTheList() throws IOException {
		assertTrue(Files.readString(Path.of("src/smoke/compat-rows.json"), StandardCharsets.UTF_8)
			.contains("src/smoke/" + LIST));
		assertTrue(Files.readString(Path.of("gradle/compat-rows.gradle"), StandardCharsets.UTF_8)
			.contains("src/smoke/" + LIST));
	}
}
