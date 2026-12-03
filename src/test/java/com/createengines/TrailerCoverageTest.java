package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * The trailer (the {@code trailer} set of client/ShowcaseRun, recorded and cut by tools/trailer) keeps up with the mod. Every
 * block and item has a line in src/smoke/trailer-parts.txt saying which shot shows it, or why it has none, so a part added
 * without a decision about the trailer fails here. A line may name only a shot that exists, a skip or a later needs its
 * reason, no line may name a part that is gone, and every shot has a caption in tools/trailer/captions.txt (and no caption
 * is for a shot that is gone). The file cannot say a part is really on screen; the shots' stills and the person watching the
 * cut do that.
 */
class TrailerCoverageTest {

	private static final Path ROOT = Path.of("").toAbsolutePath();
	private static final Path LANG = ROOT.resolve("src/generated/resources/assets/create_engines/lang/en_us.json");
	private static final Path PARTS = ROOT.resolve("src/smoke/trailer-parts.txt");
	private static final Path SHOWCASE = ROOT.resolve("src/main/java/com/createengines/client/ShowcaseRunShots.java");
	private static final Path CAPTIONS = ROOT.resolve("tools/trailer/captions.txt");
	private static final Path EDIT = ROOT.resolve("tools/trailer/edit.txt");
	private static final Path VERTICAL = ROOT.resolve("tools/trailer/vertical.txt");

	private static final Pattern PART_KEY = Pattern.compile("\"(?:block|item)\\.create_engines\\.([a-z0-9_]+)\"");
	private static final Pattern SHOT = Pattern.compile("new Shot\\(\"([a-z0-9_]+)\"");
	/** A thumbnail still: filmed after the last shot for a thumbnail only, never in a cut, so it needs no caption or edit line. */
	private static final Pattern STILL = Pattern.compile("still\\(\"([a-z0-9_]+)\"");
	/**
	 * A shot of the vertical cut's own, framed for its tall window: in vertical.txt and in no other edit, so it needs no
	 * caption or edit.txt line.
	 */
	private static final Pattern TALL = Pattern.compile("tall\\(shots, \"([a-z0-9_]+)\"");
	private static final Pattern STATUS = Pattern.compile("(skip|later) - \\S.*");

	private static Set<String> registeredParts() throws IOException {
		Set<String> out = new TreeSet<>();
		Matcher m = PART_KEY.matcher(Files.readString(LANG, StandardCharsets.UTF_8));
		while (m.find())
			if (!m.group(1).endsWith("_bucket"))
				out.add(m.group(1));
		return out;
	}

	private static Set<String> shots() throws IOException {
		Set<String> out = new TreeSet<>();
		Matcher m = SHOT.matcher(Files.readString(SHOWCASE, StandardCharsets.UTF_8));
		while (m.find())
			out.add(m.group(1));
		return out;
	}

	/** How long each shot is filmed for: the second to last value of its line in the shot list, before the time of day. */
	private static Map<String, Double> shotSeconds() throws IOException {
		Map<String, Double> out = new TreeMap<>();
		Matcher m = Pattern.compile("new Shot\\(\"([a-z0-9_]+)\"(.*?)\\)\\);", Pattern.DOTALL)
			.matcher(Files.readString(SHOWCASE, StandardCharsets.UTF_8));
		while (m.find()) {
			String[] values = m.group(2)
				.split(",");
			out.put(m.group(1), Double.parseDouble(values[values.length - 2].trim()));
		}
		return out;
	}

	/** No piece of either edit asks for more of a shot than is filmed, from where it starts: post.py would stop, or slide it. */
	@Test
	void everyPieceFitsInsideTheShotItIsCutFrom() throws IOException {
		Map<String, Double> seconds = shotSeconds();
		assertEquals(shots(), seconds.keySet(), "The length of every shot must be readable from the shot list");
		seconds.putAll(tallShots());
		List<String> over = new ArrayList<>();
		for (Path edit : Files.exists(VERTICAL) ? List.of(EDIT, VERTICAL) : List.of(EDIT))
			for (String line : Files.readAllLines(edit, StandardCharsets.UTF_8)) {
				String text = line.split("#", 2)[0].split("\\|", 2)[0].trim();
				if (text.isEmpty())
					continue;
				String[] fields = text.split("\\s+");
				double at = 0;
				double speed = 1;
				for (String option : fields) {
					if (option.startsWith("at="))
						at = Double.parseDouble(option.substring(3));
					else if (option.startsWith("speed="))
						speed = Double.parseDouble(option.substring(6));
				}
				if (at + Double.parseDouble(fields[1]) * speed > seconds.get(fields[0]) + 1e-5)
					over.add(edit.getFileName() + ": " + text + " (the shot is " + seconds.get(fields[0]) + " s)");
			}
		assertTrue(over.isEmpty(), "Pieces that run past the end of their shot: " + over);
	}

	/** The full cut has no separate tail: its last piece, and only that one, is the end piece the calls to action lie over. */
	@Test
	void theFullCutEndsOnItsEndPiece() throws IOException {
		List<Boolean> ends = new ArrayList<>();
		for (String line : Files.readAllLines(EDIT, StandardCharsets.UTF_8)) {
			String text = line.split("#", 2)[0].trim();
			if (!text.isEmpty())
				ends.add(List.of(text.split("\\s+"))
					.contains("end"));
		}
		assertTrue(!ends.isEmpty() && ends.get(ends.size() - 1), "The last piece of edit.txt must be the end piece");
		assertEquals(1, ends.stream()
			.filter(end -> end)
			.count(), "Only the last piece of edit.txt may be the end piece");
	}

	private static Map<String, String> classified() throws IOException {
		Map<String, String> out = new TreeMap<>();
		for (String line : Files.readAllLines(PARTS, StandardCharsets.UTF_8)) {
			if (line.isBlank() || line.startsWith("#"))
				continue;
			int colon = line.indexOf(':');
			assertTrue(colon > 0, "A line of trailer-parts.txt is not \"<part>: <status>\": " + line);
			assertTrue(out.put(line.substring(0, colon).trim(), line.substring(colon + 1).trim()) == null,
				"A part is listed twice in trailer-parts.txt: " + line);
		}
		return out;
	}

	@Test
	void everyPartHasADecisionAboutTheTrailer() throws IOException {
		Set<String> registered = registeredParts();
		Map<String, String> listed = classified();

		List<String> unlisted = new ArrayList<>(registered);
		unlisted.removeAll(listed.keySet());
		assertTrue(unlisted.isEmpty(), "Parts with no line in src/smoke/trailer-parts.txt: " + unlisted
			+ "\nShow a significant part in the trailer (a pad and a shot in ShowcaseRun, a caption in tools/trailer/captions.txt)"
			+ " and name the shot, or give a skip with its reason.");

		List<String> gone = new ArrayList<>(listed.keySet());
		gone.removeAll(registered);
		assertTrue(gone.isEmpty(), "Lines in trailer-parts.txt for parts that are not registered: " + gone);
	}

	@Test
	void everyStatusNamesARealShotOrGivesItsReason() throws IOException {
		Set<String> shots = shots();
		List<String> bad = new ArrayList<>();
		int later = 0;
		for (Map.Entry<String, String> part : classified().entrySet()) {
			String status = part.getValue();
			if (status.startsWith("later"))
				later++;
			if (!shots.contains(status) && !STATUS.matcher(status).matches())
				bad.add(part.getKey() + ": " + status);
		}
		assertTrue(bad.isEmpty(), "Statuses that are neither a shot of ShowcaseRun nor a skip or later with a reason: " + bad
			+ "\nShots are " + shots);
		System.out.println("trailer: " + later + " significant parts are not in the trailer yet (the later lines)");
	}

	@Test
	void everyShotHasACaptionAndNoCaptionIsLeftOver() throws IOException {
		Set<String> captions = new TreeSet<>();
		boolean title = false;
		for (String line : Files.readAllLines(CAPTIONS, StandardCharsets.UTF_8)) {
			if (line.startsWith("caption ")) {
				int colon = line.indexOf(':');
				assertTrue(colon > 0 && !line.substring(colon + 1).isBlank(), "A caption has no text: " + line);
				captions.add(line.substring("caption ".length(), colon).trim());
			} else if (line.startsWith("title:")) {
				title = true;
			}
		}
		assertTrue(title, "tools/trailer/captions.txt has no title: line");
		assertEquals(shots(), captions, "The shots of ShowcaseRun and the captions of tools/trailer/captions.txt must match");
	}

	/**
	 * The full cut takes its order and lengths from tools/trailer/edit.txt: a shot missing there would silently fall out of the
	 * trailer, and a line for a shot that is gone would cut nothing. Every piece is a whole number of half bars of the music, so
	 * the cuts stay on the beat.
	 */
	@Test
	void theEditUsesEveryShotOnceAndKeepsTheBeat() throws IOException {
		List<String> edited = new ArrayList<>();
		List<String> offBeat = new ArrayList<>();
		for (String line : Files.readAllLines(EDIT, StandardCharsets.UTF_8)) {
			String text = line.split("#", 2)[0].trim();
			if (text.isEmpty())
				continue;
			String[] fields = text.split("\\s+");
			assertTrue(fields.length >= 2, "A line of edit.txt is not \"<shot> <seconds> [options]\": " + line);
			edited.add(fields[0]);
			double halfBars = Double.parseDouble(fields[1]) / 1.5;
			if (halfBars <= 0 || Math.abs(halfBars - Math.rint(halfBars)) > 1e-9)
				offBeat.add(fields[0] + " " + fields[1]);
		}
		Set<String> once = new TreeSet<>(edited);
		assertEquals(once.size(), edited.size(), "A shot is in tools/trailer/edit.txt twice: " + edited);
		assertEquals(shots(), once, "The shots of ShowcaseRun and the lines of tools/trailer/edit.txt must match");
		assertTrue(offBeat.isEmpty(), "Pieces of edit.txt that are not a whole number of half bars (1.5 s): " + offBeat);
	}

	/**
	 * The longest the full cut may run, title shot and end piece included (docs/SMOKE.md, "Length budget"): viewers of every
	 * earlier long trailer left at about a minute, whatever its length.
	 */
	static final double FULL_CUT_LIMIT = 90;

	/** The full cut keeps to its length budget: new shots are made room for by trimming, not by letting it grow. */
	@Test
	void theFullCutKeepsToItsLengthBudget() throws IOException {
		double total = 0;
		for (String line : Files.readAllLines(EDIT, StandardCharsets.UTF_8)) {
			String text = line.split("#", 2)[0].trim();
			if (!text.isEmpty())
				total += Double.parseDouble(text.split("\\s+")[1]);
		}
		assertTrue(total > 0 && total <= FULL_CUT_LIMIT, "The full cut runs " + total + " s, past the " + FULL_CUT_LIMIT
			+ " s it must stay within");
	}

	/** The captions.txt lines that are one `key: value` each. */
	private static Map<String, String> words() throws IOException {
		Map<String, String> out = new TreeMap<>();
		for (String line : Files.readAllLines(CAPTIONS, StandardCharsets.UTF_8)) {
			int colon = line.indexOf(':');
			if (!line.startsWith("#") && colon > 0)
				out.put(line.substring(0, colon).trim(), line.substring(colon + 1).trim());
		}
		return out;
	}

	/** Every trailer says it was made with AI, and where to read how: the notice, and the address of docs/AI.md, which exists. */
	@Test
	void theTrailerCarriesTheAiNotice() throws IOException {
		Map<String, String> words = words();
		for (String key : List.of("outro_notice", "ai_docs", "ai_docs_url"))
			assertTrue(!words.getOrDefault(key, "").isEmpty(), "tools/trailer/captions.txt has no " + key + ": line");
		assertTrue(words.get("outro_notice").contains("AI") && words.get("ai_docs").contains("docs/AI.md"),
			"The end piece's notice must say AI, and its docs line must point to docs/AI.md");
		assertTrue(words.get("ai_docs_url").endsWith("/docs/AI.md"), "ai_docs_url must be the address of docs/AI.md");
		assertTrue(Files.isRegularFile(ROOT.resolve("docs/AI.md")), "docs/AI.md, which the trailer points to, is gone");
	}

	/**
	 * A version may have a vertical cut (Shorts), with its own edit, tools/trailer/vertical.txt; 2.5 has none (author,
	 * 2026-11-29). When there is one, every piece names a real shot and is a whole number of half bars, at least 3 s long,
	 * and together they run at most 90 s; every piece but the last has its few big words, as many viewers watch a feed
	 * without sound; the last, and only the last, is the end piece, the one place of the AI notice (author, 2026-11-27: no
	 * tag in the corner).
	 */
	@Test
	void theVerticalCutNamesRealShotsAndKeepsTheBeat() throws IOException {
		assumeTrue(Files.exists(VERTICAL), "this version has no vertical cut");
		Set<String> shots = shots();
		shots.addAll(tallShots().keySet());
		List<String> pieces = new ArrayList<>();
		for (String line : Files.readAllLines(VERTICAL, StandardCharsets.UTF_8)) {
			String text = line.split("#", 2)[0].trim();
			if (!text.isEmpty())
				pieces.add(text);
		}
		assertTrue(pieces.size() >= 2, "tools/trailer/vertical.txt has no pieces");
		double total = 0;
		for (int i = 0; i < pieces.size(); i++) {
			String piece = pieces.get(i);
			String[] halves = piece.split("\\|", 2);
			String[] fields = halves[0].trim().split("\\s+");
			assertTrue(fields.length >= 2, "A line of vertical.txt is not \"<shot> <seconds> [options] | <words>\": " + piece);
			assertTrue(shots.contains(fields[0]), "vertical.txt names a shot that does not exist: " + piece);
			double halfBars = Double.parseDouble(fields[1]) / 1.5;
			assertTrue(halfBars > 0 && Math.abs(halfBars - Math.rint(halfBars)) < 1e-9,
					"A piece of vertical.txt that is not a whole number of half bars (1.5 s): " + piece);
			double seconds = Double.parseDouble(fields[1]);
			assertTrue(seconds >= 3, "A piece of vertical.txt is too short to read and see (under 3 s): " + piece);
			total += seconds;
			boolean end = List.of(fields).contains("end");
			boolean last = i == pieces.size() - 1;
			assertEquals(last, end, "The end piece of vertical.txt must be the last, and only the last: " + piece);
			boolean words = halves.length == 2 && !halves[1].isBlank();
			assertTrue(end || words, "A piece of vertical.txt has no words: " + piece);
		}
		assertTrue(total <= 90, "The vertical cut runs " + total + " s, past the 90 s it must stay within");
	}

	/** The vertical cut's own shots (see {@link #TALL}), with how long each is filmed for. */
	private static Map<String, Double> tallShots() throws IOException {
		Map<String, Double> out = new TreeMap<>();
		Matcher m = Pattern.compile("tall\\(shots, \"([a-z0-9_]+)\"(.*?)\\);", Pattern.DOTALL)
			.matcher(Files.readString(SHOWCASE, StandardCharsets.UTF_8));
		while (m.find()) {
			String[] values = m.group(2)
				.split(",");
			out.put(m.group(1), Double.parseDouble(values[values.length - 2].trim()));
		}
		Matcher names = TALL.matcher(Files.readString(SHOWCASE, StandardCharsets.UTF_8));
		while (names.find())
			assertTrue(out.containsKey(names.group(1)), "The length of the vertical cut's shot " + names.group(1) + " is not readable");
		return out;
	}

	/** Every shot filmed for the vertical cut alone is in it, and in no other edit; none has the name of a shot of the full cut. */
	@Test
	void theVerticalCutUsesEveryShotFilmedForItAndNoOtherEditDoes() throws IOException {
		Set<String> tall = tallShots().keySet();
		if (tall.isEmpty())
			return;
		assertTrue(Files.exists(VERTICAL), "Shots are filmed for a vertical cut, but there is no tools/trailer/vertical.txt: " + tall);
		Set<String> inVertical = new TreeSet<>();
		for (String line : Files.readAllLines(VERTICAL, StandardCharsets.UTF_8)) {
			String text = line.split("#", 2)[0].split("\\|", 2)[0].trim();
			if (!text.isEmpty())
				inVertical.add(text.split("\\s+")[0]);
		}
		Set<String> unused = new TreeSet<>(tall);
		unused.removeAll(inVertical);
		assertTrue(unused.isEmpty(), "Shots filmed for the vertical cut that it never uses: " + unused);
		Set<String> inEdit = new TreeSet<>();
		for (String line : Files.readAllLines(EDIT, StandardCharsets.UTF_8)) {
			String text = line.split("#", 2)[0].trim();
			if (!text.isEmpty())
				inEdit.add(text.split("\\s+")[0]);
		}
		inEdit.retainAll(tall);
		assertTrue(inEdit.isEmpty(), "edit.txt uses shots framed for the vertical cut's tall window: " + inEdit);
		Set<String> both = new TreeSet<>(tall);
		both.retainAll(shots());
		assertTrue(both.isEmpty(), "A vertical cut's shot has the name of a shot of the full cut: " + both);
	}

	/** The thumbnail stills of the shot list (see {@link #STILL}). */
	private static Set<String> stills() throws IOException {
		Set<String> out = new TreeSet<>();
		Matcher m = STILL.matcher(Files.readString(SHOWCASE, StandardCharsets.UTF_8));
		while (m.find())
			out.add(m.group(1));
		return out;
	}

	@Test
	void theTeaserAndTheThumbnailNameRealShotsAndTheTeaserHasItsWords() throws IOException {
		Set<String> shots = shots();
		Set<String> framable = new TreeSet<>(shots);
		framable.addAll(stills());
		Set<String> teaser = new TreeSet<>();
		Set<String> teaserWords = new TreeSet<>();
		String thumbnail = null;
		String verticalThumbnail = null;
		for (String line : Files.readAllLines(CAPTIONS, StandardCharsets.UTF_8)) {
			int colon = line.indexOf(':');
			if (colon < 0)
				continue;
			String key = line.substring(0, colon).trim();
			String value = line.substring(colon + 1).trim();
			if (key.equals("short_shots"))
				teaser.addAll(List.of(value.split("\\s+")));
			else if (key.startsWith("short_caption "))
				teaserWords.add(key.substring("short_caption ".length()));
			else if (key.equals("thumbnail"))
				thumbnail = value;
			else if (key.equals("vertical_thumbnail"))
				verticalThumbnail = value;
		}
		assertTrue(!teaser.isEmpty(), "tools/trailer/captions.txt has no short_shots: line");
		assertTrue(shots.containsAll(teaser), "short_shots names a shot that does not exist: " + teaser + " of " + shots);
		assertEquals(teaser, teaserWords, "Every short shot needs a short_caption, and no short_caption may be left over");
		assertTrue(thumbnail != null && framable.contains(thumbnail), "thumbnail: must name a shot or a still: " + thumbnail);
		if (Files.exists(VERTICAL))
			assertTrue(verticalThumbnail != null && framable.contains(verticalThumbnail),
				"vertical_thumbnail: must name a shot or a still: " + verticalThumbnail);
	}
}
