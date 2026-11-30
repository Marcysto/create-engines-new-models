package com.createengines.compat;

import static org.junit.jupiter.api.Assertions.assertTrue;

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

/**
 * Crafts &amp; Additions tags its bioethanol {@code c:biofuel} only, so it burns here because the shipped ethanol tag lists
 * it. The entries must be optional, so the tag still loads without that mod.
 */
class CreateAdditionFluidTagsTest {

	@Test
	void itsBioethanolIsInTheEthanolTagAndIsNotRequired() throws IOException {
		JsonObject tag = JsonParser
			.parseString(Files.readString(Path.of("src/main/resources/data/c/tags/fluid/ethanol.json"),
				StandardCharsets.UTF_8))
			.getAsJsonObject();
		List<String> optional = new ArrayList<>();
		for (JsonElement value : tag.getAsJsonArray("values")) {
			if (value.isJsonObject() && !value.getAsJsonObject()
				.get("required")
				.getAsBoolean())
				optional.add(value.getAsJsonObject()
					.get("id")
					.getAsString());
		}
		assertTrue(optional.containsAll(List.of("createaddition:bioethanol", "createaddition:flowing_bioethanol")),
			() -> "optional entries: " + optional);
	}
}
