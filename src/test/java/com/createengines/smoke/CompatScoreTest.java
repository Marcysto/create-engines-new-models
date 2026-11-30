package com.createengines.smoke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The compatibility badge: the share of a row's checks that passed, and never a number a run does not prove. */
class CompatScoreTest {

	private static final String AT = "[28Nov2026 23:01:59.257] [Server thread/";

	@TempDir
	Path temp;

	private static List<String> start(String... mods) {
		List<String> lines = new ArrayList<>();
		lines.add("[28Nov2026 22:58:39.1] [main/INFO] [loading/]: ");
		lines.add("     Mod List:");
		lines.add("\t\tName Version (Mod Id)");
		lines.add("");
		for (String mod : mods)
			lines.add("\t\t" + mod);
		lines.add("[28Nov2026 22:58:39.6] [main/INFO] [mixin/]: Compatibility level set to JAVA_21");
		return lines;
	}

	private static String info(String text) {
		return AT + "INFO] [net.minecraft.gametest.framework.GameTestServer/]: " + text;
	}

	private static String testFailure(String name) {
		return AT + "ERROR] [net.minecraft.gametest.framework.LogTestReporter/]: " + name + " failed! it did not";
	}

	private static String modError() {
		return AT + "ERROR] [net.minecraft.world.item.crafting.RecipeManager/]: Parsing error loading recipe other:thing";
	}

	private Path gameTests(String folder, int tests, int failed, String... extra) throws IOException {
		List<String> lines = start("Other Mod 1.2.3+mc1.21.1 (other)");
		lines.addAll(List.of(extra));
		lines.add(info("========= " + tests + " GAME TESTS COMPLETE IN 3.0 min ======================"));
		if (failed == 0)
			lines.add(info("All " + tests + " required tests passed :)"));
		else
			lines.add(info(failed + " required tests failed :("));
		return write(folder, lines);
	}

	private Path write(String folder, List<String> log) throws IOException {
		Path dir = temp.resolve(folder);
		Files.createDirectories(dir.resolve("logs"));
		Files.write(dir.resolve("logs/latest.log"), log, StandardCharsets.UTF_8);
		return dir;
	}

	/** An audit that wrote its report as the game does: {@code passes} and {@code failures} spread over {@code areas}. */
	private Path audit(String folder, int areas, int failures, boolean completed, String... extra) throws IOException {
		SmokeReport report = new SmokeReport("client");
		for (int i = 0; i < areas; i++)
			for (int check = 0; check < 20; check++)
				report.pass("area" + i, "check " + check);
		for (int i = 0; i < failures; i++)
			report.fail("area0", "thing " + i, "broken");
		if (completed)
			report.markCompleted();
		return write(folder, report, extra);
	}

	private Path write(String folder, SmokeReport report, String... extra) throws IOException {
		List<String> lines = start("Other Mod 1.2.3 (other)");
		lines.addAll(List.of(extra));
		Path dir = write(folder, lines);
		report.write(dir.resolve("smoke/client"));
		return dir;
	}

	private static CompatScore.Row row(CompatScore.Run... runs) {
		CompatScore.Row row = new CompatScore.Row();
		row.label = "Other 1.2.3";
		row.runs.addAll(List.of(runs));
		row.loads.put("other", "1.2.3");
		return row;
	}

	private static CompatScore.Run server(Path dir) {
		return new CompatScore.Run(dir, false);
	}

	private static CompatScore.Run client(Path dir) {
		return new CompatScore.Run(dir, true);
	}

	@Test
	void aCleanRunCountsTwoChecksHoweverManyTestsItHas() throws IOException {
		var score = CompatScore.score(row(server(gameTests("clean", 757, 0))));
		assertEquals("100% (2/2)", score.message());
		assertEquals("brightgreen", score.color());
	}

	@Test
	void aFailedTestFailsTheSuiteCheckAndNotTheLogCheckAsWell() throws IOException {
		var score = CompatScore.score(row(server(gameTests("one", 757, 1, testFailure("aThing")))));
		assertEquals("50.0% (1/2)", score.message());
		assertEquals("orange", score.color());
	}

	@Test
	void anErrorInTheLogFailsTheLogCheckEvenWhenEveryTestPassed() throws IOException {
		var score = CompatScore.score(row(server(gameTests("dirty", 757, 0, modError()))));
		assertEquals("50.0% (1/2)", score.message());
	}

	@Test
	void anAllowedErrorDoesNotFailTheLogCheck() throws IOException {
		var row = row(server(gameTests("allowed", 10, 0, modError())));
		Path allow = temp.resolve("allow.txt");
		Files.writeString(allow, "# its own broken recipe\nrecipe other:thing\n");
		row.allow.add(allow);
		assertEquals("100% (2/2)", CompatScore.score(row)
			.message());
	}

	@Test
	void optionalTestFailuresFailTheSuiteCheckToo() throws IOException {
		Path dir = gameTests("optional", 10, 0, info("2 optional tests failed"));
		assertEquals("50.0% (1/2)", CompatScore.score(row(server(dir)))
			.message());
	}

	@Test
	void aPercentageIsRoundedDownSoOneFailureNeverReadsAsAll() {
		assertEquals("99.9% (9999/10000)", new CompatScore.Score(9999, 10000).message());
		assertEquals("99.9% (99999/100000)", new CompatScore.Score(99999, 100000).message());
	}

	@Test
	void theColourFollowsTheShare() {
		assertEquals("brightgreen", new CompatScore.Score(20, 20).color());
		assertEquals("green", new CompatScore.Score(20, 20, 1, null).color());
		assertEquals("yellow", new CompatScore.Score(16, 20).color());
		assertEquals("orange", new CompatScore.Score(10, 20).color());
		assertEquals("red", new CompatScore.Score(9, 20).color());
	}

	@Test
	void aCleanAuditCountsEachAreaAndTheLog() throws IOException {
		assertEquals("100% (15/15)", CompatScore.score(row(client(audit("audit", 14, 0, true))))
			.message());
	}

	@Test
	void auditFailuresCostTheirAreaAloneAndALogErrorItsOwnCheck() throws IOException {
		// Two failures in one area are one failed check
		assertEquals("93.3% (14/15)", CompatScore.score(row(client(audit("failing", 14, 2, true))))
			.message());
		assertEquals("86.6% (13/15)", CompatScore.score(row(client(audit("both", 14, 2, true, modError()))))
			.message());
		assertEquals("93.3% (14/15)", CompatScore.score(row(client(audit("log", 14, 0, true, modError()))))
			.message());
	}

	@Test
	void anAreaThatOnlyWarnedPassedAndOneThatOnlySkippedIsNotCounted() throws IOException {
		SmokeReport report = new SmokeReport("client");
		report.pass("models", "a model");
		report.skip("models", "a battery", "none near");
		report.warn("perf", "frame time", "slow");
		report.skip("sound", "a voice", "no device");
		report.markCompleted();
		assertEquals("100% (3/3)", CompatScore.score(row(client(write("mixed", report))))
			.message());
	}

	@Test
	void aReportThatIsMissingOrDoesNotAddUpGivesNoNumber() throws IOException {
		Path missing = audit("no-report", 3, 0, true);
		Files.delete(missing.resolve("smoke/client/report.txt"));
		Path cut = audit("cut-table", 3, 0, true);
		Path report = cut.resolve("smoke/client/report.txt");
		Files.write(report, Files.readAllLines(report)
			.stream()
			.filter(line -> !line.startsWith("area2 "))
			.toList());
		SmokeReport nothing = new SmokeReport("client");
		nothing.markCompleted();
		Path empty = write("no-areas", nothing);
		for (Path dir : List.of(missing, cut, empty)) {
			var score = CompatScore.score(row(client(dir)));
			assertEquals(CompatScore.UNREADABLE, score.message(), dir.toString());
			assertEquals("red", score.color());
		}
	}

	@Test
	void severalRunsAddUp() throws IOException {
		var score = CompatScore.score(row(server(gameTests("a", 9, 0)), client(audit("b", 8, 0, true))));
		assertEquals("100% (11/11)", score.message());
	}

	private static final List<String> LIST = List.of("[other] The Other Mod", "other.works | it works",
		"other.also | it also works", "other.gap | it should | gap: it does not", "other.seen | seen by hand | known: broken",
		"other.never | never tried | untested: no run");

	private static void report(Path dir, String... lines) throws IOException {
		Files.createDirectories(dir.resolve("smoke"));
		Files.write(dir.resolve(CompatScore.RESULTS), List.of(lines));
	}

	private CompatScore.Row listed(CompatScore.Run... runs) {
		var row = row(runs);
		row.catalog = CompatCatalog.parse(LIST);
		row.checks.add("other");
		return row;
	}

	@Test
	void theListedChecksCountAndAGapCountsAgainstTheScore() throws IOException {
		Path dir = gameTests("listed", 5, 0);
		report(dir, "other.works\tPASS\t", "other.also\tPASS\t", "other.gap\tFAIL\tit does not", "stranger.check\tPASS\t");
		var score = CompatScore.score(listed(server(dir)));
		// two of the four tested or known checks, and the run's two
		assertEquals("66.6% (4/6), 1 untested", score.message());
	}

	@Test
	void aCheckThatNeverReportedHasNotPassed() throws IOException {
		Path dir = gameTests("silent", 5, 0);
		report(dir, "other.works\tPASS\t");
		assertEquals("50.0% (3/6), 1 untested", CompatScore.score(listed(server(dir)))
			.message());
		assertEquals("33.3% (2/6), 1 untested", CompatScore.score(listed(server(gameTests("none", 5, 0))))
			.message());
	}

	@Test
	void aCheckMustPassInEveryRunThatReportsIt() throws IOException {
		Path first = gameTests("first", 5, 0);
		Path second = gameTests("second", 5, 0);
		report(first, "other.works\tPASS\t", "other.also\tPASS\t");
		report(second, "other.works\tFAIL\tnot here");
		assertEquals("62.5% (5/8), 1 untested", CompatScore.score(listed(server(first), server(second)))
			.message());
	}

	@Test
	void aModWithNothingListedGivesNoNumber() throws IOException {
		var row = listed(server(gameTests("unlisted", 5, 0)));
		row.checks.add("nobody");
		assertEquals("no checks listed for nobody", CompatScore.score(row)
			.message());
	}

	@Test
	void aRunThatDidNotFinishGivesNoNumber() throws IOException {
		Path good = gameTests("good", 5, 0);
		List<Path> unfinished = List.of(temp.resolve("never-ran"), write("crashed", start("Other Mod 1.2.3 (other)")),
			write("no-verdict", List.of(info("========= 5 GAME TESTS COMPLETE IN 1 min ="))));
		for (Path dir : unfinished) {
			var score = CompatScore.score(row(server(good), server(dir)));
			assertEquals(CompatScore.DID_NOT_FINISH, score.message(), dir.toString());
			assertEquals("red", score.color());
		}
		assertEquals(CompatScore.DID_NOT_FINISH, CompatScore.score(row(client(audit("cut", 3, 0, false))))
			.message());
		assertEquals(CompatScore.DID_NOT_FINISH, CompatScore.score(row(client(good)))
			.message());
		assertEquals(CompatScore.DID_NOT_FINISH, CompatScore.score(row())
			.message());
	}

	@Test
	void aModThatWasNotLoadedIsNotCompatible() throws IOException {
		var row = row(server(gameTests("absent", 5, 0)));
		row.loads.put("missing", "1.0");
		assertEquals("missing not loaded", CompatScore.score(row)
			.message());
	}

	@Test
	void theLoadedVersionMustBeTheOneOnTheBadge() throws IOException {
		var row = row(server(gameTests("version", 5, 0)));
		row.loads.put("other", "1.2");
		assertEquals("loaded other 1.2.3+mc1.21.1", CompatScore.score(row)
			.message());
		assertTrue(CompatScore.sameVersion("1.1.24+1.21.1+neoforge", "1.1.24"));
		assertTrue(CompatScore.sameVersion("2101.7.2-build.382", "2101.7.2"));
		assertFalse(CompatScore.sameVersion("1.1.240", "1.1.24"));
		assertFalse(CompatScore.sameVersion("1.1.24.1", "1.1.24"));
	}

	@Test
	void theModListIsReadAsTheGameWritesIt() {
		var mods = CompatScore.modList(start("Create: The Factory Must Grow 1.3.3a-community (tfmg)",
			"Sound Physics Remastered 1.21.1-1.5.2 (sound_physics_remastered)"));
		assertEquals("1.3.3a-community", mods.get("tfmg"));
		assertEquals("1.21.1-1.5.2", mods.get("sound_physics_remastered"));
		assertEquals(2, mods.size());
	}

	@Test
	void aBuildNumberIsProvedByTheModFileName() throws IOException {
		Path dir = gameTests("jar", 5, 0);
		var row = row(server(dir));
		row.jar = "create-1.21.1-6.0.10-257";
		assertEquals("create-1.21.1-6.0.10-257 not loaded", CompatScore.score(row)
			.message());
		Files.writeString(dir.resolve("logs/debug.log"),
			"[main/DEBUG]: Found valid mod file create-1.21.1-6.0.10-257-slim.jar with {create} mods\n");
		assertNull(CompatScore.score(row)
			.problem());
		row.jar = "create-1.21.1-6.0.10-25";
		assertEquals("create-1.21.1-6.0.10-25 not loaded", CompatScore.score(row)
			.message());
	}

	@Test
	void aSettingTheModRefusedGivesNoNumber() throws IOException {
		var row = row(client(audit("setting", 5, 0, true, "[main/WARN] [flywheel/]: 'OFF' is not a valid resource location")));
		row.forbid = "not a valid resource location";
		assertEquals("setting not applied", CompatScore.score(row)
			.message());
	}

	@Test
	void theCommandWritesTheBadgeShieldsReads() throws IOException {
		Path dir = gameTests("main", 4, 0);
		Path audit = audit("main-audit", 3, 0, true);
		Path allow = temp.resolve("none.txt");
		Files.writeString(allow, "");
		Path out = temp.resolve("badges/other.json");
		Path list = temp.resolve("checks.txt");
		Files.write(list, List.of("[other] The Other Mod", "other.works | it works"));
		report(dir, "other.works\tPASS\t");
		CompatScore.main(new String[] {"--label", "Other \"1.2.3\"", "--out", out.toString(), "--gametest",
			dir.toString(), "--audit", audit.toString(), "--allow", allow.toString(), "--load", "other=1.2.3",
			"--forbid", "never printed", "--catalog", list.toString(), "--checks", "other"});
		assertEquals("{\"schemaVersion\":1,\"label\":\"Other \\\"1.2.3\\\"\",\"message\":\"100% (7/7)\","
			+ "\"color\":\"brightgreen\"}\n", Files.readString(out));
	}

	@Test
	void theCommandRefusesAnIncompleteOrUnknownArgument() {
		assertThrows(IllegalArgumentException.class, () -> CompatScore.main(new String[] {"--label", "x"}));
		assertThrows(IllegalArgumentException.class, () -> CompatScore.main(new String[] {"--nonsense"}));
		assertThrows(IllegalArgumentException.class, () -> CompatScore.main(new String[] {"--load", "noversion"}));
		assertThrows(IllegalArgumentException.class, () -> CompatScore.main(new String[] {"--label", "x", "--out", "y",
			"--gametest", "z", "--checks", "other"}));
	}
}
