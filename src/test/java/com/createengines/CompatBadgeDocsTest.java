package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.createengines.smoke.CompatCatalog;
import com.createengines.smoke.CompatPage;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The compatibility scores (docs/COMPAT.md): src/smoke/compat-rows.json says what CI runs, build.gradle has those runs,
 * and the README and the mod page show one badge for each row and no other.
 */
class CompatBadgeDocsTest {

	private static final String BADGE = "https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com"
		+ "%2FR-unic%2Fcreate-engines%2Fbadges%2Fcompat%2F";

	/** The fewest checks a row without a client audit may count. */
	private static final int FEWEST_CHECKS = 8;

	private static String read(String file) throws IOException {
		return Files.readString(Path.of(file), StandardCharsets.UTF_8)
			.replace("\r\n", "\n");
	}

	private static List<JsonObject> rows() throws IOException {
		List<JsonObject> rows = new ArrayList<>();
		for (JsonElement row : JsonParser.parseString(read("src/smoke/compat-rows.json"))
			.getAsJsonObject()
			.getAsJsonArray("rows"))
			rows.add(row.getAsJsonObject());
		return rows;
	}

	/** Gradle run task to its game folder, for every run configuration that judges the game. */
	private static Map<String, String> buildRuns() throws IOException {
		Map<String, String> runs = new LinkedHashMap<>();
		Matcher config = Pattern.compile("(?m)^ {8}((smokeAudit|gameTestServer)\\w*) \\{\\n((?: {12}.*\\n)+)")
			.matcher(read("build.gradle"));
		while (config.find()) {
			Matcher folder = Pattern.compile("gameDirectory = file\\('([^']+)'\\)")
				.matcher(config.group(3));
			assertTrue(folder.find(), config.group(1) + " has no game folder");
			String name = config.group(1);
			runs.put("run" + Character.toUpperCase(name.charAt(0)) + name.substring(1), folder.group(1));
		}
		assertTrue(runs.size() > 10, "build.gradle's run configurations were not found: " + runs);
		// The rows gradle/compat-rows.gradle makes in a loop: [name: 'X', folder: 'run/gametest-x', ...]
		Matcher made = Pattern.compile("\\[name: '(\\w+)', folder: '([^']+)'")
			.matcher(read("gradle/compat-rows.gradle"));
		while (made.find())
			runs.put("runGameTestServer" + made.group(1), made.group(2));
		assertTrue(read("build.gradle").contains("apply from: 'gradle/compat-rows.gradle'"));
		return runs;
	}

	@Test
	void everyRowRunsSomethingBuildGradleHasInItsOwnFolder() throws IOException {
		Map<String, String> runs = buildRuns();
		Set<String> ids = new LinkedHashSet<>();
		for (JsonObject row : rows()) {
			String id = row.get("id")
				.getAsString();
			assertTrue(id.matches("[a-z0-9.-]+"), id + " is not safe as a file name");
			assertTrue(ids.add(id), id + " is listed twice");
			assertFalse(row.getAsJsonObject("loads")
				.isEmpty(), id + " names no mod the log must show");
			assertFalse(row.getAsJsonArray("runs")
				.isEmpty(), id);
			for (JsonElement element : row.getAsJsonArray("runs")) {
				JsonObject run = element.getAsJsonObject();
				String task = run.get("task")
					.getAsString();
				assertEquals(runs.get(task), run.get("dir")
					.getAsString(), id + ": " + task + " and its game folder, as build.gradle has them");
			}
			if (row.has("allow"))
				for (JsonElement allow : row.getAsJsonArray("allow"))
					assertTrue(Files.exists(Path.of(allow.getAsString())), id + ": " + allow);
		}
	}

	@Test
	void everyCompatibilityRunHasARowAndSoABadge() throws IOException {
		Set<String> covered = new LinkedHashSet<>();
		for (JsonObject row : rows())
			for (JsonElement run : row.getAsJsonArray("runs"))
				covered.add(run.getAsJsonObject()
					.get("task")
					.getAsString());
		List<String> missing = buildRuns().keySet()
			.stream()
			.filter(task -> !covered.contains(task))
			.toList();
		assertEquals(List.of(), missing,
			"add a row to src/smoke/compat-rows.json, and its badge to README.md and docs/LISTING.md (docs/COMPAT.md)");
	}

	@Test
	void everyListedCheckIsSomeRowsAndEveryRowsModIsListed() throws IOException {
		CompatCatalog catalog = CompatCatalog.read(Path.of("src/smoke/compat-checks.txt"));
		Set<String> counted = new LinkedHashSet<>();
		for (JsonObject row : rows())
			if (row.has("checks"))
				for (JsonElement mod : row.getAsJsonArray("checks")) {
					assertFalse(catalog.of(mod.getAsString())
						.isEmpty(), row.get("id") + " counts " + mod + ", which lists no check");
					counted.add(mod.getAsString());
				}
		List<String> unused = catalog.all()
			.stream()
			.map(CompatCatalog.Check::mod)
			.distinct()
			.filter(mod -> !counted.contains(mod))
			.toList();
		assertEquals(List.of(), unused, "listed checks that count in no row's score");
	}

	/**
	 * A score over a handful of checks swings wildly: one failure in two reads as half broken. A client audit brings a check
	 * for every area it reports, so only a row without one needs its checks counted here.
	 */
	@Test
	void everyRowCountsEnoughChecksForAFairScore() throws IOException {
		CompatCatalog catalog = CompatCatalog.read(Path.of("src/smoke/compat-checks.txt"));
		List<String> thin = new ArrayList<>();
		for (JsonObject row : rows()) {
			long checks = 0;
			boolean audit = false;
			for (JsonElement run : row.getAsJsonArray("runs")) {
				boolean client = run.getAsJsonObject()
					.get("task")
					.getAsString()
					.startsWith("runSmokeAudit");
				audit |= client;
				// A GameTest server counts its suite and its log
				checks += client ? 0 : 2;
			}
			if (row.has("checks"))
				for (JsonElement mod : row.getAsJsonArray("checks"))
					checks += catalog.of(mod.getAsString())
						.stream()
						.filter(check -> check.kind() != CompatCatalog.Kind.UNTESTED)
						.count();
			if (!audit && checks < FEWEST_CHECKS)
				thin.add(row.get("id")
					.getAsString() + " counts " + checks);
		}
		assertEquals(List.of(), thin, "rows with fewer than " + FEWEST_CHECKS + " checks");
	}

	private static void showsEveryBadgeOnce(String where, String text) throws IOException {
		Set<String> expected = new LinkedHashSet<>();
		for (JsonObject row : rows()) {
			String badge = "![" + row.get("label")
				.getAsString() + "](" + BADGE + row.get("id")
					.getAsString() + ".json)";
			expected.add(badge);
			assertEquals(1, Pattern.compile(Pattern.quote(badge))
				.matcher(text)
				.results()
				.count(), where + " should show once: " + badge);
		}
		Matcher shown = Pattern.compile("!\\[[^\\]]*\\]\\(" + Pattern.quote(BADGE) + "[^)]*\\)")
			.matcher(text);
		while (shown.find())
			assertTrue(expected.contains(shown.group()), where + " shows a badge no row makes: " + shown.group());
	}

	@Test
	void theReadmeShowsEveryRow() throws IOException {
		showsEveryBadgeOnce("README.md", read("README.md"));
	}

	@Test
	void theModPageShowsEveryRow() throws IOException {
		// Only the fenced description under "## Description" is sent to the site
		Matcher description = Pattern.compile("(?s)\\n## Description\\n\\n```markdown\\n(.*?)\\n```\\n")
			.matcher(read("docs/LISTING.md"));
		assertTrue(description.find(), "docs/LISTING.md has no description");
		showsEveryBadgeOnce("The description in docs/LISTING.md", description.group(1));
	}

	@Test
	void everyBadgeLinksToItsOwnPage() throws IOException {
		for (String file : List.of("README.md", "docs/LISTING.md")) {
			String text = read(file);
			for (JsonObject row : rows()) {
				String id = row.get("id")
					.getAsString();
				String link = "(" + BADGE + id + ".json)](https://github.com/R-unic/create-engines/blob/badges/compat/" + id
					+ ".md)";
				assertTrue(text.contains(link), file + " should link the badge of " + id + " to its page");
			}
		}
	}

	@Test
	void thePagesAreMadeKeptAndPublished() throws IOException {
		assertTrue(read(".github/workflows/compat.yml").contains("build/compat-badges/${{ matrix.id }}.md"));
		assertTrue(read("scripts/compat-row.sh").contains("page=\"${out%.json}.md\""));
		assertTrue(read("scripts/publish-compat-badges.sh").contains("cp \"$from/$id.md\" \"$tree/compat/$id.md\""));
	}

	@Test
	void everyPlaceThatShowsScoresSaysWhatTheyAreNot() throws IOException {
		String note = words(CompatPage.NOTE);
		for (String file : List.of("README.md", "docs/LISTING.md", "docs/COMPAT.md", "docs/COMPAT-CHECKS.md"))
			assertTrue(words(read(file)).contains(note), file + " should say: " + note);
	}

	private static String words(String text) {
		return text.replaceAll("\\s+", " ")
			.strip();
	}

	@Test
	void ciRunsTheRowsTheFileLists() throws IOException {
		String workflow = read(".github/workflows/compat.yml");
		assertTrue(workflow.contains("src/smoke/compat-rows.json"));
		assertTrue(workflow.contains("scripts/compat-row.sh"));
		assertTrue(workflow.contains("scripts/publish-compat-badges.sh"));
		String script = read("scripts/compat-row.sh");
		assertTrue(script.contains("com.createengines.smoke.CompatScore"));
		assertTrue(script.contains("--catalog src/smoke/compat-checks.txt") && script.contains("\"--checks\""));
	}

	/** 2026-12-03: a 404 from BlameJared for the JEI jars left seven rows "did not run"; downloads are retried first. */
	@Test
	void aFailedDownloadIsTriedAgainBeforeTheRuns() throws IOException {
		String script = read("scripts/compat-row.sh");
		int fetch = script.indexOf("./gradlew compileJava");
		assertTrue(fetch > 0 && fetch < script.indexOf("while read -r task"), "the row should compile, with retries, before its runs");
		assertTrue(script.contains("fetch_errors=") && script.contains("for wait in 30 90 0"));
		assertTrue(read("build.gradle").contains("url = 'https://modmaven.dev/'"), "JEI should have a mirror");
	}
}
