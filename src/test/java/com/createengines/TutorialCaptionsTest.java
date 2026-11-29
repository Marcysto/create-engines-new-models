package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * The tutorial video's words (tools/tutorial/captions.txt) keep step with its steps (gametest/TutorialSteps): every step has
 * its line, in the order of the video, and every line and chapter names a step. A step with no words would stop the cut.
 */
class TutorialCaptionsTest {

	private static final Path STEPS = Path.of("src/main/java/com/createengines/gametest/TutorialSteps.java");
	private static final Path CAPTIONS = Path.of("tools/tutorial/captions.txt");
	/** A step in the source: one of the makers, with the step's name as its first argument. */
	private static final Pattern STEP = Pattern.compile("steps\\.add\\((?:place|sneakPlace|use|remove|crank|crankBack|look)\\(\"([a-z0-9_]+)\"");

	private static List<String> steps() throws IOException {
		List<String> names = new ArrayList<>();
		Matcher found = STEP.matcher(Files.readString(STEPS, StandardCharsets.UTF_8));
		while (found.find())
			names.add(found.group(1));
		return names;
	}

	/** The names (or the texts) of the lines starting with {@code kind}, in the file's order. */
	private static List<String[]> lines(String kind) throws IOException {
		List<String[]> found = new ArrayList<>();
		for (String line : Files.readAllLines(CAPTIONS, StandardCharsets.UTF_8)) {
			if (!line.startsWith(kind + " "))
				continue;
			int colon = line.indexOf(':');
			assertTrue(colon > 0, "A line of the tutorial's captions has no colon: " + line);
			found.add(new String[] { line.substring(kind.length() + 1, colon)
				.trim(), line.substring(colon + 1)
					.trim() });
		}
		return found;
	}

	@Test
	void everyStepHasItsWordsInOrder() throws IOException {
		List<String> steps = steps();
		assertTrue(steps.size() > 20, "The steps were not read from " + STEPS + ": " + steps);
		assertEquals(steps.size(), steps.stream()
			.distinct()
			.count(), "Two steps share a name: " + steps);
		List<String[]> words = lines("step");
		assertEquals(steps, words.stream()
			.map(line -> line[0])
			.toList(), "The steps of TutorialSteps and the step lines of " + CAPTIONS + " must match, in order");
		for (String[] line : words)
			assertTrue(!line[1].isEmpty(), "Step " + line[0] + " has no words (`-` keeps the words before it)");
		assertTrue(!words.get(0)[1].equals("-"), "The first step has no words before it to keep");
	}

	@Test
	void everyChapterStartsAtAStep() throws IOException {
		List<String> steps = steps();
		List<String[]> chapters = lines("chapter");
		assertTrue(!chapters.isEmpty() && chapters.get(0)[0].equals(steps.get(0)),
			"The first chapter starts at the first step");
		for (String[] chapter : chapters)
			assertTrue(steps.contains(chapter[0]), "A chapter starts at a step that is not there: " + chapter[0]);
	}
}
