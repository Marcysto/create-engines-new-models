package com.createengines.gametest;

import static com.createengines.gametest.SmokeAuditGameTests.conclude;
import static com.createengines.gametest.SmokeAuditGameTests.summaryAt;
import static com.createengines.gametest.TestEngine.PRIMARY;
import static com.createengines.gametest.TestEngine.STARTER_POWER;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.smoke.SmokeReport;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The smoke audit's engines in chunks that unload and load again around them, part of {@link SmokeAuditGameTests}. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SmokeChunkGameTests {

	/**
	 * A running engine whose chunk is unloaded and loaded again, which is what happens when a player walks away from a
	 * base and back. Its blocks must come back, the engine must be rebuilt by the topology scan, and it must not be left
	 * wedged. The chunk is far from the player-free test area so it really unloads.
	 */
	@GameTest(template = "empty", batch = "smoke-chunks", timeoutTicks = 2400)
	public static void aDieselEngineSurvivesItsChunkUnloadingAndLoadingAgain(GameTestHelper helper) {
		chunkRoundTrip(helper, "diesel", 400, false);
	}

	/** The same walk away and back for a spark engine, whose battery and alternator are more state to lose. */
	@GameTest(template = "empty", batch = "smoke-chunks", timeoutTicks = 2400)
	public static void aSparkEngineSurvivesItsChunkUnloadingAndLoadingAgain(GameTestHelper helper) {
		chunkRoundTrip(helper, "spark", 420, true);
	}

	/** And for a spark engine with a supercharger on its head, turned by its own motor: more blocks, more state, more to forget. */
	@GameTest(template = "empty", batch = "smoke-chunks", timeoutTicks = 2400)
	public static void aSuperchargedEngineSurvivesItsChunkUnloadingAndLoadingAgain(GameTestHelper helper) {
		chunkRoundTrip(helper, "blower", 440, true);
	}

	/** A supercharger on the head of {@link TestEngine#buildSpark}'s engine, turned by a creative motor beneath it. */
	private static void addBlower(ServerLevel level, BlockPos origin) {
		BlockPos head = origin.offset(TestEngine.HEAD);
		BlockPos blower = head.east();
		level.setBlock(origin.offset(TestEngine.AIR_INTAKE), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
		level.setBlock(blower.east(), com.createengines.registry.CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(com.createengines.content.airflow.PortOpeningBlock.FACING, net.minecraft.core.Direction.EAST), 3);
		level.setBlock(blower, com.createengines.registry.CEBlocks.SUPERCHARGER.getDefaultState()
			.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS, net.minecraft.core.Direction.Axis.Y), 3);
		level.setBlock(blower.below(), com.simibubi.create.AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(com.simibubi.create.content.kinetics.motor.CreativeMotorBlock.FACING, net.minecraft.core.Direction.UP), 3);
		if (level.getBlockEntity(blower.below()) instanceof com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity motor)
			motor.generatedSpeed.setValue(128);
		if (level.getBlockEntity(blower) instanceof com.createengines.content.supercharger.SuperchargerBlockEntity charger)
			charger.limit.setValue(com.createengines.content.supercharger.SuperchargerBlockEntity.MAX_LIMIT);
		if (level.getBlockEntity(head) instanceof com.createengines.content.head.CylinderHeadBlockEntity cylinderHead)
			cylinderHead.metering.setValue(com.createengines.content.head.CylinderHeadBlockEntity.MAX_METERING);
	}

	/**
	 * The supercharged engine placed across a chunk border, as most player builds are: half its blocks in one chunk and
	 * half in the next, which load and unload separately.
	 */
	@GameTest(template = "empty", batch = "smoke-chunks", timeoutTicks = 2400)
	public static void anEngineAcrossAChunkBorderSurvivesItsChunksUnloadingAndLoadingAgain(GameTestHelper helper) {
		chunkRoundTrip(helper, "blower-border", 460, true);
	}

	/**
	 * A chunk can stay loaded without ticking, which is how the edge of a player's simulation distance behaves: blocks are
	 * there, nothing runs. An engine caught in that and then ticked again must carry on, not wake up dead.
	 * <p>
	 * The chunk is far away, so it ticks only once other threads have loaded it: each of the engine's stages is counted from
	 * when its chunk ticks, never from a fixed tick. The timeout covers the engine's 1200 ticks and two waits of 600.
	 */
	@GameTest(template = "empty", batch = "smoke-chunks", timeoutTicks = 2500)
	public static void anEngineInAChunkThatStopsTickingRunsAgainWhenItTicksAgain(GameTestHelper helper) {
		SmokeReport report = new SmokeReport("chunks-limbo");
		ServerLevel level = helper.getLevel();
		int chunkX = 560, chunkZ = 560;
		BlockPos at = new BlockPos(chunkX * 16 + 4, helper.absolutePos(BlockPos.ZERO)
			.getY(), chunkZ * 16 + 4);
		net.minecraft.world.level.ChunkPos chunk = new net.minecraft.world.level.ChunkPos(chunkX, chunkZ);
		// A ticket that keeps the chunk loaded at the lowest level, where nothing ticks, and never expires on its own
		net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> limbo = net.minecraft.server.level.TicketType
			.create("smoke_limbo", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong), 0);
		level.setChunkForced(chunkX, chunkZ, true);
		TestEngine.build(level, at, true);
		int[] stage = {0};
		long[] since = {0};
		EveryTick.run(helper, () -> {
			long elapsed = helper.getTick() - since[0];
			int was = stage[0];
			switch (was) {
				// Waits on other threads, held to the normal tick rate
				case 0, 3 -> {
					NormalPace.hold(level);
					if (LoadedEdgeGameTests.ticking(level, at))
						stage[0] = was + 1;
					else if (elapsed > 600) {
						report.fail("chunks", was == 0 ? "the engine's chunk ticks" : "the engine's chunk ticks again",
							"not ticking 600 ticks after being forced");
						stage[0] = 9;
						conclude(helper, report);
					}
				}
				case 1 -> {
					if (elapsed == 300)
						level.removeBlock(at.offset(STARTER_POWER), false);
					else if (elapsed == 700) {
						EngineSummary before = summaryAt(level, at);
						report.check("chunks", "the engine runs before its chunk stops ticking",
							before != null && before.state() == EngineState.RUNNING, "state " + (before == null ? "none" : before.state()));
						level.getChunkSource()
							.addRegionTicket(limbo, chunk, 0, chunk);
						level.setChunkForced(chunkX, chunkZ, false);
						stage[0] = 2;
					}
				}
				case 2 -> {
					if (elapsed == 200) {
						report.check("chunks", "the chunk is loaded but not ticking", level.hasChunk(chunkX, chunkZ)
							&& !level.getChunkSource()
								.isPositionTicking(chunk.toLong()),
							"loaded " + level.hasChunk(chunkX, chunkZ) + ", ticking " + level.getChunkSource()
								.isPositionTicking(chunk.toLong()));
						level.setChunkForced(chunkX, chunkZ, true);
						level.getChunkSource()
							.removeRegionTicket(limbo, chunk, 0, chunk);
						stage[0] = 3;
					}
				}
				case 4 -> {
					if (elapsed == 300) {
						EngineSummary after = summaryAt(level, at);
						report.check("chunks", "the engine runs again once its chunk ticks again",
							after != null && after.state() == EngineState.RUNNING,
							after == null ? "no engine" : "state " + after.state() + ", " + after.rpm() + " rpm");
						stage[0] = 9;
						conclude(helper, report);
					}
				}
				default -> {
				}
			}
			if (stage[0] != was)
				since[0] = helper.getTick();
		});
	}

	/**
	 * As a player walks back: the engine's chunks load one at a time, a moment apart, rather than together. The
	 * engine must find its other half once it arrives.
	 */
	@GameTest(template = "empty", batch = "smoke-chunks", timeoutTicks = 2400)
	public static void anEngineWhoseChunksLoadOneAfterAnotherStillRuns(GameTestHelper helper) {
		chunkRoundTrip(helper, "diesel-border-staggered", 500, false);
	}

	/** The same, for the supercharged spark engine that showed the problem in the client audit. */
	@GameTest(template = "empty", batch = "smoke-chunks", timeoutTicks = 2400)
	public static void aSuperchargedEngineWhoseChunksLoadOneAfterAnotherStillRuns(GameTestHelper helper) {
		chunkRoundTrip(helper, "blower-border-staggered", 520, true);
	}

	/** The same, for a plain diesel engine, to tell a supercharger's problem from a border's. */
	@GameTest(template = "empty", batch = "smoke-chunks", timeoutTicks = 2400)
	public static void aDieselEngineAcrossAChunkBorderSurvivesItsChunksUnloadingAndLoadingAgain(GameTestHelper helper) {
		chunkRoundTrip(helper, "diesel-border", 480, false);
	}

	private static void force(ServerLevel level, int chunkX, int chunkZ, int span, boolean forced) {
		for (int i = 0; i < span; i++)
			level.setChunkForced(chunkX + i, chunkZ, forced);
	}

	private static boolean anyLoaded(ServerLevel level, int chunkX, int chunkZ, int span) {
		for (int i = 0; i < span; i++)
			if (level.hasChunk(chunkX + i, chunkZ))
				return true;
		return false;
	}

	/**
	 * Whether every chunk of the engine ticks its block entities again. Being back in memory is not enough: until its
	 * neighbours are loaded and its entities read, both on other threads, a chunk holds the crank but does not tick it.
	 */
	private static boolean allTicking(ServerLevel level, BlockPos at, int span) {
		for (int i = 0; i < span; i++)
			if (!LoadedEdgeGameTests.ticking(level, at.offset(i * 16, 0, 0)))
				return false;
		return true;
	}

	private static void chunkRoundTrip(GameTestHelper helper, String kind, int chunkCoordinate, boolean spark) {
		SmokeReport report = new SmokeReport("chunks-" + kind);
		ServerLevel level = helper.getLevel();
		int chunkX = chunkCoordinate, chunkZ = chunkCoordinate;
		int span = kind.contains("border") ? 2 : 1;
		BlockPos at = new BlockPos(chunkX * 16 + (span == 2 ? 12 : 4), helper.absolutePos(BlockPos.ZERO)
			.getY(), chunkZ * 16 + 4);
		force(level, chunkX, chunkZ, span, true);
		if (spark)
			TestEngine.buildSpark(level, at, true);
		else
			TestEngine.build(level, at, true);
		if (kind.startsWith("blower"))
			addBlower(level, at);
		helper.runAtTickTime(300, () -> level.removeBlock(at.offset(STARTER_POWER), false));
		int[] stage = {0};
		long[] stageStart = {0};
		helper.runAtTickTime(700, () -> {
			EngineSummary before = summaryAt(level, at);
			if (before == null || before.state() != EngineState.RUNNING) {
				report.skip("chunks", "engine unload test", "the engine was not running before the unload: " + before);
				conclude(helper, report);
				return;
			}
			force(level, chunkX, chunkZ, span, false);
			stage[0] = 1;
			stageStart[0] = helper.getTick();
		});
		EveryTick.run(helper, () -> {
			long elapsed = helper.getTick() - stageStart[0];
			// Unloading and loading wait on other threads; only the engine's own 200 ticks after it is back run unheld
			if (stage[0] == 1 || stage[0] == 2 || stage[0] == 4)
				NormalPace.hold(level);
			switch (stage[0]) {
				case 1 -> {
					if (!anyLoaded(level, chunkX, chunkZ, span)) {
						report.pass("chunks", "the chunk unloaded");
						// A player walking back loads the chunks of a build one after another, not in the same tick
						if (kind.contains("staggered")) {
							force(level, chunkX, chunkZ, 1, true);
							stage[0] = 4;
						} else {
							force(level, chunkX, chunkZ, span, true);
							stage[0] = 2;
						}
						stageStart[0] = helper.getTick();
					} else if (elapsed > 600) {
						report.skip("chunks", "engine unload test", "the chunk would not unload in 600 ticks, so nothing was tested");
						stage[0] = 9;
						conclude(helper, report);
					}
				}
				case 4 -> {
					// The first chunk has had its moment alone; now the rest arrive
					if (elapsed >= 60) {
						force(level, chunkX, chunkZ, span, true);
						stage[0] = 2;
						stageStart[0] = helper.getTick();
					}
				}
				case 2 -> {
					// The engine's clock starts when its chunks tick it again, not when they are back in memory
					if (allTicking(level, at, span)) {
						stage[0] = 3;
						stageStart[0] = helper.getTick();
					} else if (elapsed > 600) {
						report.fail("chunks", "the chunk loaded again", "still not ticking 600 ticks after being forced");
						stage[0] = 9;
						conclude(helper, report);
					}
				}
				case 3 -> {
					// Give the topology scan a moment to find the engine again, then see what state it is in
					if (elapsed == 200) {
						report.check("chunks", "the crankshaft came back", level.getBlockEntity(at.offset(PRIMARY)) instanceof CrankshaftBlockEntity,
							"no crankshaft block entity after the reload");
						EngineSummary after = summaryAt(level, at);
						report.check("chunks", "the engine was rebuilt after the reload", after != null, "no engine summary 200 ticks after loading");
						if (after != null)
							report.expect("chunks", "the engine keeps running through the reload", after.state() == EngineState.RUNNING,
								"state " + after.state() + ", " + after.rpm() + " rpm (it may be restarting from cold: decide whether that is intended)");
						stage[0] = 9;
						conclude(helper, report);
					}
				}
				default -> {
				}
			}
		});
	}
}
