package com.createengines.smoke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The page behind a compatibility badge says what failed. */
class CompatPageTest {

	private static final String AT = "[28Nov2026 23:01:59.257] [Server thread/";

	@TempDir
	Path temp;

	/** A run's game folder with a log that loaded the mod, then {@code extra}. */
	private Path folder(String name, List<String> extra) throws IOException {
		List<String> lines = new ArrayList<>(List.of("[28Nov2026 22:58:39.1] [main/INFO] [loading/]: ", "     Mod List:",
			"\t\tName Version (Mod Id)", "", "\t\tOther Mod 1.2.3 (other)",
			"[28Nov2026 22:58:39.6] [main/INFO] [mixin/]: ready"));
		lines.addAll(extra);
		Path dir = temp.resolve(name);
		Files.createDirectories(dir.resolve("logs"));
		Files.write(dir.resolve("logs/latest.log"), lines);
		return dir;
	}

	private static CompatScore.Row row(CompatScore.Run run) {
		CompatScore.Row row = new CompatScore.Row();
		row.label = "Other 1.2.3";
		row.runs.add(run);
		row.loads.put("other", "1.2.3");
		return row;
	}

	private static String page(CompatScore.Row row) throws IOException {
		CompatPage page = new CompatPage();
		CompatScore.Score score = CompatScore.score(row, page);
		return page.render(row.label, score, "https://example.invalid/run/1");
	}

	/** The lines a GameTest server ends with, {@code failed} of its four tests having failed. */
	private static List<String> complete(int failed) {
		return List.of(AT + "INFO] [x.GameTestServer/]: ========= 4 GAME TESTS COMPLETE IN 1 min ====",
			AT + "INFO] [x.GameTestServer/]: " + (failed == 0 ? "All 4 required tests passed :)" : failed + " required tests failed :("));
	}

	@Test
	void aCleanRunSaysEverythingPassed() throws IOException {
		String page = page(row(new CompatScore.Run(folder("clean", complete(0)), false)));
		assertTrue(page.startsWith("# Other 1.2.3: 100% (2/2)\n"), page);
		assertTrue(page.contains(CompatPage.NOTE));
		assertTrue(page.contains("](https://example.invalid/run/1)"));
		assertTrue(page.contains("Every check passed."), page);
		assertFalse(page.contains("## "), page);
	}

	@Test
	void failedTestsAndLogErrorsAreListedApart() throws IOException {
		List<String> lines = new ArrayList<>();
		lines.add(AT + "ERROR] [net.minecraft.gametest.framework.LogTestReporter/]: enginestarts failed! it did not");
		lines.add(AT + "ERROR] [x.RecipeManager/]: Parsing error loading recipe other:thing");
		lines.addAll(complete(1));
		String page = page(row(new CompatScore.Run(folder("failed", lines), false)));
		String tests = page.substring(page.indexOf("## Failed GameTests"), page.indexOf("## Errors in the log"));
		assertTrue(tests.contains("enginestarts failed! it did not"), page);
		assertFalse(tests.contains("other:thing"), page);
		String log = page.substring(page.indexOf("## Errors in the log"));
		assertTrue(log.contains("other:thing"), page);
		assertFalse(log.contains("enginestarts"), page);
	}

	@Test
	void anAuditsFailuresAreListedEvenWhenItGaveNoNumber() throws IOException {
		Path dir = folder("audit", List.of());
		SmokeReport report = new SmokeReport("client");
		report.fail("run", "the audit timed out", "still starting");
		report.warn("sound", "a warning", "not listed");
		report.write(dir.resolve("smoke/client"));
		String page = page(row(new CompatScore.Run(dir, true)));
		assertTrue(page.contains("**No score:** did not finish."), page);
		assertTrue(page.contains("[run] the audit timed out - still starting"), page);
		assertFalse(page.contains("a warning"), page);
		assertFalse(page.contains("Every check passed."), page);
	}

	@Test
	void aListedCheckThatCountedAgainstTheScoreIsNamedWithWhy() throws IOException {
		Path dir = folder("listed", complete(0));
		Files.createDirectories(dir.resolve("smoke"));
		Files.write(dir.resolve(CompatScore.RESULTS), List.of("other.passes\tPASS\t", "other.broke\tFAIL\t"));
		CompatScore.Row row = row(new CompatScore.Run(dir, false));
		row.catalog = CompatCatalog.parse(List.of("[other] Other", "other.passes | it passes", "other.broke | it broke",
			"other.silent | it is silent", "other.gap | it cannot | gap: no such thing",
			"other.untried | it was never tried | untested: no way"));
		row.checks.add("other");
		String page = page(row);
		assertTrue(page.contains("it broke: failed"), page);
		assertTrue(page.contains("it is silent: did not report"), page);
		assertTrue(page.contains("it cannot: no such thing"), page);
		assertFalse(page.contains("it passes"), page);
		assertFalse(page.contains("never tried"), page);
	}

	@Test
	void aLongListAndALongLineAreCutOff() {
		CompatPage page = new CompatPage();
		for (int i = 0; i < CompatPage.LINES + 5; i++)
			page.log.add("line " + i + " " + "x".repeat(CompatPage.WIDTH));
		String text = page.render("Other", new CompatScore.Score(1, 2), null);
		assertTrue(text.contains("And 5 more."), text);
		assertFalse(text.contains("line " + CompatPage.LINES + " "));
		assertTrue(text.lines()
			.allMatch(line -> line.length() <= CompatPage.WIDTH + 4));
	}

	@Test
	void theCommandWritesThePageBesideTheBadge() throws IOException {
		Path dir = folder("command", complete(0));
		Path out = temp.resolve("badges/other-1.2.3.json");
		CompatScore.main(new String[] {"--label", "Other 1.2.3", "--out", out.toString(), "--gametest", dir.toString(),
			"--run", "https://example.invalid/run/2"});
		assertEquals(temp.resolve("badges/other-1.2.3.md"), CompatScore.pageFile(out));
		String page = Files.readString(CompatScore.pageFile(out));
		assertTrue(page.contains("https://example.invalid/run/2"), page);
	}
}
