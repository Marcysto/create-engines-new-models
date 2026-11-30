package com.createengines.smoke;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The list of compatibility checks (src/smoke/compat-checks.txt): every thing this mod and another are expected to do
 * together, and which of them are known not to work. One check to a line:
 *
 * <pre>mod.name | what a player gets [| gap: why it fails | known: why it fails, with no test | untested: why unknown]</pre>
 *
 * A line {@code [mod] Name} gives a mod's name for the page generated from this list.
 *
 * A {@code gap} has a test that is expected to fail, a {@code known} gap was seen by hand and has no test, and an
 * {@code untested} one has neither: it is shown but not counted. Pure Java with no Minecraft imports.
 */
public final class CompatCatalog {

	public enum Kind {
		/** Tested, and expected to work. */
		WORKS,
		/** Tested, and known not to work. */
		GAP,
		/** Known not to work from use by hand; there is no test. */
		KNOWN,
		/** Not tried: not counted either way. */
		UNTESTED
	}

	public record Check(String id, String does, Kind kind, String why) {

		/** The mod the check belongs to: its id up to the first dot. */
		public String mod() {
			return id.substring(0, id.indexOf('.'));
		}

		/** Whether a test reports on it. */
		public boolean tested() {
			return kind == Kind.WORKS || kind == Kind.GAP;
		}
	}

	private final Map<String, Check> checks;
	private final Map<String, String> names;

	private CompatCatalog(Map<String, Check> checks, Map<String, String> names) {
		this.checks = checks;
		this.names = names;
	}

	public static CompatCatalog read(Path file) throws IOException {
		return parse(Files.readAllLines(file, StandardCharsets.UTF_8));
	}

	public static CompatCatalog parse(List<String> lines) {
		Map<String, Check> checks = new LinkedHashMap<>();
		Map<String, String> names = new LinkedHashMap<>();
		for (String line : lines) {
			if (line.isBlank() || line.startsWith("#"))
				continue;
			if (line.startsWith("[")) {
				int close = line.indexOf(']');
				if (close < 2 || line.substring(close + 1)
					.isBlank())
					throw new IllegalArgumentException("a mod's name is '[mod] Name', not: " + line);
				names.put(line.substring(1, close), line.substring(close + 1)
					.strip());
				continue;
			}
			String[] parts = line.split("\\|");
			if (parts.length < 2 || parts.length > 3)
				throw new IllegalArgumentException("a check is 'id | what it does [| kind: why]', not: " + line);
			String id = parts[0].strip();
			if (!id.matches("[a-z0-9_-]+\\.[a-z0-9-]+"))
				throw new IllegalArgumentException("a check id is mod.name in lower case, not: " + id);
			Kind kind = Kind.WORKS;
			String why = "";
			if (parts.length == 3) {
				String[] note = parts[2].strip()
					.split(":", 2);
				kind = switch (note[0]) {
					case "gap" -> Kind.GAP;
					case "known" -> Kind.KNOWN;
					case "untested" -> Kind.UNTESTED;
					default -> throw new IllegalArgumentException("unknown kind in: " + line);
				};
				why = note.length == 2 ? note[1].strip() : "";
				if (why.isEmpty())
					throw new IllegalArgumentException("say why: " + line);
			}
			String does = parts[1].strip();
			if (does.isEmpty())
				throw new IllegalArgumentException("say what the check is: " + line);
			if (checks.put(id, new Check(id, does, kind, why)) != null)
				throw new IllegalArgumentException(id + " is listed twice");
		}
		for (Check check : checks.values())
			if (!names.containsKey(check.mod()))
				throw new IllegalArgumentException(check.id() + " has no '[" + check.mod() + "] Name' line");
		return new CompatCatalog(checks, names);
	}

	/** The check with this id, or null if the list has none. */
	public Check get(String id) {
		return checks.get(id);
	}

	/** Every check, in the file's order. */
	public List<Check> all() {
		return List.copyOf(checks.values());
	}

	public List<Check> of(String mod) {
		return checks.values()
			.stream()
			.filter(check -> check.mod()
				.equals(mod))
			.toList();
	}

	/** The page for players (docs/COMPAT-CHECKS.md): every mod's checks, and what does not work. */
	public String markdown() {
		StringBuilder out = new StringBuilder("""
			# Compatibility checks

			Generated from [compat-checks.txt](../src/smoke/compat-checks.txt): do not edit this page. What the scores count is in
			[COMPAT.md](COMPAT.md#compatibility-scores). This page lists what is expected to work and what is known not to; the
			badges show what the latest CI run found, and each links to a page saying what failed.

			""" + CompatPage.NOTE + """

			| Mark | Meaning |
			|---|---|
			| ✅ | tested, expected to work |
			| ❌ | known not to work: counts against the score |
			| ❔ | not tested: not counted |
			""");
		for (var mod : names.entrySet()) {
			List<Check> mine = of(mod.getKey());
			if (mine.isEmpty())
				continue;
			long gaps = mine.stream()
				.filter(check -> check.kind() == Kind.GAP || check.kind() == Kind.KNOWN)
				.count();
			long untested = mine.stream()
				.filter(check -> check.kind() == Kind.UNTESTED)
				.count();
			String summary = gaps == 1 ? "1 known gap." : gaps > 1 ? gaps + " known gaps."
				: untested == 0 ? "No known gap." : "No known gap, and not everything is tested.";
			out.append("\n## ")
				.append(mod.getValue())
				.append("\n\n")
				.append(summary)
				.append("\n\n| | Check | Why not |\n|---|---|---|\n");
			for (Check check : mine)
				out.append("| ")
					.append(switch (check.kind()) {
						case WORKS -> "✅";
						case GAP, KNOWN -> "❌";
						case UNTESTED -> "❔";
					})
					.append(" | ")
					.append(check.does())
					.append(" | ")
					.append(check.why())
					.append(check.kind() == Kind.KNOWN ? " (no automated test)" : "")
					.append(" |\n");
		}
		return out.toString();
	}
}
