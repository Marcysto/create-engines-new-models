package com.createengines.gametest;

import org.jetbrains.annotations.Nullable;

import com.createengines.CreateEngines;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineController;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.Signals;
import com.createengines.engine.topology.EngineTopology;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Engines at the edge of the loaded world: what they read there, what they keep, and what is saved of them. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class LoadedEdgeGameTests {

	/**
	 * A part's redstone is read while only its engine's crank is sure to be ticking, so the part may stand against a chunk that is
	 * not loaded. A solid block one step in from the edge counts as well: it passes on the signal of the block past it.
	 */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void readingRedstoneAtTheEdgeLoadsNoChunk(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int cx = 61000, cz = 61000;
		level.getChunk(cx, cz);
		int[][] beside = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
		for (int[] n : beside)
			if (level.getChunkSource()
				.getChunkNow(cx + n[0], cz + n[1]) != null)
				helper.fail("the chunks beside the test's are already loaded, so it cannot judge");
		for (int x : new int[] {0, 1, 14, 15})
			for (int z : new int[] {0, 1, 14, 15}) {
				BlockPos part = new BlockPos(cx * 16 + x, 80, cz * 16 + z);
				for (net.minecraft.core.Direction side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
					BlockPos solid = part.relative(side);
					if (solid.getX() >> 4 == cx && solid.getZ() >> 4 == cz)
						putQuietly(level.getChunkAt(solid), solid, Blocks.STONE.defaultBlockState());
				}
				for (int[] n : beside)
					helper.assertTrue(level.getChunkSource()
						.getChunkNow(cx + n[0], cz + n[1]) == null,
						"setting up the part at " + x + "," + z + " loaded the chunk at offset " + n[0] + "," + n[1]);
				Signals.bestNeighbour(level, part);
				Signals.hasNeighbour(level, part);
				Signals.bestNeighbourIgnoring(level, part, state -> false);
				for (int[] n : beside)
					helper.assertTrue(level.getChunkSource()
						.getChunkNow(cx + n[0], cz + n[1]) == null,
						"reading the redstone at " + x + "," + z + " loaded the chunk at offset " + n[0] + "," + n[1]);
			}
		helper.succeed();
	}

	/**
	 * Writes a block into its chunk's section and tells nobody. {@code LevelChunk.setBlockState} is hooked by physics mods
	 * (Sable), which read the blocks around the change and so load the chunk beside it before anything has been read here.
	 */
	private static void putQuietly(LevelChunk chunk, BlockPos pos, BlockState state) {
		chunk.getSection(chunk.getSectionIndex(pos.getY()))
			.setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, state);
	}

	/** With every chunk loaded a signal is read across a chunk's edge as it always was. */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void redstoneIsStillReadAcrossAChunkEdge(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int cx = 61100, cz = 61100;
		for (int dx = -1; dx <= 2; dx++)
			for (int dz = -1; dz <= 1; dz++)
				level.getChunk(cx + dx, cz + dz);
		BlockPos part = new BlockPos(cx * 16 + 15, 80, cz * 16 + 8);
		level.getChunkAt(part.east())
			.setBlockState(part.east(), Blocks.REDSTONE_BLOCK.defaultBlockState(), false);
		helper.assertTrue(Signals.bestNeighbour(level, part) == 15 && Signals.hasNeighbour(level, part),
			"a redstone block in the next chunk powers the part: " + Signals.bestNeighbour(level, part));
		helper.succeed();
	}

	/** Charge moves a little many times a tick, so it marks nothing as it does; the chunk still has to be told it has charge to save. */
	@GameTest(template = "empty", timeoutTicks = TICKING_WITHIN + 400)
	public static void aBatteryThatIsDrawnOnMarksItsChunkToBeSaved(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int cx = 61200, cz = 61200;
		BlockPos at = new BlockPos(cx * 16 + 8, 80, cz * 16 + 8);
		level.setChunkForced(cx, cz, true);
		level.getChunk(cx, cz);
		level.setBlock(at, CEBlocks.BATTERY.getDefaultState(), 3);
		((BatteryBlockEntity) level.getBlockEntity(at)).charge(100);
		long[] from = {-1};
		EveryTick.run(helper, () -> {
			if (from[0] < 0) {
				NormalPace.hold(level);
				if (ticking(level, at))
					from[0] = helper.getTick();
				else if (helper.getTick() > TICKING_WITHIN)
					helper.fail("the battery's chunk never ticked, so the test cannot judge");
				return;
			}
			long elapsed = helper.getTick() - from[0];
			if (elapsed == 100) {
				LevelChunk chunk = level.getChunkAt(at);
				chunk.setUnsaved(false);
				// Far less than a lamp of the strip is worth, so the block itself does not change
				((BatteryBlockEntity) level.getBlockEntity(at)).draw(0.5f);
				helper.assertTrue(!chunk.isUnsaved(), "a draw marks nothing on its own, or this proves nothing");
			} else if (elapsed == 115) {
				boolean unsaved = level.getChunkAt(at)
					.isUnsaved();
				level.setChunkForced(cx, cz, false);
				helper.assertTrue(unsaved, "the chunk of a battery whose charge has moved should be waiting to be saved");
				helper.succeed();
			}
		});
	}

	/**
	 * A crank across two chunks, both unloaded with the engine running and loaded again one after the other, as when a player
	 * walks back to it from the side its primary is not on. For a while the rest of the crank is all there is of the engine. When
	 * the primary's chunk follows, the engine must have the oil, the heat and the speed it was left with, and not what the rest
	 * of it has.
	 */
	@GameTest(template = "empty", timeoutTicks = TICKING_WITHIN + 6000)
	public static void anEngineWhosePrimaryLoadsLastComesBackAsItWas(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int cx = 61300, cz = 61300;
		// The primary is the last block of the first chunk, the throw and everything on it in the second
		BlockPos origin = new BlockPos(cx * 16 + 14, 80, cz * 16 + 4);
		BlockPos primary = origin.offset(TestEngine.PRIMARY);
		BlockPos rest = origin.offset(TestEngine.THROW);
		level.setChunkForced(cx, cz, true);
		level.getChunk(cx, cz);
		level.getChunk(cx + 1, cz);
		TestEngine.build(level, origin, true);
		int[] stage = {-1};
		long[] since = {0};
		EngineSummary[] before = {null};
		EngineSummary[] back = {null};
		BlockEntity[] left = {null, null};
		EveryTick.run(helper, () -> {
			long elapsed = helper.getTick() - since[0];
			int at = stage[0];
			// Every stage but the engine's own running waits on chunks loaded, saved and read on other threads
			if (at == -1 || at == 1 || at == 2 || at == 3)
				NormalPace.hold(level);
			switch (at) {
				case -1 -> {
					if (ticking(level, primary) && ticking(level, rest)) {
						stage[0] = 0;
					} else if (elapsed > TICKING_WITHIN)
						helper.fail("the engine's chunks never ticked, so the test cannot judge");
				}
				case 0 -> {
					if (elapsed == 300)
						level.removeBlock(origin.offset(TestEngine.STARTER_POWER), false);
					if (elapsed < 700)
						return;
					before[0] = ((CrankshaftBlockEntity) level.getBlockEntity(primary)).summary();
					if (before[0] == null || before[0].state() != EngineState.RUNNING || before[0].lubrication() < 0.3f)
						helper.fail("the engine should be running and oiled by now: " + described(before[0]));
					left[0] = level.getBlockEntity(primary);
					left[1] = level.getBlockEntity(rest);
					level.setChunkForced(cx, cz, false);
					stage[0] = 1;
				}
				case 1 -> {
					// Chunks that are let go stay in memory, engine and all, until the server finds the time to drop them. A test
					// server is never ahead of itself, so it is given the time here
					level.getChunkSource()
						.tick(() -> true, false);
					if (left[0].isRemoved() && left[1].isRemoved()) {
						// Near enough to load the second chunk, where nothing ticks, and not the first
						level.setChunkForced(cx + 3, cz, true);
						stage[0] = 2;
					} else if (elapsed > 1500)
						helper.fail("the engine's chunks never unloaded, so the test cannot judge");
				}
				case 2 -> {
					// Something changes beside the rest of the crank, or the periodic look at every engine finds it
					if (level.getChunkSource()
						.getChunkNow(cx + 1, cz) != null)
						EngineTopology.markDirty(level, rest);
					if (controller(level, cx + 1, cz, rest) != null) {
						level.setChunkForced(cx, cz, true);
						stage[0] = 3;
					} else if (elapsed > 1500)
						helper.fail("the rest of the crank was never all there is of the engine, so the test cannot judge");
				}
				case 3 -> {
					// The summary is saved, so one that is only read back says nothing: the engine itself has to be there again
					EngineController whole = controller(level, cx, cz, primary);
					if (whole != null && !whole.layout()
						.incomplete() && ticking(level, primary))
						stage[0] = 4;
					else if (elapsed > 1500)
						helper.fail("the engine was never whole again, so the test cannot judge");
				}
				case 4 -> {
					// What it came back with is its first summary; that it kept turning shows in running again with no starter
					EngineSummary now = ((CrankshaftBlockEntity) level.getBlockEntity(primary)).summary();
					if (back[0] == null)
						back[0] = now;
					boolean running = now != null && now.state() == EngineState.RUNNING;
					if (!running && elapsed <= RUNS_AGAIN_WITHIN)
						return;
					level.setChunkForced(cx, cz, false);
					level.setChunkForced(cx + 3, cz, false);
					stage[0] = 9;
					helper.assertTrue(running && back[0].lubrication() > before[0].lubrication() * 0.8f
						&& back[0].temperature() > before[0].temperature() * 0.5f && back[0].rpm() > before[0].rpm() * 0.5f,
						"it was " + described(before[0]) + ", came back " + described(back[0]) + " and was " + described(now) + " "
							+ elapsed + " ticks later");
					helper.succeed();
				}
				default -> {
				}
			}
			if (stage[0] != at)
				since[0] = helper.getTick();
		});
	}

	/**
	 * Ticks the engine has to read as running again once it is whole. Its cylinders' gas is not saved, so its first cycle back
	 * does not fire, and the summary is published every so often: measured, it was running again 60 ticks after.
	 */
	private static final int RUNS_AGAIN_WITHIN = 200;

	/**
	 * Ticks a far chunk is given to start ticking. It ticks only once the chunks round it are generated and its entities are read,
	 * both on other threads, so with a batch of tests running beside it that can take hundreds of ticks. Counted at the normal
	 * tick rate ({@link NormalPace}): the test server's own ticks are no measure of work on other threads.
	 */
	private static final int TICKING_WITHIN = 1200;

	/** Whether the block entities at {@code pos} tick, as {@code LevelChunk.isTicking} decides it. */
	static boolean ticking(ServerLevel level, BlockPos pos) {
		return level.getChunkSource()
			.getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) instanceof LevelChunk chunk
			&& chunk.getFullStatus()
				.isOrAfter(FullChunkStatus.BLOCK_TICKING)
			&& level.areEntitiesLoaded(ChunkPos.asLong(pos));
	}

	/** The engine the crankshaft at {@code pos} hosts, or null if its chunk is not loaded or it hosts none. */
	private static @Nullable EngineController controller(ServerLevel level, int chunkX, int chunkZ, BlockPos pos) {
		return level.getChunkSource()
			.getChunkNow(chunkX, chunkZ) instanceof LevelChunk chunk && chunk.getBlockEntity(pos) instanceof CrankshaftBlockEntity crank
				? crank.controller()
				: null;
	}

	private static String described(@Nullable EngineSummary engine) {
		return engine == null ? "gone"
			: engine.state() + " at " + engine.rpm() + " RPM with " + engine.lubrication() + " oil at " + engine.temperature();
	}
}
