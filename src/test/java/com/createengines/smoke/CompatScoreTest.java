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

	private Path audit(String folder, int passes, int failures, boolean completed, String... extra) throws IOException {
		List<String> lines = start("Other Mod 1.2.3 (other)");
		lines.addAll(List.of(extra));
		Path dir = write(folder, lines);
		Path report = dir.resolve("smoke/client");
		Files.createDirectories(report);
		Files.writeString(report.resolve("result.properties"), "run=client\ncompleted=" + completed + "\nfailures="
			+ failures + "\nwarnings=0\npasses=" + passes + "\n");
		StringBuilder text = new StringBuilder("SMOKE REPORT client\n\n");
		if (failures > 0) {
			text.append("FAIL:\n");
			for (int i = 0; i < failures; i++)
				text.append("  [model] thing ")
					.append(i)
					.append(" - broken\n");
		}
		Files.writeString(report.resolve("report.txt"), text.toString());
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
	void aCleanGameTestRunCountsEveryTestAndTheLog() throws IOException {
		var score = CompatScore.score(row(server(gameTests("clean", 757, 0))));
		assertEquals("100% (758/758)", score.message());
		assertEquals("brightgreen", score.color());
	}

	@Test
	void aFailedTestIsCountedOnceAlthoughTheGameLogsItAsAnError() throws IOException {
		var score = CompatScore.score(row(server(gameTests("one", 757, 1, testFailure("aThing")))));
		assertEquals("99.8% (757/758)", score.message());
		assertEquals("yellow", score.color());
	}

	@Test
	void anErrorInTheLogFailsTheLogCheckEvenWhenEveryTestPassed() throws IOException {
		var score = CompatScore.score(row(server(gameTests("dirty", 757, 0, modError()))));
		assertEquals("99.8% (757/758)", score.message());
	}

	@Test
	void anAllowedErrorDoesNotFailTheLogCheck() throws IOException {
		var row = row(server(gameTests("allowed", 10, 0, modError())));
		Path allow = temp.resolve("allow.txt");
		Files.writeString(allow, "# its own broken recipe\nrecipe other:thing\n");
		row.allow.add(allow);
		assertEquals("100% (11/11)", CompatScore.score(row)
			.message());
	}

	@Test
	void optionalTestFailuresCountToo() throws IOException {
		Path dir = gameTests("optional", 10, 0, info("2 optional tests failed"));
		assertEquals("81.8% (9/11)", CompatScore.score(row(server(dir)))
			.message());
	}

	@Test
	void aPercentageIsRoundedDownSoOneFailureNeverReadsAsAll() {
		assertEquals("99.9% (9999/10000)", new CompatScore.Score(9999, 10000, null).message());
		assertEquals("99.9% (99999/100000)", new CompatScore.Score(99999, 100000, null).message());
	}

	@Test
	void theColourFollowsTheShare() {
		assertEquals("brightgreen", new CompatScore.Score(20, 20, null).color());
		assertEquals("yellow", new CompatScore.Score(19, 20, null).color());
		assertEquals("orange", new CompatScore.Score(16, 20, null).color());
		assertEquals("red", new CompatScore.Score(15, 20, null).color());
	}

	@Test
	void aCleanAuditCountsItsChecksTheCompletionAndTheLog() throws IOException {
		var score = CompatScore.score(row(client(audit("audit", 20, 0, true))));
		assertEquals("100% (22/22)", score.message());
	}

	@Test
	void auditFailuresAndLogErrorsLowerTheScore() throws IOException {
		var score = CompatScore.score(row(client(audit("failing", 17, 2, true, modError()))));
		assertEquals("85.7% (18/21)", score.message());
	}

	@Test
	void severalRunsAddUp() throws IOException {
		var score = CompatScore.score(row(server(gameTests("a", 9, 0)), client(audit("b", 8, 0, true))));
		assertEquals("100% (20/20)", score.message());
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
		CompatScore.main(new String[] {"--label", "Other \"1.2.3\"", "--out", out.toString(), "--gametest",
			dir.toString(), "--audit", audit.toString(), "--allow", allow.toString(), "--load", "other=1.2.3",
			"--forbid", "never printed"});
		assertEquals("{\"schemaVersion\":1,\"label\":\"Other \\\"1.2.3\\\"\",\"message\":\"100% (10/10)\","
			+ "\"color\":\"brightgreen\"}\n", Files.readString(out));
	}

	@Test
	void theCommandRefusesAnIncompleteOrUnknownArgument() {
		assertThrows(IllegalArgumentException.class, () -> CompatScore.main(new String[] {"--label", "x"}));
		assertThrows(IllegalArgumentException.class, () -> CompatScore.main(new String[] {"--nonsense"}));
		assertThrows(IllegalArgumentException.class, () -> CompatScore.main(new String[] {"--load", "noversion"}));
	}
}
