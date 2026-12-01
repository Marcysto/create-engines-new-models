package com.createengines;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * A multipart model breaks in the particles of its first part, whichever state is broken. A pipe that listed its casing
 * first broke in casing particles when bare: an intake manifold has to break in copper.
 */
class PipeParticleOrderTest {

	private static final Path STATES = Path.of("src/generated/resources/assets/create_engines/blockstates");

	@Test
	void everyPipeListsItsOwnModelBeforeTheCasings() throws IOException {
		int pipes = 0;
		List<Path> files;
		try (Stream<Path> found = Files.list(STATES)) {
			files = found.toList();
		}
		for (Path file : files) {
			JsonObject state = JsonParser.parseString(Files.readString(file))
				.getAsJsonObject();
			if (!state.has("multipart"))
				continue;
			JsonArray parts = state.getAsJsonArray("multipart");
			if (!parts.toString()
				.contains("\"encased\":\"true\""))
				continue;
			pipes++;
			String first = parts.get(0)
				.getAsJsonObject()
				.getAsJsonObject("apply")
				.get("model")
				.getAsString();
			assertFalse(first.contains("casing"), file.getFileName() + " breaks in the particles of " + first);
		}
		assertTrue(pipes >= 5, "found only " + pipes + " pipes with a casing");
	}
}
