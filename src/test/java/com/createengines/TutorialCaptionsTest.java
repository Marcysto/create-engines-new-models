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
	/** A reading pace for words over moving pictures, and the time to find them and look back at the engine. */
	private static final double CHARACTERS_A_SECOND = 15;
	private static final double SETTLE_SECONDS = 1.5;
	private static final double TITLE_SECONDS = 3;
	/** TutorialSteps' QUICK: how long a step with no time of its own is held. */
	private static final double QUICK_SECONDS = 1.5;
	/** The shortest chapter a video site accepts: one shorter and it drops the whole list in the description. */
	private static final double CHAPTER_SECONDS = 10;
	/** A step in the source: one of the makers, with the step's name as its first argument. */
	private static final Pattern STEP = Pattern
		.compile("steps\\.add\\((?:place|sneakPlace|use|pour|remove|crank|crankBack|look)\\(\"([a-z0-9_]+)\"");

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

	/** How long each step is held, from its statement in the source: its own `lasting`, else its maker's time. */
	private static List<Double> seconds() throws IOException {
		List<Double> held = new ArrayList<>();
		String source = Files.readString(STEPS, StandardCharsets.UTF_8);
		Matcher found = STEP.matcher(source);
		List<Integer> starts = new ArrayList<>();
		while (found.find())
			starts.add(found.start());
		for (int i = 0; i < starts.size(); i++) {
			String statement = source.substring(starts.get(i), i + 1 < starts.size() ? starts.get(i + 1) : source.length());
			Matcher longer = Pattern.compile("\\.lasting\\(([0-9.]+)\\)")
				.matcher(statement);
			Matcher own = Pattern.compile("^steps\\.add\\((?:look|crank|crankBack)\\(\"[a-z0-9_]+\", ([0-9.]+)")
				.matcher(statement);
			if (longer.find())
				held.add(Double.parseDouble(longer.group(1)));
			else if (own.find())
				held.add(Double.parseDouble(own.group(1)));
			else
				held.add(QUICK_SECONDS);
		}
		return held;
	}

	@Test
	void everyCaptionStaysLongEnoughToRead() throws IOException {
		List<String[]> words = lines("step");
		List<Double> held = seconds();
		assertEquals(words.size(), held.size());
		List<String> hurried = new ArrayList<>();
		for (int i = 0; i < words.size(); i++) {
			if (words.get(i)[1].equals("-") || words.get(i)[1].equals("(none)"))
				continue;
			double shown = held.get(i);
			for (int next = i + 1; next < words.size() && words.get(next)[1].equals("-"); next++)
				shown += held.get(next);
			// The cut drops the first step's opening seconds (TITLE_SECONDS in tools/tutorial/post.py)
			if (i == 0)
				shown -= TITLE_SECONDS;
			double needed = SETTLE_SECONDS + words.get(i)[1].length() / CHARACTERS_A_SECOND;
			if (shown < needed)
				hurried.add(String.format("%s is shown for %.1f s and needs %.1f", words.get(i)[0], shown, needed));
		}
		assertTrue(hurried.isEmpty(), "Captions too quick to read: " + hurried);
	}

	/** The last caption is read, then nothing stands over the engine for a moment, then the outro's words stay a while. */
	@Test
	void theOutroWaitsForTheLastCaption() throws IOException {
		String cut = Files.readString(Path.of("tools/tutorial/post.py"), StandardCharsets.UTF_8);
		double captionEnds = constant(cut, "LAST_WORDS");
		double outro = constant(cut, "OUTRO_AFTER");
		List<String[]> words = lines("step");
		String last = words.get(words.size() - 1)[1];
		List<Double> held = seconds();
		assertTrue(captionEnds >= SETTLE_SECONDS + last.length() / CHARACTERS_A_SECOND, "The last caption goes too soon");
		assertTrue(outro - captionEnds >= 1.5, "The outro's words come straight after the last caption");
		assertTrue(held.get(held.size() - 1) - outro >= 5, "The outro's words are up too briefly");
	}

	private static double constant(String source, String name) {
		Matcher found = Pattern.compile("(?m)^" + name + " = ([0-9.]+)")
			.matcher(source);
		assertTrue(found.find(), "No " + name + " in tools/tutorial/post.py");
		return Double.parseDouble(found.group(1));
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

	@Test
	void everyChapterIsLongEnoughToBeListed() throws IOException {
		List<String> steps = steps();
		List<Double> held = seconds();
		List<String[]> chapters = lines("chapter");
		List<String> brief = new ArrayList<>();
		for (int i = 0; i < chapters.size(); i++) {
			int from = steps.indexOf(chapters.get(i)[0]);
			int to = i + 1 < chapters.size() ? steps.indexOf(chapters.get(i + 1)[0]) : steps.size();
			double lasts = held.subList(from, to)
				.stream()
				.mapToDouble(Double::doubleValue)
				.sum();
			if (lasts < CHAPTER_SECONDS)
				brief.add(String.format("%s lasts %.1f s", chapters.get(i)[1], lasts));
		}
		assertTrue(brief.isEmpty(), "Chapters under " + CHAPTER_SECONDS + " s: " + brief);
	}
}
