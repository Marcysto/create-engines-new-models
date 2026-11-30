package com.createengines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * GregTech CEu Modern's fluids work here because the shipped tags list them. Every entry must be optional, so the tags
 * still load without GregTech, and no crude or unrefined fluid of its may be listed anywhere.
 */
class GregTechFluidTagsTest {
	private static final Path DATA = Path.of("src/main/resources/data");

	@Test
	void exactlyTheseGregTechFluidsAreInTheShippedTags() throws IOException {
		Map<String, List<String>> expected = new LinkedHashMap<>();
		expected.put("c/tags/fluid/biodiesel.json", both("bio_diesel"));
		expected.put("c/tags/fluid/diesel.json", both("diesel", "cetane_boosted_diesel"));
		expected.put("c/tags/fluid/ethanol.json", both("ethanol"));
		expected.put("c/tags/fluid/gasoline.json", both("gasoline", "high_octane_gasoline"));
		expected.put("c/tags/fluid/methanol.json", both("methanol"));
		expected.put("c/tags/fluid/naphtha.json", both("naphtha"));
		expected.put("c/tags/fluid/plantoil.json", both("seed_oil"));
		expected.put("create_engines/tags/fluid/lubricants.json", both("lubricant"));

		Map<String, List<String>> found = new LinkedHashMap<>();
		try (Stream<Path> files = Files.walk(DATA)) {
			for (Path file : files.filter(path -> path.toString()
				.endsWith(".json"))
				.toList()) {
				String name = DATA.relativize(file)
					.toString()
					.replace('\\', '/');
				if (!name.contains("tags/fluid/"))
					continue;
				List<String> ids = gregTechEntries(file);
				if (!ids.isEmpty())
					found.put(name, ids);
			}
		}
		assertEquals(expected, found);
	}

	private static List<String> both(String... names) {
		List<String> ids = new ArrayList<>();
		for (String name : names) {
			ids.add("gtceu:" + name);
			ids.add("gtceu:flowing_" + name);
		}
		return ids;
	}

	private static List<String> gregTechEntries(Path file) throws IOException {
		JsonObject tag = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
			.getAsJsonObject();
		assertFalse(tag.has("replace"), () -> "a pack's own entries must be kept: " + file);
		List<String> ids = new ArrayList<>();
		for (JsonElement value : tag.getAsJsonArray("values")) {
			if (value.isJsonPrimitive()) {
				assertFalse(value.getAsString()
					.startsWith("gtceu:"), () -> "required: " + value);
				continue;
			}
			JsonObject entry = value.getAsJsonObject();
			String id = entry.get("id")
				.getAsString();
			if (!id.startsWith("gtceu:"))
				continue;
			assertFalse(entry.get("required")
				.getAsBoolean(), () -> "required: " + entry);
			ids.add(id);
		}
		return ids;
	}
}
