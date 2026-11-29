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
 * shields.io endpoint badge reads. CI runs it after each row (scripts/compat-row.sh).
 *
 * <p>A client audit counts its own checks plus the log check, exactly as {@link SmokeVerify} does. A GameTest run counts
 * its tests plus one check for a clean log. Rows with several runs add them up. A percentage is only given when every
 * run finished and the log shows the named mods, at the named versions, were really loaded: otherwise the badge says
 * what went wrong. It is rounded down, so a single failure never reads as 100%.
 *
 * <p>Arguments: {@code --label TEXT --out FILE (--audit DIR | --gametest DIR)... [--allow FILE]...
 * [--load MODID=VERSION]... [--jar NAME] [--forbid TEXT]}. Pure Java with no Minecraft imports.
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
	}

	/** {@code problem} is null for a row that has a score. */
	public record Score(int passed, int total, String problem) {

		public String message() {
			if (problem != null)
				return problem;
			if (passed == total)
				return "100% (" + passed + "/" + total + ")";
			int permille = permille();
			return permille / 10 + "." + permille % 10 + "% (" + passed + "/" + total + ")";
		}

		public String color() {
			if (problem != null)
				return "red";
			if (passed == total)
				return "brightgreen";
			if (permille() >= 950)
				return "yellow";
			return permille() >= 800 ? "orange" : "red";
		}

		private int permille() {
			return (int) (passed * 1000L / total);
		}

		static Score failed(String problem) {
			return new Score(0, 0, problem);
		}
	}

	static final String DID_NOT_FINISH = "did not finish";

	private static final Pattern TESTS_COMPLETE = Pattern.compile("=+ (\\d+) GAME TESTS COMPLETE");
	private static final Pattern ALL_PASSED = Pattern.compile("All \\d+ required tests passed");
	private static final Pattern TESTS_FAILED = Pattern.compile("(\\d+) (required|optional) tests failed");
	private static final Pattern MOD_ENTRY = Pattern.compile("^\\s+\\S.*\\s(\\S+) \\(([a-z0-9_.-]+)\\)\\s*$");

	private CompatScore() {
	}

	public static void main(String[] args) throws IOException {
		Row row = new Row();
		Path out = null;
		for (int i = 0; i < args.length; i++) {
			switch (args[i]) {
				case "--label" -> row.label = args[++i];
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
				default -> throw new IllegalArgumentException("unknown argument " + args[i]);
			}
		}
		if (row.label == null || out == null || row.runs.isEmpty())
			throw new IllegalArgumentException("--label, --out and at least one --audit or --gametest are required");
		Score score = score(row);
		if (out.getParent() != null)
			Files.createDirectories(out.getParent());
		Files.writeString(out, badge(row.label, score), StandardCharsets.UTF_8);
		System.out.println(row.label + ": " + score.message());
		if (score.problem() != null)
			System.exit(1);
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
		int passed = 0;
		int total = 0;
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
		}
		return total == 0 ? Score.failed(DID_NOT_FINISH) : new Score(passed, total, null);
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
		SmokeReport report = SmokeVerify.verify("compat", dir, null, null, false);
		LogScanner.report(scanner(row).scan(lines), report);
		int passed = report.count(SmokeReport.Status.PASS);
		return new Score(passed, passed + report.count(SmokeReport.Status.FAIL), null);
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
		// The game logs each failed test as an error. Those are already counted above, so the log check leaves them out
		List<String> others = lines.stream()
			.filter(line -> !line.contains(".LogTestReporter/]"))
			.toList();
		boolean clean = scanner(row).scan(others)
			.stream()
			.noneMatch(finding -> finding.severity() == LogScanner.Severity.FAIL);
		return new Score(tests - failed + (clean ? 1 : 0), tests + 1, null);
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
