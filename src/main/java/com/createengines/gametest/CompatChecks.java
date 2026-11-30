package com.createengines.gametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.createengines.smoke.CompatCatalog;

import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

/**
 * How a compatibility GameTest reports its check (src/smoke/compat-checks.txt, docs/COMPAT.md "Compatibility scores").
 * The result goes to {@code smoke/compat-checks.tsv} in the game folder, which the score is made from. The test itself
 * fails only when the result is not what the catalog says: a check that should work and does not, or a listed gap that
 * has closed. A listed gap that still fails passes the test and counts against the score.
 *
 * <p>A check says what is wrong by returning a sentence. Anything that goes wrong while setting it up is an ordinary
 * assertion, which fails the test whatever the catalog says, so a broken rig is never taken for a gap.
 */
public final class CompatChecks {

	/** The system property build.gradle gives every run: where the catalog is. */
	public static final String PROPERTY = "create_engines.compatChecks";
	/** Where the results go, from the game folder. */
	public static final String RESULTS = "smoke/compat-checks.tsv";

	private static CompatCatalog catalog;
	private static boolean started;

	private CompatChecks() {
	}

	/** True, after passing the test, when a mod the check needs is not in this run. */
	public static boolean absent(GameTestHelper helper, String... mods) {
		for (String mod : mods)
			if (!ModList.get()
				.isLoaded(mod)) {
				helper.succeed();
				return true;
			}
		return false;
	}

	/** Judges the check now: {@code probe} returns null when it works, and what is wrong when it does not. */
	public static void check(GameTestHelper helper, String id, Supplier<String> probe) {
		settle(helper, id, probe.get());
	}

	/** Records the result, then passes or fails the test as the catalog says that result should. */
	public static void settle(GameTestHelper helper, String id, String problem) {
		settleAll(helper, java.util.Collections.singletonMap(id, problem));
	}

	/** The same for several checks one test makes: every result is recorded before any of them can fail the test. */
	public static void settleAll(GameTestHelper helper, Map<String, String> results) {
		List<String> surprises = new ArrayList<>();
		for (var result : results.entrySet()) {
			String id = result.getKey();
			String problem = result.getValue();
			CompatCatalog.Check listed = catalog().get(id);
			if (listed == null || !listed.tested()) {
				surprises.add(id + " is not a tested check in src/smoke/compat-checks.txt");
				continue;
			}
			record(id, problem);
			boolean gap = listed.kind() == CompatCatalog.Kind.GAP;
			if (problem == null && gap)
				surprises.add(id + " works now: take its 'gap' off in src/smoke/compat-checks.txt and regenerate the docs");
			else if (problem != null && !gap)
				surprises.add(id + ": " + problem);
		}
		helper.assertTrue(surprises.isEmpty(), String.join("; ", surprises));
		helper.succeed();
	}

	/** For a test that asserts its own way: call just before it succeeds, and nothing is recorded if it never does. */
	public static void passed(String id) {
		record(id, null);
	}

	private static synchronized CompatCatalog catalog() {
		if (catalog == null) {
			String file = System.getProperty(PROPERTY);
			if (file == null)
				throw new IllegalStateException("the run does not set " + PROPERTY);
			try {
				catalog = CompatCatalog.read(Path.of(file));
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		return catalog;
	}

	private static synchronized void record(String id, String problem) {
		Path file = FMLPaths.GAMEDIR.get()
			.resolve(RESULTS);
		String line = id + "\t" + (problem == null ? "PASS" : "FAIL") + "\t"
			+ (problem == null ? "" : problem.replaceAll("\\s+", " ")) + "\n";
		try {
			Files.createDirectories(file.getParent());
			// The first result of a run replaces the file, so no result is left over from the run before
			Files.writeString(file, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
				started ? StandardOpenOption.APPEND : StandardOpenOption.TRUNCATE_EXISTING);
			started = true;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		org.slf4j.LoggerFactory.getLogger(CompatChecks.class)
			.info("COMPAT {}", line.strip()
				.replace('\t', ' '));
	}
}
