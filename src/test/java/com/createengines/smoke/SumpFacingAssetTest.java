package com.createengines.smoke;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** The oil pan's model has its drain plug to the south, so each facing turns it round from there. */
class SumpFacingAssetTest {

	@Test
	void eachFacingTurnsTheModelFromSouth() throws IOException {
		JsonObject variants = JsonParser
			.parseString(Files.readString(Path.of("src/generated/resources/assets/create_engines/blockstates/sump.json")))
			.getAsJsonObject()
			.getAsJsonObject("variants");
		assertEquals(4, variants.size());
		Map.of("south", 0, "west", 90, "north", 180, "east", 270)
			.forEach((facing, turn) -> {
				JsonObject variant = variants.getAsJsonObject("facing=" + facing);
				assertEquals(turn.intValue(), variant.has("y") ? variant.get("y")
					.getAsInt() : 0, facing);
				assertEquals("create_engines:block/sump/block", variant.get("model")
					.getAsString());
			});
	}
}
