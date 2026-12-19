package com.createengines;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.Test;

/** Every Ponder schematic is a non-empty gzip stream; an empty file only fails in the game, as an EOFException. */
class PonderSchematicsReadableTest {

	private static final Path PONDER = Path.of("")
		.toAbsolutePath()
		.resolve("src/main/resources/assets/create_engines/ponder");

	@Test
	void everySchematicIsReadableGzip() throws IOException {
		int seen = 0;
		try (var files = Files.list(PONDER)) {
			for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".nbt"))::iterator) {
				try (InputStream in = new GZIPInputStream(Files.newInputStream(file))) {
					assertTrue(in.readAllBytes().length > 0, file.getFileName() + " has content");
				}
				seen++;
			}
		}
		assertTrue(seen > 0, "schematics found");
	}
}
