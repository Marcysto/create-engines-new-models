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

	/**
	 * Every block in every sampled state, placed, queried, ticked, saved, loaded, given garbage data, asked for its
	 * network packet and broken. The area is far from the test structures so nothing here disturbs them.
	 */
	@GameTest(template = "empty", timeoutTicks = 400)
	public static void everyBlockSurvivesPlacementTickingSavingAndBreaking(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("lifecycle");
		BlockPos origin = helper.absolutePos(BlockPos.ZERO)
			.offset(6000, 3, 6000);
		ServerAudit.lifecycle(helper.getLevel(), origin, report);
		conclude(helper, report);
	}

	/** The same sweep with the wear mode on, which adds saved fields, ticking work and goggle state to every part that wears. */
	@GameTest(template = "empty", batch = "smoke-wear-lifecycle", timeoutTicks = 400)
	public static void everyBlockSurvivesPlacementTickingSavingAndBreakingWithTheWearModeOn(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("lifecycle-wear");
		BlockPos origin = helper.absolutePos(BlockPos.ZERO)
			.offset(6400, 3, 6000);
		GameTestConfig.wearMode(true);
		try {
			ServerAudit.lifecycle(helper.getLevel(), origin, report);
		} finally {
			GameTestConfig.wearMode(false);
		}
		conclude(helper, report);
	}

	/** Every block entity loaded with NaN, infinities and the ends of each number type, then ticked; see {@link ServerAudit#hostileNumbers}. */
	@GameTest(template = "empty", batch = "smoke-hostile", timeoutTicks = 400)
	public static void everyBlockEntitySurvivesBadNumbersInItsSave(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("hostile");
		BlockPos origin = helper.absolutePos(BlockPos.ZERO)
			.offset(6800, 3, 6000);
		ServerAudit.hostileNumbers(helper.getLevel(), origin, report);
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

	/** One tuning knob and the value to give it, for the sweep below. */
	private record Knob(String name, java.util.function.Consumer<Double> set, double min, double max) {
	}

	/**
	 * Every numeric tuning setting at both ends of its allowed range, and every switch both ways, with an engine running
	 * under each. Nothing may throw, go NaN or run away: settings are edited by players in a text file, where a value
	 * that was never tried is the first one somebody types. In a batch of its own, because the settings are global.
	 */
	// 500 ticks for each variant: two for every setting and four combined ones, 66 in all
	@GameTest(template = "empty", batch = "smoke-tuning", timeoutTicks = 33100)
	public static void everyTuningSettingAtItsExtremesLeavesAnEngineSane(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("tuning");
		ServerLevel level = helper.getLevel();
		List<Knob> knobs = List.of(new Knob("precisionBonus", v -> Tuning.precisionBonus = v, 0, 2),
			new Knob("boostStrength", v -> Tuning.boostStrength = v, 0, 2),
			new Knob("rotaryPower", v -> Tuning.rotaryPower = v, 0.25, 2),
			new Knob("fuelConsumption", v -> Tuning.fuelConsumption = v, 0.05, 20),
			new Knob("torsionalFlex", v -> Tuning.torsionalFlex = v, 0, 2),
			new Knob("wearRate", v -> Tuning.wearRate = v, 0, 10),
			new Knob("revResponse", v -> Tuning.revResponse = v, 0.5, 4),
			new Knob("coolingBonus", v -> Tuning.coolingBonus = v, 0, 3),
			new Knob("overheatPenalty", v -> Tuning.overheatPenalty = v, 0, 1),
			new Knob("heatPerFuel", v -> Tuning.heatPerFuel = v, 0, 10),
			new Knob("heatRecovery", v -> Tuning.heatRecovery = v, 0.1, 10),
			new Knob("altitudeStart", v -> Tuning.altitudeStart = v, -64, 100000),
			new Knob("altitudeScale", v -> Tuning.altitudeScale = v, 1, 100000),
			new Knob("altitudeFloor", v -> Tuning.altitudeFloor = v, 0.01, 1));
		List<Knob> switches = List.of(new Knob("forcedInduction", v -> Tuning.forcedInduction = v > 0, 0, 1),
			new Knob("sparkFouling", v -> Tuning.sparkFouling = v > 0, 0, 1),
			new Knob("oilDilution", v -> Tuning.oilDilution = v > 0, 0, 1),
			new Knob("oilAgeing", v -> Tuning.oilAgeing = v > 0, 0, 1),
			new Knob("engineTemperature", v -> Tuning.engineTemperature = v > 0, 0, 1),
			new Knob("batteryCold", v -> Tuning.batteryCold = v > 0, 0, 1),
			new Knob("crankingDraw", v -> Tuning.crankingDraw = v > 0, 0, 1),
			new Knob("pilotInjection", v -> Tuning.pilotInjection = v > 0, 0, 1),
			new Knob("rotaryEngines", v -> Tuning.rotaryEngines = v > 0, 0, 1),
			new Knob("heatRecoveryEnabled", v -> Tuning.heatRecoveryEnabled = v > 0, 0, 1),
			new Knob("altitudeThinning", v -> Tuning.altitudeThinning = v > 0, 0, 1),
			new Knob("sableAirPressure", v -> Tuning.sableAirPressure = v > 0, 0, 1),
			new Knob("biomeIntakeAir", v -> Tuning.biomeIntakeAir = v > 0, 0, 1),
			new Knob("fuelFire", v -> Tuning.fuelFire = v > 0, 0, 1),
			new Knob("fuelFireByVolatility", v -> Tuning.fuelFireByVolatility = v > 0, 0, 1),
			new Knob("meterAllHeads", v -> Tuning.meterAllHeads = v > 0, 0, 1),
			new Knob("wearMode", v -> Tuning.wearMode = v > 0, 0, 1));
		// A setting added later must be added above, or this sweep quietly stops being "every setting"
		TreeSet<String> unswept = new TreeSet<>();
		for (var field : Tuning.class.getDeclaredFields())
			if (java.lang.reflect.Modifier.isStatic(field.getModifiers()) && !java.lang.reflect.Modifier.isFinal(field.getModifiers())
				&& !field.isSynthetic())
				unswept.add(field.getName());
		for (List<Knob> group : List.of(knobs, switches))
			for (Knob knob : group)
				unswept.remove(knob.name());
		report.check("tuning", "every Tuning setting is swept", unswept.isEmpty(), "not swept: " + unswept);
		List<Runnable> variants = new ArrayList<>();
		List<String> names = new ArrayList<>();
		for (List<Knob> group : List.of(knobs, switches))
			for (Knob knob : group)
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
				for (List<Knob> group : List.of(knobs, switches))
					for (Knob knob : group)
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

	/** One config setting that is not a {@code Tuning} field, with its range and whether an engine may fail to form at its minimum. */
	private record ConfigKnob(String name, net.neoforged.neoforge.common.ModConfigSpec.ConfigValue<? extends Number> value, double min,
							  double max, boolean mayLoseTheEngine) {
	}

	/**
	 * The settings the tuning sweep above does not reach: the stress scale, the inertias, bearing friction, the scan limits and
	 * the alternator, each at both ends of its range and all of them together, with an engine running under each. The scan
	 * limits at their minimum may stop an engine forming at all, which is fine; everything else must run, with finite figures
	 * and finite speed and stress given to Create. Each value is put back afterwards (they live in the shared config).
	 */
	@GameTest(template = "empty", batch = "smoke-config", timeoutTicks = 28000)
	public static void everyConfigSettingAtItsExtremesLeavesAnEngineSane(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("config");
		ServerLevel level = helper.getLevel();
		List<ConfigKnob> knobs = List.of(
			new ConfigKnob("stressPerTorque", com.createengines.config.CEConfig.STRESS_PER_TORQUE, 1, 10000, false),
			new ConfigKnob("journalInertia", com.createengines.config.CEConfig.JOURNAL_INERTIA, 0, 100, false),
			new ConfigKnob("throwInertia", com.createengines.config.CEConfig.THROW_INERTIA, 0, 100, false),
			new ConfigKnob("flywheelInertia", com.createengines.config.CEConfig.FLYWHEEL_INERTIA, 0, 100, false),
			new ConfigKnob("castFlywheelInertia", com.createengines.config.CEConfig.CAST_FLYWHEEL_INERTIA, 0, 100, false),
			new ConfigKnob("dualMassPrimaryInertia", com.createengines.config.CEConfig.DUAL_MASS_PRIMARY_INERTIA, 0, 100, false),
			new ConfigKnob("dualMassSecondaryInertia", com.createengines.config.CEConfig.DUAL_MASS_SECONDARY_INERTIA, 0, 100, false),
			new ConfigKnob("dualMassResonance", com.createengines.config.CEConfig.DUAL_MASS_RESONANCE, 1, 100000, false),
			new ConfigKnob("bearingFriction", com.createengines.config.CEConfig.BEARING_FRICTION, 0, 10, false),
			new ConfigKnob("maxCrankSegments", com.createengines.config.CEConfig.MAX_CRANK_SEGMENTS, 1, 1024, true),
			new ConfigKnob("maxManifoldBlocks", com.createengines.config.CEConfig.MAX_MANIFOLD_BLOCKS, 1, 4096, true),
			new ConfigKnob("maxCoupledLines", com.createengines.config.CEConfig.MAX_COUPLED_LINES, 1, 64, true),
			new ConfigKnob("maxCouplingWalk", com.createengines.config.CEConfig.MAX_COUPLING_WALK, 1, 8192, true),
			new ConfigKnob("maxBankBatteries", com.createengines.config.CEConfig.MAX_BANK_BATTERIES, 1, 32768, false),

			new ConfigKnob("throttleIdleMin", com.createengines.config.CEConfig.THROTTLE_IDLE_MIN, 5, 100, false),
			new ConfigKnob("throttleIdleMax", com.createengines.config.CEConfig.THROTTLE_IDLE_MAX, 5, 100, false),
			new ConfigKnob("throttleWideMin", com.createengines.config.CEConfig.THROTTLE_WIDE_MIN, 5, 100, false),
			new ConfigKnob("throttleWideMax", com.createengines.config.CEConfig.THROTTLE_WIDE_MAX, 100, 150, false),
			new ConfigKnob("alternatorEnergy", com.createengines.config.CEConfig.ALTERNATOR_ENERGY, 0, 100, false),
			new ConfigKnob("rpmScale", com.createengines.config.CEConfig.RPM_SCALE, 0.25, 8, false),
			new ConfigKnob("wearRate", com.createengines.config.CEConfig.WEAR_RATE, 0, 10, false),
			new ConfigKnob("pollutionRate", com.createengines.config.CEConfig.POLLUTION_RATE, 0, 10, false),
			new ConfigKnob("carbonRate", com.createengines.config.CEConfig.CARBON_RATE, 0, 10, false),
			new ConfigKnob("sulfurRate", com.createengines.config.CEConfig.SULFUR_RATE, 0, 10, false),
			new ConfigKnob("pollutionAreaCap", com.createengines.config.CEConfig.POLLUTION_AREA_CAP, 0, 100000, false),
			new ConfigKnob("pollutionEngineCeiling", com.createengines.config.CEConfig.POLLUTION_ENGINE_CEILING, 0, 100000, false));
		configCoverage(report, knobs);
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
					restore(originals);
					setValue(knob, value);
				});
			}
		for (int pattern = 0; pattern < 3; pattern++) {
			final int p = pattern;
			names.add("combined pattern " + p);
			mayLose.add(true);
			variants.add(() -> {
				restore(originals);
				java.util.Random mix = new java.util.Random(p);
				for (ConfigKnob knob : knobs)
					setValue(knob, switch (p) {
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
			restore(originals);
			com.createengines.config.CEConfig.POLLUTED_INTAKE.set(true);
			com.createengines.compat.pollution.PollutionCompat.standInForTests(opening -> Long.MAX_VALUE);
		});
		Runnable cleanAir = () -> {
			com.createengines.config.CEConfig.POLLUTED_INTAKE.set(false);
			com.createengines.compat.pollution.PollutionCompat.standInForTests(null);
		};
		BlockPos at = helper.absolutePos(new BlockPos(0, 1, 0));
		int perVariant = 500;
		boolean[] done = {false};
		EveryTick.run(helper, () -> {
			long t = helper.getTick();
			int index = (int) (t / perVariant);
			int within = (int) (t % perVariant);
			if (index >= variants.size()) {
				if (!done[0]) {
					done[0] = true;
					restore(originals);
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

	/**
	 * Every setting in the config file is swept: here, or by the tuning sweep because {@code CEConfig.applyTuning} copies it to
	 * {@link Tuning} (which checks its own fields are all swept). A new setting that is in neither fails by its path.
	 */
	private static void configCoverage(SmokeReport report, List<ConfigKnob> knobs) {
		var config = com.createengines.config.CEConfig.class;
		java.util.Set<Object> covered = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
		for (ConfigKnob knob : knobs)
			covered.add(knob.value());
		// Not a number, so no knob: the sweep gives it a variant of its own
		covered.add(com.createengines.config.CEConfig.POLLUTED_INTAKE);
		TreeSet<String> tuningNames = new TreeSet<>();
		for (var field : Tuning.class.getDeclaredFields())
			tuningNames.add(field.getName()
				.toLowerCase(java.util.Locale.ROOT));
		// The finer settings have a sweep of their own, BalanceSweepGameTests, over every Balance field
		for (var field : com.createengines.engine.sim.Balance.class.getDeclaredFields())
			tuningNames.add(field.getName()
				.toLowerCase(java.util.Locale.ROOT));
		TreeSet<String> missed = new TreeSet<>();
		for (var entry : com.createengines.config.CEConfig.values()
			.entrySet()) {
			String path = entry.getKey();
			String key = path.substring(path.lastIndexOf('.') + 1)
				.toLowerCase(java.util.Locale.ROOT);
			// Two keys are not spelled like their field: the output scale and the switch of heat recovery
			boolean tuned = tuningNames.contains(key) || path.equals("heat.heatRecoveryOutput");
			// The pollution switch only gates another mod's gas, which the rates swept here at 0 cover
			if (!covered.contains(entry.getValue()) && !tuned && !path.equals("exhaust.pollution"))
				missed.add(path);
		}
		report.check("config", "every setting of " + config.getSimpleName() + " is swept", missed.isEmpty(), "not swept: " + missed);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void setValue(ConfigKnob knob, double value) {
		var config = (net.neoforged.neoforge.common.ModConfigSpec.ConfigValue) knob.value();
		if (knob.value() instanceof net.neoforged.neoforge.common.ModConfigSpec.IntValue)
			config.set((int) Math.round(value));
		else
			config.set(value);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void restore(java.util.Map<ConfigKnob, Number> originals) {
		for (var entry : originals.entrySet())
			((net.neoforged.neoforge.common.ModConfigSpec.ConfigValue) entry.getKey().value()).set(entry.getValue());
	}
}
