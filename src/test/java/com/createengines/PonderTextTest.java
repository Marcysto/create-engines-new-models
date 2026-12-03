package com.createengines;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Keeps the Ponder pages readable. A text box is read while the scene plays on, so a box that says too much, or is shown too
 * briefly for what it says, goes by unread: in 2.7 a 474-character box was up for under ten seconds. Each box here says at most
 * {@value #MAX_CHARS} characters and stays up at least one tick for every {@value #MAX_CHARS_PER_TICK} of them (about forty
 * characters a second, a fast skim). And a page that sends the reader to another page ("see Choosing a Fuel") names a page that
 * exists, so a renamed page cannot leave a pointer to nothing.
 */
class PonderTextTest {

	private static final Path SCENES = Path.of("src/main/java/com/createengines/ponder");
	private static final int MAX_CHARS = 250;
	private static final double MAX_CHARS_PER_TICK = 2.0;
	/** A box: its display time and its text, in one statement (no ';' between them). */
	private static final Pattern BOX = Pattern.compile("showText\\((\\d+)\\)[^;]*?\\.text\\(\"((?:[^\"\\\\]|\\\\.)*)\"\\)");
	private static final Pattern TITLE = Pattern.compile("scene\\.title\\(\"[^\"]+\", \"([^\"]+)\"\\)");
	/** A pointer to another page: "see Title", "is on Title", "own page: Title", "Title covers". */
	private static final Pattern POINTER = Pattern.compile(
		"(?:see|(?:is|are) on|own page:) ([A-Z][^.\"]*?)(?=[.\"]|$)|([A-Z][A-Za-z:, ]+?) covers");

	private static List<String> sources() throws IOException {
		List<String> out = new ArrayList<>();
		try (Stream<Path> files = Files.list(SCENES)) {
			for (Path file : files.filter(p -> p.getFileName()
				.toString()
				.endsWith("Scenes.java"))
				.sorted()
				.toList())
				out.add(file.getFileName() + "\n" + Files.readString(file, StandardCharsets.UTF_8));
		}
		assertTrue(out.size() > 10, "no Ponder scene sources found in " + SCENES);
		return out;
	}

	@Test
	void everyBoxIsShortEnoughAndShownLongEnoughToRead() throws IOException {
		List<String> bad = new ArrayList<>();
		int boxes = 0;
		for (String source : sources()) {
			String file = source.substring(0, source.indexOf('\n'));
			Matcher box = BOX.matcher(source);
			while (box.find()) {
				boxes++;
				int ticks = Integer.parseInt(box.group(1));
				// A doubled percent sign is one character on screen
				String text = box.group(2)
					.replace("%%", "%");
				if (text.length() > MAX_CHARS || text.length() > ticks * MAX_CHARS_PER_TICK)
					bad.add(file + ": " + text.length() + " characters for " + ticks + " ticks: " + text.substring(0, Math.min(60, text.length())));
			}
		}
		assertTrue(boxes > 300, "found only " + boxes + " Ponder text boxes: the pattern no longer reads the scenes");
		assertTrue(bad.isEmpty(), "Ponder boxes too long or too brief to read (split them, or show them longer and move the wait after "
			+ "them by the same amount):\n" + String.join("\n", bad));
	}

	@Test
	void everyPointerToAnotherPageNamesARealPage() throws IOException {
		List<String> sources = sources();
		Set<String> titles = new TreeSet<>();
		for (String source : sources) {
			Matcher title = TITLE.matcher(source);
			while (title.find())
				titles.add(title.group(1));
		}
		List<String> dangling = new ArrayList<>();
		int pointers = 0;
		for (String source : sources) {
			Matcher box = BOX.matcher(source);
			while (box.find()) {
				Matcher pointer = POINTER.matcher(box.group(2));
				while (pointer.find()) {
					String named = (pointer.group(1) != null ? pointer.group(1) : pointer.group(2)).strip();
					// Only a capitalised run that starts a real title counts as a pointer: "see Wear and Tear", not "is on fire"
					if (titles.stream()
						.anyMatch(t -> t.startsWith(named) || named.startsWith(t)))
						pointers++;
					else if (named.split(" ").length >= 2)
						dangling.add(named);
				}
			}
		}
		assertTrue(pointers >= 15, "found only " + pointers + " page pointers: the pattern no longer reads them");
		assertTrue(dangling.isEmpty(), "Ponder text points to pages that do not exist: " + dangling + "; pages are " + titles);
	}
}
