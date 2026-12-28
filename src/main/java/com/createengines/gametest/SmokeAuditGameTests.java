package com.createengines.gametest;

import static com.createengines.gametest.TestEngine.PRIMARY;
import static com.createengines.gametest.TestEngine.STARTER_POWER;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.Tuning;
import com.createengines.smoke.SmokeReport;
import com.createengines.smoke.audit.HostileSaves;
import com.createengines.smoke.audit.ServerAudit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The server half of the smoke audit, run with the other GameTests so it gets their exit code and their server-only
 * JVM (which is also the proof that the mod's common code loads on a dedicated server). Where the other GameTests build
 * one situation and ask one question, these look wide: every block and item, every block state, a crowd of engines at
 * once, and every tuning knob at both of its ends. The world closing around a running engine is in {@link SmokeChunkGameTests}.
 *
 * <p>Reports are also written to {@code smoke/gametest-<name>/} in the run folder so the findings survive the log.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SmokeAuditGameTests {

	/** Fails the test with every problem the report holds, and keeps the report on disk. */
	static void conclude(GameTestHelper helper, SmokeReport report) {
		report.markCompleted();
		try {
			report.write(Path.of("smoke", "gametest-" + report.run()));
		} catch (RuntimeException e) {
			CreateEngines.LOGGER.warn("Could not write the {} smoke report: {}", report.run(), e.getMessage());
		}
		CreateEngines.LOGGER.info("SMOKE {} finished: {} checks passed, {} warnings, {} failures", report.run(),
			report.count(SmokeReport.Status.PASS), report.count(SmokeReport.Status.WARN), report.count(SmokeReport.Status.FAIL));
		for (var metric : report.metrics()
			.entrySet())
			CreateEngines.LOGGER.info("SMOKE {} metric {} = {}", report.run(), metric.getKey(), metric.getValue());
		int warned = 0;
		for (var problem : report.problems())
			if (problem.status() == SmokeReport.Status.WARN && warned++ < 15)
				CreateEngines.LOGGER.info("SMOKE {} warning [{}] {} - {}", report.run(), problem.category(), problem.name(),
					problem.detail());
		if (warned > 15)
			CreateEngines.LOGGER.info("SMOKE {} and {} more warnings (see smoke/gametest-{}/report.txt)", report.run(), warned - 15,
				report.run());
		if (!report.passed()) {
			StringBuilder message = new StringBuilder(report.count(SmokeReport.Status.FAIL) + " smoke failures:");
			int shown = 0;
			for (var problem : report.problems())
				if (problem.status() == SmokeReport.Status.FAIL) {
					CreateEngines.LOGGER.error("SMOKE {} FAIL [{}] {} - {}", report.run(), problem.category(), problem.name(),
						problem.detail());
					if (shown++ < 12)
						message.append("\n  [")
							.append(problem.category())
							.append("] ")
							.append(problem.name())
							.append(" - ")
							.append(problem.detail());
				}
			helper.fail(message.toString());
		}
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void everyBlockItemFluidAndDataFileIsComplete(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("content");
		ServerAudit.content(helper.getLevel()
			.getServer(), report);
		conclude(helper, report);
	}

	/** A sweep's own fixed ground: this test's structure moves between runs, and put sweeps onto other tests' engines. */
	private static BlockPos sweepOrigin(GameTestHelper helper, int sweep) {
		return new BlockPos(-6000 - 400 * sweep, helper.absolutePos(BlockPos.ZERO).getY() + 3, -6000);
	}

	/**
	 * Every block in every sampled state, placed, queried, ticked, saved, loaded, given garbage data, asked for its
	 * network packet and broken.
	 */
	@GameTest(template = "empty", timeoutTicks = 400)
	public static void everyBlockSurvivesPlacementTickingSavingAndBreaking(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("lifecycle");
		ServerAudit.lifecycle(helper.getLevel(), sweepOrigin(helper, 0), report);
		conclude(helper, report);
	}

	/** The same sweep with the wear mode on, which adds saved fields, ticking work and goggle state to every part that wears. */
	@GameTest(template = "empty", batch = "smoke-wear-lifecycle", timeoutTicks = 400)
	public static void everyBlockSurvivesPlacementTickingSavingAndBreakingWithTheWearModeOn(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("lifecycle-wear");
		GameTestConfig.wearMode(true);
		try {
			ServerAudit.lifecycle(helper.getLevel(), sweepOrigin(helper, 1), report);
		} finally {
			GameTestConfig.wearMode(false);
		}
		conclude(helper, report);
	}

	/** Every block entity loaded with NaN, infinities and the ends of each number type, then ticked; see {@link ServerAudit#hostileNumbers}. */
	@GameTest(template = "empty", batch = "smoke-hostile", timeoutTicks = 400)
	public static void everyBlockEntitySurvivesBadNumbersInItsSave(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("hostile");
		ServerAudit.hostileNumbers(helper.getLevel(), sweepOrigin(helper, 2), report);
		conclude(helper, report);
	}

	/**
	 * A freshly placed block saves little. A running, wearing engine saves everything it keeps, so each kind is run, every block
	 * entity of it is given the same kind of bad number at once, and it is left to tick as part of the engine. Whatever state it
	 * ends in, its figures, what it tells Create and what it saves must all be finite.
	 */
	@GameTest(template = "empty", batch = "smoke-hostile-engines", timeoutTicks = 8000)
	public static void aRunningEngineSurvivesBadNumbersInEverySaveOfIt(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("hostile-engines");
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(new BlockPos(0, 1, 0));
		String[] kinds = {"diesel", "spark", "rotary"};
		HostileSaves.Poison[] poisons = HostileSaves.Poison.values();
		int perVariant = 700;
		int variants = kinds.length * poisons.length;
		boolean[] done = {false};
		GameTestConfig.wearMode(true);
		EveryTick.run(helper, () -> {
			long t = helper.getTick();
			int index = (int) (t / perVariant);
			int within = (int) (t % perVariant);
			if (index >= variants) {
				if (!done[0]) {
					done[0] = true;
					clearEngine(level, at);
					GameTestConfig.wearMode(false);
					conclude(helper, report);
				}
				return;
			}
			String kind = kinds[index / poisons.length];
			HostileSaves.Poison poison = poisons[index % poisons.length];
			String name = kind + " engine " + poison;
			if (within == 0) {
				clearEngine(level, at);
				switch (kind) {
					case "diesel" -> TestEngine.build(level, at, true);
					case "spark" -> TestEngine.buildSpark(level, at, true);
					default -> TestEngine.buildRotary(level, at, true);
				}
			}
			if (within == 200)
				level.removeBlock(at.offset(STARTER_POWER), false);
			if (within == 500) {
				// Logged first: a throw in a block entity's tick takes the server down, and this line is then the last word on which
				CreateEngines.LOGGER.info("SMOKE hostile-engines: poisoning the {}", name);
				var access = level.registryAccess();
				int poisoned = 0;
				for (BlockPos pos : engineArea(at)) {
					var entity = level.getBlockEntity(pos);
					if (entity == null || !ServerAudit.ours(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos)
						.getBlock())))
						continue;
					poisoned++;
					ServerAudit.guard(report, "hostile", name + " loads at " + pos.subtract(at)
						.toShortString(), () -> entity.loadWithComponents(HostileSaves.poison(entity.saveWithFullMetadata(access), poison),
							access));
				}
				report.check("hostile", name + " had block entities to poison", poisoned > 2, "only " + poisoned);
			}
			if (within == perVariant - 1) {
				var access = level.registryAccess();
				List<String> bad = new ArrayList<>();
				for (BlockPos pos : engineArea(at)) {
					var entity = level.getBlockEntity(pos);
					if (entity == null || !ServerAudit.ours(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos)
						.getBlock())))
						continue;
					for (String value : HostileSaves.notFinite(entity.saveWithFullMetadata(access)))
						bad.add(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos)
							.getBlock())
							.getPath() + " " + value);
				}
				report.check("hostile", name + " saves only finite numbers", bad.isEmpty(), "it saves " + bad);
				EngineSummary summary = summaryAt(level, at);
				if (summary != null)
					report.check("hostile", name + " keeps every figure finite", Float.isFinite(summary.rpm())
						&& Float.isFinite(summary.availableTorque()) && Float.isFinite(summary.loadTorque())
						&& Float.isFinite(summary.fuelPerMinute()) && Float.isFinite(summary.temperature())
						&& Float.isFinite(summary.condition()), summary.toString());
				if (level.getBlockEntity(at.offset(PRIMARY)) instanceof CrankshaftBlockEntity crank)
					report.check("hostile", name + " gives Create finite speed and stress", Float.isFinite(crank.getSpeed())
						&& Float.isFinite(crank.publishedCapacity()) && crank.publishedCapacity() >= 0,
						"speed " + crank.getSpeed() + ", capacity " + crank.publishedCapacity());
			}
		});
	}

	/** Every position an engine from {@link TestEngine} may stand on. */
	private static Iterable<BlockPos> engineArea(BlockPos at) {
		List<BlockPos> area = new ArrayList<>();
		for (int x = 0; x <= 7; x++)
			for (int y = 0; y <= 6; y++)
				for (int z = 0; z <= 6; z++)
					area.add(at.offset(x, y, z));
		return area;
	}

	private static void clearEngine(ServerLevel level, BlockPos at) {
		for (BlockPos pos : engineArea(at))
			level.removeBlock(pos, false);
	}

	// Crowds and long runs

	/** Allocation limit for the whole server thread over a crowd tick, measured at 45 KB on 2026-11-19, so about five times that. */
	private static final double CROWD_KB_PER_TICK_LIMIT = 256;

	/** Bytes the calling thread has allocated so far, or -1 where the JVM cannot say. */
	private static long serverThreadAllocatedBytes() {
		if (java.lang.management.ManagementFactory.getThreadMXBean() instanceof com.sun.management.ThreadMXBean bean
			&& bean.isThreadAllocatedMemorySupported())
			return bean.getThreadAllocatedBytes(Thread.currentThread().threadId());
		return -1;
	}

	private static final int CROWD_COLUMNS = 4;
	private static final int CROWD_ROWS = 4;

	static EngineSummary summaryAt(ServerLevel level, BlockPos origin) {
		return level.getBlockEntity(origin.offset(PRIMARY)) instanceof CrankshaftBlockEntity crank ? crank.summary() : null;
	}

	/**
	 * Sixteen engines at once, half diesel and half spark, started together. Each must catch and keep running, and the
	 * whole crowd must cost the server a believable amount per tick: engines are simulated every tick, so a cost that
	 * creeps up with every feature shows here long before a player's world stutters.
	 */
	@GameTest(template = "empty_large", batch = "smoke-perf", timeoutTicks = 1200)
	public static void aCrowdOfEnginesRunsTogetherWithinABudget(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("crowd");
		ServerLevel level = helper.getLevel();
		List<BlockPos> engines = new ArrayList<>();
		for (int column = 0; column < CROWD_COLUMNS; column++)
			for (int row = 0; row < CROWD_ROWS; row++) {
				BlockPos at = helper.absolutePos(new BlockPos(1 + column * 11, 1, 1 + row * 11));
				if ((column + row) % 2 == 0)
					TestEngine.build(level, at, true);
				else
					TestEngine.buildSpark(level, at, true);
				engines.add(at);
			}
		long[] startedAt = new long[1];
		long[] allocatedAt = {-1};
		helper.runAtTickTime(300, () -> engines.forEach(at -> level.removeBlock(at.offset(STARTER_POWER), false)));
		helper.runAtTickTime(500, () -> {
			startedAt[0] = System.nanoTime();
			allocatedAt[0] = serverThreadAllocatedBytes();
		});
		helper.runAtTickTime(900, () -> {
			double msPerTick = (System.nanoTime() - startedAt[0]) / 400.0 / 1_000_000.0;
			report.metric("crowd of " + engines.size() + " engines, wall time per server tick", msPerTick, "ms");
			long allocated = serverThreadAllocatedBytes();
			if (allocatedAt[0] >= 0 && allocated >= 0) {
				double kbPerTick = (allocated - allocatedAt[0]) / 400.0 / 1024.0;
				report.metric("crowd of " + engines.size() + " engines, server thread allocation per tick", kbPerTick, "KB");
				report.check("perf", "16 engines allocate under " + CROWD_KB_PER_TICK_LIMIT + " KB a tick on the server thread",
					kbPerTick < CROWD_KB_PER_TICK_LIMIT, String.format("%.1f KB per tick for %d engines", kbPerTick, engines.size()));
			} else
				report.skip("perf", "crowd allocation per tick", "this JVM cannot measure per-thread allocation");
			// A fair budget: the GameTest server runs flat out, so this is the real cost with no sleeping in it
			// Measured at about 0.4 ms for sixteen (2026-11-16); the limit is five times that: room for noise, not for a regression
			report.check("perf", "16 engines cost under 2 ms a tick", msPerTick < 2,
				String.format("%.1f ms per tick for %d engines", msPerTick, engines.size()));
			int running = 0;
			for (BlockPos at : engines) {
				EngineSummary summary = summaryAt(level, at);
				String name = "engine at " + helper.relativePos(at)
					.toShortString();
				if (summary == null) {
					report.fail("crowd", name, "has no engine summary (topology never built it)");
					continue;
				}
				if (summary.state() == EngineState.RUNNING)
					running++;
				report.check("crowd", name + " runs", summary.state() == EngineState.RUNNING, "state " + summary.state() + ", " + summary.rpm() + " rpm");
				report.check("crowd", name + " has finite figures", Float.isFinite(summary.rpm()) && Float.isFinite(summary.availableTorque())
					&& Float.isFinite(summary.fuelPerMinute()), summary.toString());
			}
			report.metric("engines running of " + engines.size(), running, "");
			conclude(helper, report);
		});
	}

	/**
	 * Every numeric tuning setting at both ends of its allowed range, and every switch both ways, with an engine running
	 * under each. Nothing may throw, go NaN or run away: settings are edited by players in a text file, where a value
	 * that was never tried is the first one somebody types. In a batch of its own, because the settings are global.
	 */
	// 500 ticks for each variant: two for every setting and four combined ones, 74 in all
	@GameTest(template = "empty", batch = "smoke-tuning", timeoutTicks = 37100)
	public static void everyTuningSettingAtItsExtremesLeavesAnEngineSane(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("tuning");
		ServerLevel level = helper.getLevel();
		List<TuningKnob> knobs = TuningKnob.NUMBERS;
		List<TuningKnob> switches = TuningKnob.SWITCHES;
		// A setting added later must be added to TuningKnob, or this sweep quietly stops being "every setting"
		TreeSet<String> unswept = new TreeSet<>();
		for (var field : Tuning.class.getDeclaredFields())
			if (java.lang.reflect.Modifier.isStatic(field.getModifiers()) && !java.lang.reflect.Modifier.isFinal(field.getModifiers())
				&& !field.isSynthetic())
				unswept.add(field.getName());
		for (List<TuningKnob> group : List.of(knobs, switches))
			for (TuningKnob knob : group)
				unswept.remove(knob.name());
		report.check("tuning", "every Tuning setting is swept", unswept.isEmpty(), "not swept: " + unswept);
		List<Runnable> variants = new ArrayList<>();
		List<String> names = new ArrayList<>();
		for (List<TuningKnob> group : List.of(knobs, switches))
			for (TuningKnob knob : group)
				for (double value : new double[] {knob.min(), knob.max()}) {
					names.add(knob.name() + "=" + value);
					variants.add(() -> {
						Tuning.reset();
						knob.set()
							.accept(value);
					});
				}
		// Combined extremes: everything at its minimum, everything at its maximum, and two seeded mixes, since a setting that is
		// harmless alone can stack with another
		for (int pattern = 0; pattern < 4; pattern++) {
			final int p = pattern;
			names.add("combined pattern " + p);
			variants.add(() -> {
				Tuning.reset();
				java.util.Random mix = new java.util.Random(p);
				for (List<TuningKnob> group : List.of(knobs, switches))
					for (TuningKnob knob : group)
						knob.set().accept(switch (p) {
							case 0 -> knob.min();
							case 1 -> knob.max();
							default -> mix.nextBoolean() ? knob.min() : knob.max();
						});
			});
		}
		BlockPos at = helper.absolutePos(new BlockPos(0, 1, 0));
		int perVariant = 500;
		int[] variant = {-1};
		EveryTick.run(helper, () -> {
			long t = helper.getTick();
			int index = (int) (t / perVariant);
			int within = (int) (t % perVariant);
			if (index >= variants.size()) {
				if (variant[0] != Integer.MAX_VALUE) {
					variant[0] = Integer.MAX_VALUE;
					Tuning.reset();
					conclude(helper, report);
				}
				return;
			}
			// Every tick, not once: a config file saved by an earlier batch is read back a moment later and would undo the setting
			variants.get(index)
				.run();
			if (within == 0) {
				variant[0] = index;
				// A fresh engine for each setting, on the same spot
				for (int x = 0; x <= 7; x++)
					for (int y = 0; y <= 6; y++)
						for (int z = 0; z <= 6; z++)
							level.removeBlock(at.offset(x, y, z), false);
				if (index % 2 == 0)
					TestEngine.build(level, at, true);
				else
					TestEngine.buildSpark(level, at, true);
			}
			if (within == 200)
				level.removeBlock(at.offset(STARTER_POWER), false);
			if (within == perVariant - 1) {
				String name = names.get(index);
				EngineSummary summary = summaryAt(level, at);
				if (summary == null) {
					report.fail("tuning", name, "no engine summary");
					return;
				}
				boolean finite = Float.isFinite(summary.rpm()) && Float.isFinite(summary.availableTorque())
					&& Float.isFinite(summary.loadTorque()) && Float.isFinite(summary.fuelPerMinute())
					&& Float.isFinite(summary.temperature()) && Float.isFinite(summary.condition());
				report.check("tuning", name + " keeps every figure finite", finite, summary.toString());
				report.check("tuning", name + " keeps rpm in a sane range", Math.abs(summary.rpm()) < 20000, "rpm " + summary.rpm());
				if (level.getBlockEntity(at.offset(PRIMARY)) instanceof CrankshaftBlockEntity crank)
					report.check("tuning", name + " gives Create finite speed and stress", Float.isFinite(crank.getSpeed())
						&& Float.isFinite(crank.publishedCapacity()) && crank.publishedCapacity() >= 0,
						"speed " + crank.getSpeed() + ", capacity " + crank.publishedCapacity());
			}
		});
	}


	/**
	 * The settings the tuning sweep above does not reach: the stress scale, the inertias, bearing friction, the scan limits and
	 * the alternator, each at both ends of its range and all of them together, with an engine running under each. The scan
	 * limits at their minimum may stop an engine forming at all, which is fine; everything else must run, with finite figures
	 * and finite speed and stress given to Create. Each value is put back afterwards (they live in the shared config).
	 */
	@GameTest(template = "empty", batch = "smoke-config", timeoutTicks = ConfigSweepBudget.TIMEOUT)
	public static void everyConfigSettingAtItsExtremesLeavesAnEngineSane(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("config");
		ServerLevel level = helper.getLevel();
		List<ConfigKnob> knobs = ConfigKnob.ALL;
		ConfigKnob.checkCoverage(report);
		java.util.Map<ConfigKnob, Number> originals = new java.util.LinkedHashMap<>();
		for (ConfigKnob knob : knobs)
			originals.put(knob, knob.value().get());
		List<Runnable> variants = new ArrayList<>();
		List<String> names = new ArrayList<>();
		List<Boolean> mayLose = new ArrayList<>();
		for (ConfigKnob knob : knobs)
			for (double value : new double[] {knob.min(), knob.max()}) {
				names.add(knob.name() + "=" + value);
				mayLose.add(knob.mayLoseTheEngine() && value == knob.min());
				variants.add(() -> {
					ConfigKnob.restore(originals);
					knob.set(value);
				});
			}
		for (int pattern = 0; pattern < 3; pattern++) {
			final int p = pattern;
			names.add("combined pattern " + p);
			mayLose.add(true);
			variants.add(() -> {
				ConfigKnob.restore(originals);
				java.util.Random mix = new java.util.Random(p);
				for (ConfigKnob knob : knobs)
					knob.set(switch (p) {
						case 0 -> knob.min();
						case 1 -> knob.max();
						default -> mix.nextBoolean() ? knob.min() : knob.max();
					});
			});
		}
		// A switch rather than a number, swept on: engines breathing the dirtiest air there is, from a stand-in for the pollution mod
		names.add("pollutedIntake on in the dirtiest air");
		mayLose.add(false);
		variants.add(() -> {
			ConfigKnob.restore(originals);
			com.createengines.config.CEConfig.POLLUTED_INTAKE.set(true);
			com.createengines.compat.pollution.PollutionCompat.standInForTests(opening -> Long.MAX_VALUE);
		});
		Runnable cleanAir = () -> {
			com.createengines.config.CEConfig.POLLUTED_INTAKE.set(false);
			com.createengines.compat.pollution.PollutionCompat.standInForTests(null);
		};
		BlockPos at = helper.absolutePos(new BlockPos(0, 1, 0));
		int perVariant = ConfigSweepBudget.ticksPerVariant(variants.size());
		boolean[] done = {false};
		EveryTick.run(helper, () -> {
			long t = helper.getTick();
			int index = (int) (t / perVariant);
			int within = (int) (t % perVariant);
			if (index >= variants.size()) {
				if (!done[0]) {
					done[0] = true;
					ConfigKnob.restore(originals);
					cleanAir.run();
					conclude(helper, report);
				}
				return;
			}
			if (within == 0) {
				cleanAir.run();
				variants.get(index).run();
				for (int x = 0; x <= 7; x++)
					for (int y = 0; y <= 6; y++)
						for (int z = 0; z <= 6; z++)
							level.removeBlock(at.offset(x, y, z), false);
				if (index % 2 == 0)
					TestEngine.build(level, at, true);
				else
					TestEngine.buildSpark(level, at, true);
			}
			if (within == 200)
				level.removeBlock(at.offset(STARTER_POWER), false);
			if (within == perVariant - 1) {
				String name = names.get(index);
				EngineSummary summary = summaryAt(level, at);
				if (summary == null) {
					if (mayLose.get(index))
						report.pass("config", name + " (no engine formed, allowed at a scan limit's minimum)");
					else
						report.fail("config", name, "no engine summary");
					return;
				}
				boolean finite = Float.isFinite(summary.rpm()) && Float.isFinite(summary.availableTorque())
					&& Float.isFinite(summary.loadTorque()) && Float.isFinite(summary.fuelPerMinute())
					&& Float.isFinite(summary.temperature()) && Float.isFinite(summary.condition());
				report.check("config", name + " keeps every figure finite", finite, summary.toString());
				report.check("config", name + " keeps rpm in a sane range", Math.abs(summary.rpm()) < 20000, "rpm " + summary.rpm());
				if (level.getBlockEntity(at.offset(PRIMARY)) instanceof CrankshaftBlockEntity crank)
					report.check("config", name + " gives Create finite speed and stress", Float.isFinite(crank.getSpeed())
						&& Float.isFinite(crank.publishedCapacity()) && crank.publishedCapacity() >= 0,
						"speed " + crank.getSpeed() + ", capacity " + crank.publishedCapacity());
			}
		});
	}
}
