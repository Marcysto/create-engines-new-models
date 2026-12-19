package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The publish workflow refuses a tag whose record still holds the open-box text anywhere. The template's intro once
 * quoted that text, so every record copied from it failed the check on a fully ticked record (the first 2.6.0 tag).
 * Open boxes belong only at the start of a list item, where filling in the record ticks them.
 */
class ReleaseTemplateTest {

	private static final String OPEN_BOX = "[ ]";

	@Test
	void openBoxesAppearOnlyAsListItems() throws IOException {
		List<String> stray = Files.readAllLines(Path.of("docs/releases/TEMPLATE.md"))
			.stream()
			.filter(line -> line.contains(OPEN_BOX))
			.filter(line -> !line.stripLeading().startsWith("- " + OPEN_BOX) || line.indexOf(OPEN_BOX) != line.lastIndexOf(OPEN_BOX))
			.toList();
		assertEquals(List.of(), stray, "open-box text outside a box would fail the publish check once every box is ticked");
	}

	/** The publish workflow takes the first line starting with this text as the port's channel. */
	@Test
	void thePortChannelLineIsThereOnceForTheAuthorToFill() throws IOException {
		List<String> lines = Files.readAllLines(Path.of("docs/releases/TEMPLATE.md"))
			.stream()
			.filter(line -> line.startsWith("Forge 1.20.1 channel:"))
			.toList();
		assertEquals(List.of("Forge 1.20.1 channel:"), lines);
		assertTrue(Files.readString(Path.of(".github/workflows/publish.yml"))
			.contains("s/^Forge 1\\.20\\.1 channel://p"), "publish.yml reads the same line the template has");
	}
}
