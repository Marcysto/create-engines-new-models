package com.createengines;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

/**
 * The Split Pin has a page of its own (2.9): it opens first from the item, has its schematic, and says what a player needs to fit
 * one and set it, read from the shipped lang file as {@link PonderCoverageTest} reads the other pages.
 */
class SplitPinPonderTest {

	private static final Path LANG = Path.of("src/generated/resources/assets/create_engines/lang/en_us.json");
	private static final Path PLUGIN = Path.of("src/main/java/com/createengines/ponder/CEPonderPlugin.java");
	private static final Path SCHEMATIC = Path.of("src/main/resources/assets/create_engines/ponder/split_pin.nbt");

	@Test
	void theSplitPinPageSaysHowToFitAndSetIt() throws IOException {
		Map<String, String> lang = new Gson().fromJson(Files.readString(LANG, StandardCharsets.UTF_8),
			new TypeToken<TreeMap<String, String>>() {
			}.getType());
		StringBuilder page = new StringBuilder();
		lang.forEach((key, value) -> {
			if (key.startsWith("create_engines.ponder.split_pin."))
				page.append(value)
					.append('\n');
		});
		List<String> missing = new ArrayList<>();
		for (String fact : new String[] {"Fitting a Split Pin", "connecting rod", "Split Pin Angle", "5°", "270° and 450°",
			"every 360°", "Smooth style", "Sneak with an empty hand"})
			if (!page.toString()
				.contains(fact))
				missing.add(fact);
		assertTrue(missing.isEmpty(), "the split_pin Ponder page no longer says " + missing + " (run runData after a scene change)");
	}

	@Test
	void theItemOpensItsOwnPageFirst() throws IOException {
		String plugin = Files.readString(PLUGIN, StandardCharsets.UTF_8);
		int own = plugin.indexOf("addStoryBoard(\"split_pin\"");
		int vee = plugin.indexOf("addStoryBoard(\"compact_v\"");
		assertTrue(own >= 0, "no split_pin page registered");
		assertTrue(own < vee, "the Split Pin's own page is registered after the V page, so the item opens on the wrong one");
		assertTrue(Files.exists(SCHEMATIC), "no schematic for the split_pin page: run tools/ponder_schematics.py");
	}
}
