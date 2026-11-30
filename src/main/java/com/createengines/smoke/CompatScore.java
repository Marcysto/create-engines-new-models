package com.createengines.smoke;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns what a compatibility row's runs left behind (src/smoke/compat-rows.json, docs/COMPAT.md) into the badge the README
 * and the mod page show: the share of that row's checks that passed with the other mod loaded. It writes the JSON a
 * shields.io endpoint badge reads, and beside it the page the badge links to, saying what failed ({@link CompatPage}). CI
 * runs it after each row (scripts/compat-row.sh).
 *
 * <p>The checks are the row's mods' own, from {@link CompatCatalog}, plus each run's: that its log has no error, and for a
 * GameTest server that every GameTest passes, or for a client audit one check for each area its report counts (models,
 * Ponder, sound and so on), so one failure in an audit costs that area alone. A listed
 * check with no result counts as failed, and so does a gap known only by hand; an untested one is counted apart. A
 * percentage is only given when every run finished and the log shows the named mods, at the named versions, were really
 * loaded: otherwise the badge says what went wrong. It is rounded down, so a single failure never reads as 100%.
 *
 * <p>Arguments: {@code --label TEXT --out FILE (--audit DIR | --gametest DIR)... [--allow FILE]...
 * [--load MODID=VERSION]... [--jar NAME] [--forbid TEXT] [--catalog FILE --checks MOD...] [--run URL]}. The page is
 * written to the badge's file name with {@code .md}. Pure Java with no Minecraft imports.
 */
public final class CompatScore {

	/** One run of a row: its game folder, and whether it was a client audit or a GameTest server. */
	public record Run(Path dir, boolean audit) {
	}

	public static final class Row {
		public String label;
		public final List<Run> runs = new ArrayList<>();
		public final List<Path> allow = new ArrayList<>();
		/** Mod id to the version the badge's label promises. */
		public final Map<String, String> loads = new LinkedHashMap<>();
		/** A mod file name (without .jar) the log must name, for a build number the mod list does not show. */
		public String jar;
		/** Log text that means the row's setting was not applied. */
		public String forbid;
		/** The list of checks, and the mods in it whose checks this row's badge counts. */
		public CompatCatalog catalog;
		public final List<String> checks = new ArrayList<>();
	}

	/** {@code problem} is null for a row that has a score. */
	public record Score(int passed, int total, int untested, String problem) {

		public Score(int passed, int total) {
			this(passed, total, 0, null);
		}

		public String message() {
			if (problem != null)
				return problem;
			String share = passed == total ? "100%" : permille() / 10 + "." + permille() % 10 + "%";
			return share + " (" + passed + "/" + total + ")" + (untested == 0 ? "" : ", " + untested + " untested");
		}

		public String color() {
			if (problem != null)
				return "red";
			if (passed == total)
				return untested == 0 ? "brightgreen" : "green";
			if (permille() >= 800)
				return "yellow";
			return permille() >= 500 ? "orange" : "red";
		}

		private int permille() {
			return (int) (passed * 1000L / total);
		}

		static Score failed(String problem) {
			return new Score(0, 0, 0, problem);
		}
	}

	static final String DID_NOT_FINISH = "did not finish";
	static final String UNREADABLE = "report unreadable";
	/** Where a run's game folder holds its compatibility check results (the GameTests' CompatChecks writes them). */
	static final String RESULTS = "smoke/compat-checks.tsv";

	private static final String TEST_REPORTER = ".LogTestReporter/]: ";
	private static final Pattern TESTS_COMPLETE = Pattern.compile("=+ (\\d+) GAME TESTS COMPLETE");
	private static final Pattern ALL_PASSED = Pattern.compile("All \\d+ required tests passed");
	private static final Pattern TESTS_FAILED = Pattern.compile("(\\d+) (required|optional) tests failed");
	/** One line of a report's table: area, then how many checks passed, warned, failed and were skipped. */
	private static final Pattern AREA = Pattern.compile("^(\\S+)\\s+(\\d+)\\s+(\\d+)\\s+(\\d+)\\s+(\\d+)\\s*$");
	private static final Pattern MOD_ENTRY = Pattern.compile("^\\s+\\S.*\\s(\\S+) \\(([a-z0-9_.-]+)\\)\\s*$");

	private CompatScore() {
	}

	public static void main(String[] args) throws IOException {
		Row row = new Row();
		Path out = null;
		String url = null;
		for (int i = 0; i < args.length; i++) {
			switch (args[i]) {
				case "--label" -> row.label = args[++i];
				case "--run" -> url = args[++i];
				case "--out" -> out = Path.of(args[++i]);
				case "--audit" -> row.runs.add(new Run(Path.of(args[++i]), true));
				case "--gametest" -> row.runs.add(new Run(Path.of(args[++i]), false));
				case "--allow" -> row.allow.add(Path.of(args[++i]));
				case "--load" -> {
					String[] pair = args[++i].split("=", 2);
					if (pair.length != 2)
						throw new IllegalArgumentException("--load needs MODID=VERSION, not " + pair[0]);
					row.loads.put(pair[0], pair[1]);
				}
				case "--jar" -> row.jar = args[++i];
				case "--forbid" -> row.forbid = args[++i];
				case "--catalog" -> row.catalog = CompatCatalog.read(Path.of(args[++i]));
				case "--checks" -> row.checks.add(args[++i]);
				default -> throw new IllegalArgumentException("unknown argument " + args[i]);
			}
		}
		if (row.label == null || out == null || row.runs.isEmpty())
			throw new IllegalArgumentException("--label, --out and at least one --audit or --gametest are required");
		if (!row.checks.isEmpty() && row.catalog == null)
			throw new IllegalArgumentException("--checks needs --catalog");
		CompatPage page = new CompatPage();
		Score score = score(row, page);
		if (out.getParent() != null)
			Files.createDirectories(out.getParent());
		Files.writeString(out, badge(row.label, score), StandardCharsets.UTF_8);
		Files.writeString(pageFile(out), page.render(row.label, score, url), StandardCharsets.UTF_8);
		System.out.println(row.label + ": " + score.message());
		if (score.problem() != null)
			System.exit(1);
	}

	/** The page beside a badge: its file name with {@code .md} in place of {@code .json}. */
	static Path pageFile(Path badge) {
		return badge.resolveSibling(badge.getFileName()
			.toString()
			.replaceFirst("\\.json$", "") + ".md");
	}

	/** The shields.io endpoint format (https://shields.io/badges/endpoint-badge). */
	static String badge(String label, Score score) {
		return "{\"schemaVersion\":1,\"label\":\"" + escape(label) + "\",\"message\":\"" + escape(score.message())
			+ "\",\"color\":\"" + score.color() + "\"}\n";
	}

	private static String escape(String text) {
		return text.replace("\\", "\\\\")
			.replace("\"", "\\\"");
	}

	public static Score score(Row row) throws IOException {
		return score(row, new CompatPage());
	}

	/** As {@link #score(Row)}, also noting on {@code page} what failed. */
	static Score score(Row row, CompatPage page) throws IOException {
		// First, so a run that gives no number still says what it left behind
		for (Run run : row.runs)
			note(row, run, page);
		int passed = 0;
		int total = 0;
		// Check id to whether every run that reported it passed it
		Map<String, Boolean> results = new LinkedHashMap<>();
		for (Run run : row.runs) {
			Path log = run.dir()
				.resolve("logs/latest.log");
			if (!Files.exists(log))
				return Score.failed(DID_NOT_FINISH);
			List<String> lines = read(log);
			String wrong = checkLoaded(row, run, lines);
			Score one = run.audit() ? audit(row, run, lines) : gameTests(row, lines);
			// A crash while loading leaves no mod list: say it did not finish rather than blame the mod list
			if (one.problem() != null)
				return one;
			if (wrong != null)
				return Score.failed(wrong);
			passed += one.passed();
			total += one.total();
			Path reported = run.dir()
				.resolve(RESULTS);
			if (Files.exists(reported))
				for (String line : read(reported)) {
					String[] fields = line.split("\t", 3);
					if (fields.length >= 2)
						results.merge(fields[0], fields[1].equals("PASS"), Boolean::logicalAnd);
				}
		}
		if (total == 0)
			return Score.failed(DID_NOT_FINISH);
		int untested = 0;
		for (String mod : row.checks) {
			List<CompatCatalog.Check> listed = row.catalog.of(mod);
			if (listed.isEmpty())
				return Score.failed("no checks listed for " + mod);
			for (CompatCatalog.Check check : listed) {
				if (check.kind() == CompatCatalog.Kind.UNTESTED) {
					untested++;
					continue;
				}
				total++;
				if (check.tested() && results.getOrDefault(check.id(), false))
					passed++;
				else
					page.checks.add(check.does() + ": " + (!check.why()
						.isEmpty() ? check.why() : results.containsKey(check.id()) ? "failed" : "did not report"));
			}
		}
		return new Score(passed, total, untested, null);
	}

	private static void note(Row row, Run run, CompatPage page) throws IOException {
		Path report = run.dir()
			.resolve("smoke/client/report.txt");
		if (run.audit() && Files.exists(report)) {
			boolean failures = false;
			for (String line : read(report)) {
				if (failures && line.startsWith("  "))
					page.audit.add(line);
				else
					failures = line.equals("FAIL:");
			}
		}
		Path log = run.dir()
			.resolve("logs/latest.log");
		if (!Files.exists(log))
			return;
		List<String> lines = read(log);
		if (!run.audit()) {
			for (String line : lines) {
				int test = line.indexOf(TEST_REPORTER);
				if (test >= 0 && line.contains("/ERROR]"))
					page.tests.add(line.substring(test + TEST_REPORTER.length()));
			}
			lines = withoutTests(lines);
		}
		for (LogScanner.Finding finding : scanner(row).scan(lines))
			if (finding.severity() == LogScanner.Severity.FAIL)
				page.log.add(finding.message() + (finding.count() > 1 ? " (x" + finding.count() + ")" : ""));
	}

	/** The game logs each failed test as an error. Those are counted as tests, so the log check leaves them out. */
	private static List<String> withoutTests(List<String> lines) {
		return lines.stream()
			.filter(line -> !line.contains(TEST_REPORTER))
			.toList();
	}

	private static List<String> read(Path file) throws IOException {
		return Files.readAllLines(file, StandardCharsets.ISO_8859_1);
	}

	private static LogScanner scanner(Row row) throws IOException {
		LogScanner scanner = new LogScanner();
		for (Path allow : row.allow)
			scanner.configure(Files.readString(allow, StandardCharsets.UTF_8));
		return scanner;
	}

	private static Score audit(Row row, Run run, List<String> lines) throws IOException {
		Path dir = run.dir()
			.resolve("smoke/client");
		Path result = dir.resolve("result.properties");
		if (!Files.exists(result))
			return Score.failed(DID_NOT_FINISH);
		Properties properties = new Properties();
		try (var in = Files.newBufferedReader(result)) {
			properties.load(in);
		}
		if (!Boolean.parseBoolean(properties.getProperty("completed", "false")))
			return Score.failed(DID_NOT_FINISH);
		Path report = dir.resolve("report.txt");
		if (!Files.exists(report))
			return Score.failed(UNREADABLE);
		int areas = 0;
		int passedAreas = 0;
		long passes = 0;
		long failures = 0;
		for (String line : read(report)) {
			Matcher area = AREA.matcher(line);
			if (!area.matches() || area.group(1)
				.equals("TOTAL"))
				continue;
			long passed = Long.parseLong(area.group(2));
			long warned = Long.parseLong(area.group(3));
			long failed = Long.parseLong(area.group(4));
			passes += passed;
			failures += failed;
			// An area that only skipped proves nothing either way
			if (passed + warned + failed == 0)
				continue;
			areas++;
			if (failed == 0)
				passedAreas++;
		}
		// A table that does not add up to what the run counted has been cut short or garbled
		if (areas == 0 || passes != count(properties, "passes") || failures != count(properties, "failures"))
			return Score.failed(UNREADABLE);
		return withLog(passedAreas, areas, clean(row, lines));
	}

	private static long count(Properties properties, String name) {
		return Long.parseLong(properties.getProperty(name, "-1"));
	}

	/** A run's own checks, and the one every run has: that its log has no error. */
	private static Score withLog(int passed, int total, boolean cleanLog) {
		return new Score(passed + (cleanLog ? 1 : 0), total + 1);
	}

	private static boolean clean(Row row, List<String> lines) throws IOException {
		return scanner(row).scan(lines)
			.stream()
			.noneMatch(finding -> finding.severity() == LogScanner.Severity.FAIL);
	}

	private static Score gameTests(Row row, List<String> lines) throws IOException {
		int tests = -1;
		int failed = 0;
		boolean decided = false;
		for (String line : lines) {
			Matcher complete = TESTS_COMPLETE.matcher(line);
			if (complete.find())
				tests = Integer.parseInt(complete.group(1));
			Matcher failures = TESTS_FAILED.matcher(line);
			if (failures.find()) {
				failed += Integer.parseInt(failures.group(1));
				decided |= failures.group(2)
					.equals("required");
			}
			decided |= ALL_PASSED.matcher(line)
				.find();
		}
		if (tests <= 0 || !decided || failed > tests)
			return Score.failed(DID_NOT_FINISH);
		return withLog(failed == 0 ? 1 : 0, 1, clean(row, withoutTests(lines)));
	}

	/** Why this run does not prove what the badge's label says, or null when it does. */
	private static String checkLoaded(Row row, Run run, List<String> lines) throws IOException {
		Map<String, String> mods = modList(lines);
		for (var wanted : row.loads.entrySet()) {
			String version = mods.get(wanted.getKey());
			if (version == null)
				return wanted.getKey() + " not loaded";
			if (!sameVersion(version, wanted.getValue()))
				return "loaded " + wanted.getKey() + " " + version;
		}
		if (row.jar != null) {
			Pattern file = Pattern.compile("Found valid mod file " + Pattern.quote(row.jar) + "(-slim)?\\.jar");
			Path debug = run.dir()
				.resolve("logs/debug.log");
			boolean found = lines.stream()
				.anyMatch(line -> file.matcher(line)
					.find())
				|| Files.exists(debug) && read(debug).stream()
					.anyMatch(line -> file.matcher(line)
						.find());
			if (!found)
				return row.jar + " not loaded";
		}
		if (row.forbid != null && lines.stream()
			.anyMatch(line -> line.contains(row.forbid)))
			return "setting not applied";
		return null;
	}

	/** Mod id to version, from the "Mod List" block the game writes while starting. */
	static Map<String, String> modList(List<String> lines) {
		Map<String, String> mods = new LinkedHashMap<>();
		boolean inList = false;
		for (String line : lines) {
			if (line.strip()
				.equals("Mod List:")) {
				inList = true;
			} else if (inList && line.startsWith("[")) {
				inList = false;
			} else if (inList) {
				Matcher entry = MOD_ENTRY.matcher(line);
				if (entry.matches())
					mods.put(entry.group(2), entry.group(1));
			}
		}
		return mods;
	}

	/** 1.1.24 is satisfied by 1.1.24+1.21.1, but not by 1.1.240 or 1.1.24.1. */
	static boolean sameVersion(String loaded, String wanted) {
		return loaded.equals(wanted) || loaded.startsWith(wanted + "+") || loaded.startsWith(wanted + "-");
	}
}
