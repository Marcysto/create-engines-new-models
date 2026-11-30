package com.createengines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** The shipped lubricant and coolant tags: other mods' fluids only, each optional, so a tag loads without that mod. */
class LubricantTagsTest {

	@Test
	void theLubricantsArePetrochemsTfmgsAndGregTechsAndNothingIsRequired() throws IOException {
		assertEquals(List.of("petrochem:lubricant", "petrochem:flowing_lubricant", "tfmg:lubrication_oil",
			"tfmg:flowing_lubrication_oil", "gtceu:lubricant", "gtceu:flowing_lubricant"), optionalEntries("lubricants"));
	}

	@Test
	void theCoolantIsTfmgsAndNothingIsRequired() throws IOException {
		assertEquals(List.of("tfmg:cooling_fluid", "tfmg:flowing_cooling_fluid"), optionalEntries("coolants"));
	}

	private static List<String> optionalEntries(String name) throws IOException {
		JsonObject tag = JsonParser
			.parseString(Files.readString(Path.of("src/main/resources/data/create_engines/tags/fluid/" + name + ".json"),
				StandardCharsets.UTF_8))
			.getAsJsonObject();
		assertFalse(tag.has("replace"), "a pack's own entries must be kept");
		List<String> ids = new ArrayList<>();
		for (JsonElement value : tag.getAsJsonArray("values")) {
			JsonObject entry = value.getAsJsonObject();
			assertFalse(entry.get("required")
				.getAsBoolean(), () -> "required: " + entry);
			ids.add(entry.get("id")
				.getAsString());
		}
		return ids;
	}
}
