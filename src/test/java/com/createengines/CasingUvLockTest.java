package com.createengines;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * A casing model turned onto a shaft's axis must keep its texture locked to the world: Create's connected textures read every
 * face as upright, so a texture that turns with the model draws its borders on the wrong sides.
 */
class CasingUvLockTest {

	private static final Path STATES = Path.of("src/generated/resources/assets/create_engines/blockstates");

	@Test
	void everyTurnedCasingVariantLocksItsTexture() throws IOException {
		int checked = 0;
		List<String> unlocked = new java.util.ArrayList<>();
		try (Stream<Path> files = Files.list(STATES)) {
			for (Path file : files.toList()) {
				String name = file.getFileName().toString();
				if (!name.contains("cased_") && !name.equals("crankshaft.json") && !name.equals("camshaft.json"))
					continue;
				for (String block : Files.readString(file).split("\\},?\\s*\"")) {
					if (!block.contains("casing/") && !block.contains("_casing/") && !block.contains("cased_"))
						continue;
					if (!block.contains("\"x\": 90"))
						continue;
					checked++;
					if (!block.contains("\"uvlock\": true"))
						unlocked.add(name + ": " + block.strip().split("\n")[0]);
				}
			}
		}
		assertTrue(checked > 0, "found no turned casing variant to check");
		assertTrue(unlocked.isEmpty(), "turned casing variants without uvlock: " + unlocked);
	}
}
