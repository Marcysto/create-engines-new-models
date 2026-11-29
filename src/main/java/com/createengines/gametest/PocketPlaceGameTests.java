package com.createengines.gametest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * An engine picked up and put down somewhere else with its saved data as it was, as Create: Pocket Sized does with a
 * structure (docs/ROADMAP-3.0.md, 2.5). Its library rewrites only each block entity's own position, so every position a
 * block saved inside its data is left pointing at where the engine was. Plain GameTests: neither mod is needed.
 * <p>
 * Create's own rotation links are left out of the move. They hold positions too, and kept, they leave even a plain Create
 * motor and its shafts disconnected (and destroy an engine's primary crankshaft): that is not this mod's to mend. Pocket
 * Sized does meet it (docs/COMPAT.md); {@link PocketCompatGameTests} moves engines with the mod itself. What is tested here
 * is every position this mod saves, in the normal run.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PocketPlaceGameTests {

	/** The corner of the box {@link TestEngine#build} fills, and how far it is moved. */
	private static final BlockPos FROM = new BlockPos(1, 1, 1);
	private static final BlockPos STEP = new BlockPos(14, 6, 9);
	private static final BlockPos SIZE = new BlockPos(7, 5, 4);

	/** What Create saves of a block's place in its rotation network. */
	private static final List<String> CREATE_LINKS = List.of("Source", "Network", "Speed");

	private record Taken(BlockState state, CompoundTag data) {
	}

	@GameTest(template = "empty_large", timeoutTicks = 600)
	public static void aRunningEnginePutDownElsewhereRunsAsItself(GameTestHelper helper) {
		moveAndCheck(helper, false);
	}

	/** The saved positions then point at another engine's blocks, which the moved one must not take for its own. */
	@GameTest(template = "empty_large", timeoutTicks = 600)
	public static void aMovedEngineIgnoresANewEngineWhereItWas(GameTestHelper helper) {
		moveAndCheck(helper, true);
	}

	private static void moveAndCheck(GameTestHelper helper, boolean rebuildBehind) {
		ServerLevel level = helper.getLevel();
		BlockPos from = helper.absolutePos(FROM);
		BlockPos to = from.offset(STEP);
		TestEngine.build(level, from, true);

		helper.runAtTickTime(100, () -> {
			assertRunning(helper, from, "before the move");
			putDown(level, take(level, from), to);
			for (BlockPos pos : box(from))
				helper.assertTrue(level.getBlockState(pos)
					.isAir(), "the engine was not all taken from " + pos);
			if (rebuildBehind)
				TestEngine.build(level, from, true);
		});
		helper.runAtTickTime(300, () -> {
			assertRunning(helper, to, "after the move");
			if (rebuildBehind)
				assertRunning(helper, from, "built where the moved one was");
			assertPointsInside(helper, to);
			if (rebuildBehind)
				assertPointsInside(helper, from);
			else
				for (BlockPos pos : box(from))
					helper.assertTrue(level.getBlockState(pos)
						.isAir(), "something came back at " + pos);
			helper.succeed();
		});
	}

	private static Iterable<BlockPos> box(BlockPos corner) {
		return BlockPos.betweenClosed(corner, corner.offset(SIZE));
	}

	/** Reads the engine out of the world and clears it, dropping and updating nothing. */
	private static Map<BlockPos, Taken> take(ServerLevel level, BlockPos from) {
		Map<BlockPos, Taken> taken = new LinkedHashMap<>();
		for (BlockPos pos : box(from)) {
			BlockState state = level.getBlockState(pos);
			if (state.isAir() || state.is(Blocks.STRUCTURE_BLOCK) || state.is(Blocks.BARRIER))
				continue;
			BlockEntity entity = level.getBlockEntity(pos);
			CompoundTag data = entity == null ? null : entity.saveWithFullMetadata(level.registryAccess());
			if (data != null)
				CREATE_LINKS.forEach(data::remove);
			taken.put(pos.subtract(from), new Taken(state, data));
		}
		for (BlockPos offset : taken.keySet()) {
			BlockPos pos = from.offset(offset);
			level.removeBlockEntity(pos);
			level.setBlock(pos, Blocks.AIR.defaultBlockState(),
				Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
		}
		return taken;
	}

	/**
	 * Puts the blocks down as a loaded chunk has them: states written straight into the sections, so no block is told it was
	 * placed, and each block entity made from its saved data with only its own position changed.
	 */
	private static void putDown(ServerLevel level, Map<BlockPos, Taken> taken, BlockPos to) {
		taken.forEach((offset, block) -> {
			BlockPos pos = to.offset(offset);
			LevelChunk chunk = level.getChunkAt(pos);
			chunk.getSection(chunk.getSectionIndex(pos.getY()))
				.setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, block.state());
			chunk.setUnsaved(true);
		});
		taken.forEach((offset, block) -> {
			if (block.data() == null)
				return;
			BlockPos pos = to.offset(offset);
			CompoundTag data = block.data()
				.copy();
			data.putInt("x", pos.getX());
			data.putInt("y", pos.getY());
			data.putInt("z", pos.getZ());
			level.setBlockEntity(BlockEntity.loadStatic(pos, block.state(), data, level.registryAccess()));
		});
	}

	private static void assertRunning(GameTestHelper helper, BlockPos corner, String when) {
		BlockEntity entity = helper.getLevel()
			.getBlockEntity(corner.offset(TestEngine.PRIMARY));
		EngineSummary summary = entity instanceof CrankshaftBlockEntity crank ? crank.engineSummary() : null;
		helper.assertTrue(summary != null && summary.state() == EngineState.RUNNING,
			"The engine " + when + " should run: " + summary);
	}

	/** Every engine position a block of this engine sends its clients is one of this engine's own. */
	private static void assertPointsInside(GameTestHelper helper, BlockPos corner) {
		ServerLevel level = helper.getLevel();
		BlockPos primary = corner.offset(TestEngine.PRIMARY);
		for (BlockPos pos : box(corner)) {
			BlockEntity entity = level.getBlockEntity(pos);
			if (entity == null)
				continue;
			CompoundTag sent = entity.getUpdateTag(level.registryAccess());
			for (String key : new String[] {"Primary", "Engine"})
				NbtUtils.readBlockPos(sent, key)
					.ifPresent(saved -> helper.assertTrue(saved.equals(primary),
						entity.getType() + " at " + pos + " points at " + saved + ", not its crankshaft at " + primary));
		}
	}
}
