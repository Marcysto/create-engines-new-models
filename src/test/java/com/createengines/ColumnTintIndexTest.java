package com.createengines;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

/**
 * The column colour handler tints the sight windows, which are tint index 1. Break particles always ask for index 0, so a face
 * on index 0 would also tint the particles the colour of the oil in the window.
 */
class ColumnTintIndexTest {

	private static final Path MODELS = Path.of("")
		.toAbsolutePath()
		.resolve("src/main/resources/assets/create_engines/models/block/column_section");

	@Test
	void columnWindowsAreTintIndexOneSoParticlesStayPlain() throws Exception {
		String active = Files.readString(MODELS.resolve("active.json"));
		assertTrue(active.contains("\"tintindex\": 1"), "the lit windows are tinted");
		assertFalse(active.contains("\"tintindex\": 0"), "index 0 is what break particles use");
	}
}
