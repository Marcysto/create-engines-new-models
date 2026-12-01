package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * The two copies of the FAQ in docs/FAQ.md are pasted whole into places with a length limit and no links of their own. They
 * had grown past the limit, and one answer had a link in it.
 */
class FaqDocsTest {

	/** Discord's limit for a message. */
	private static final int LIMIT = 2000;

	private static List<String> copies() throws IOException {
		Matcher block = Pattern.compile("```text\n(.*?)\n```", Pattern.DOTALL)
			.matcher(Files.readString(Path.of("docs/FAQ.md"))
				.replace("\r\n", "\n"));
		List<String> found = new ArrayList<>();
		while (block.find())
			found.add(block.group(1));
		assertEquals(2, found.size(), "docs/FAQ.md should hold the pinned comment and the Discord message");
		return found;
	}

	@Test
	void eachCopyFitsInAMessage() throws IOException {
		for (String copy : copies())
			assertTrue(copy.length() <= LIMIT, copy.length() + " characters, and only " + LIMIT + " fit: " + copy.lines()
				.findFirst()
				.orElse(""));
	}

	@Test
	void noCopyHasALinkInIt() throws IOException {
		for (String copy : copies())
			assertTrue(!copy.contains("]("), "neither place shows a Markdown link");
	}

	/** The copies say the same but for their bold, and where each sends a reader for help and with bugs. */
	@Test
	void theCopiesGiveTheSameAnswers() throws IOException {
		List<List<String>> answers = new ArrayList<>();
		for (String copy : copies())
			answers.add(copy.replace("*", "")
				.lines()
				.filter(line -> !line.startsWith("I'm stuck.") && !line.startsWith("Bugs and ideas:"))
				.toList());
		assertEquals(answers.get(0), answers.get(1));
	}
}
