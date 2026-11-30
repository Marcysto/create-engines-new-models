package com.createengines.smoke;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The page behind a compatibility badge (docs/COMPAT.md, "Compatibility scores"): what failed in the run that made the
 * score. {@link CompatScore} fills it while it counts, and CI publishes it beside the badge. Pure Java with no Minecraft
 * imports.
 */
public final class CompatPage {

	/** What a reader should not conclude from a score. The README, the mod page, docs/COMPAT.md and the check list say it too. */
	public static final String NOTE = """
		**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
		something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
		covers only what its checks try, not every way of playing the two together.
		""";

	/** The most lines one section lists, and the longest line: a broken run logs thousands. */
	static final int LINES = 30;
	static final int WIDTH = 400;

	/** A listed check that counted against the score. */
	final Set<String> checks = new LinkedHashSet<>();
	/** A failed line of a client audit's report. */
	final Set<String> audit = new LinkedHashSet<>();
	/** A failed GameTest, as the game logged it. */
	final Set<String> tests = new LinkedHashSet<>();
	/** An error in a run's log. */
	final Set<String> log = new LinkedHashSet<>();

	/** The whole page. {@code run} is where the run can be read, or null. */
	String render(String label, CompatScore.Score score, String run) {
		StringBuilder out = new StringBuilder("# ").append(label)
			.append(": ")
			.append(score.message())
			.append("\n\n")
			.append(NOTE);
		if (run != null)
			out.append("\n[The run that made this score](")
				.append(run)
				.append("), with its logs and reports.\n");
		if (score.problem() != null)
			out.append("\n**No score:** ")
				.append(score.problem())
				.append(". What the run left behind is below.\n");
		section(out, "Failed checks", new ArrayList<>(checks));
		section(out, "Failed in the client audit", new ArrayList<>(audit));
		section(out, "Failed GameTests", new ArrayList<>(tests));
		section(out, "Errors in the log", new ArrayList<>(log));
		if (checks.isEmpty() && audit.isEmpty() && tests.isEmpty() && log.isEmpty())
			out.append(score.problem() == null && score.passed() == score.total() ? "\nEvery check passed.\n"
				: "\nThe run left no failure to list.\n");
		return out.toString();
	}

	/** A heading and its lines in a code block, so nothing a log says is read as Markdown. */
	private static void section(StringBuilder out, String title, List<String> lines) {
		if (lines.isEmpty())
			return;
		out.append("\n## ")
			.append(title)
			.append("\n\n~~~text\n");
		for (String line : lines.subList(0, Math.min(LINES, lines.size()))) {
			String flat = line.strip();
			out.append(flat.length() > WIDTH ? flat.substring(0, WIDTH) + " ..." : flat)
				.append('\n');
		}
		out.append("~~~\n");
		if (lines.size() > LINES)
			out.append("\nAnd ")
				.append(lines.size() - LINES)
				.append(" more.\n");
	}
}
