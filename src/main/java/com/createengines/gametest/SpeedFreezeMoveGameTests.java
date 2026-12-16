package com.createengines.gametest;

import static com.createengines.gametest.SpeedFreezeGameTests.*;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.compat.sable.SableCompat;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * {@link SpeedFreezeGameTests}' revved rotary with something done to it half way: carried into a moving structure (the
 * reporter's engine only caught up when moved into or out of one), loaded again from its saved data, or its line cut and
 * joined. Once it has had a moment to come together it is held to the same rule every tick. The structure tests run only
 * when Sable is in the run ({@code runGameTestServerSable}); without it they pass at once.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SpeedFreezeMoveGameTests {

	/** While the speed is still being changed. */
	private static final int HALF_WAY = 1000;

	@GameTest(template = "empty_large", timeoutTicks = END + 100, batch = BATCH)
	public static void aRevvedRotaryCarriedIntoAStructureKeepsItsShaftCurrent(GameTestHelper helper) {
		if (skipped(helper))
			return;
		Rig rig = new Rig();
		build(helper, rig);
		watch(helper, rig, shaftLine(helper, rig));
		assembleHalfWay(helper, rig);
		helper.runAtTickTime(END, helper::succeed);
	}

	@GameTest(template = "empty_large", timeoutTicks = END + 100, batch = BATCH)
	public static void aRevvedRotaryWithATransmissionCarriedIntoAStructureKeepsBothSidesCurrent(GameTestHelper helper) {
		if (skipped(helper))
			return;
		Rig rig = new Rig();
		build(helper, rig);
		transmissionLine(helper, rig);
		watch(helper, rig, null);
		assembleHalfWay(helper, rig);
		helper.runAtTickTime(END, () -> {
			assertGeared(helper, rig);
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = END + 100, batch = BATCH)
	public static void aRevvedRotaryWithALoopCarriedIntoAStructureIsNeverDrivenByIt(GameTestHelper helper) {
		if (skipped(helper))
			return;
		Rig rig = new Rig();
		build(helper, rig);
		watch(helper, rig, loop(helper, rig));
		assembleHalfWay(helper, rig);
		helper.runAtTickTime(END, helper::succeed);
	}

	@GameTest(template = "empty_large", timeoutTicks = END + 100, batch = BATCH)
	public static void aRevvedRotaryLoadedAgainKeepsItsShaftCurrent(GameTestHelper helper) {
		Rig rig = new Rig();
		build(helper, rig);
		watch(helper, rig, shaftLine(helper, rig));
		loadAgain(helper, rig, true);
		helper.runAtTickTime(END, helper::succeed);
	}

	@GameTest(template = "empty_large", timeoutTicks = END + 100, batch = BATCH)
	public static void aRevvedRotaryWithATransmissionLoadedAgainKeepsBothSidesCurrent(GameTestHelper helper) {
		Rig rig = new Rig();
		build(helper, rig);
		transmissionLine(helper, rig);
		watch(helper, rig, null);
		loadAgain(helper, rig, true);
		helper.runAtTickTime(END, () -> {
			assertGeared(helper, rig);
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = END + 100, batch = BATCH)
	public static void aRevvedRotaryWithALoopLoadedAgainIsNeverDrivenByIt(GameTestHelper helper) {
		Rig rig = new Rig();
		build(helper, rig);
		watch(helper, rig, loop(helper, rig));
		loadAgain(helper, rig, true);
		helper.runAtTickTime(END, helper::succeed);
	}

	/** The engine's chunk comes back while the line, over the border, stayed loaded all along. */
	@GameTest(template = "empty_large", timeoutTicks = END + 100, batch = BATCH)
	public static void aRevvedRotaryLoadedAgainOnItsOwnTakesItsLineAlong(GameTestHelper helper) {
		Rig rig = new Rig();
		build(helper, rig);
		watch(helper, rig, shaftLine(helper, rig));
		loadAgain(helper, rig, false);
		helper.runAtTickTime(END, helper::succeed);
	}

	/** A shaft taken out of the line while the speed changes and put back a few speeds later. */
	@GameTest(template = "empty_large", timeoutTicks = END + 100, batch = BATCH)
	public static void aShaftPutBackIntoARevvingLineTurnsAtTheCurrentSpeed(GameTestHelper helper) {
		Rig rig = new Rig();
		// Each change to the line has the engine built again: it is kept near the speed it started at, which it holds
		rig.firstSignal = 7;
		rig.lastSignal = 10;
		build(helper, rig);
		BlockPos far = shaftLine(helper, rig);
		watch(helper, rig, far);
		BlockPos cut = far.west(2);
		for (int tick = REV_FROM + 100; tick < HALF_WAY + 500; tick += 150) {
			helper.runAtTickTime(tick, () -> {
				rig.disturbed(helper);
				helper.setBlock(cut, Blocks.AIR);
			});
			helper.runAtTickTime(tick + 31, () -> {
				rig.disturbed(helper);
				shaft(helper, cut);
			});
		}
		helper.runAtTickTime(END, helper::succeed);
	}

	private static boolean skipped(GameTestHelper helper) {
		if (SableCompat.installed())
			return false;
		helper.succeed();
		return true;
	}

	/** Makes everything built a moving structure, high enough to be clear of the ground it came from. */
	private static void assembleHalfWay(GameTestHelper helper, Rig rig) {
		helper.runAtTickTime(HALF_WAY, () -> {
			ServerLevel level = helper.getLevel();
			BlockPos origin = helper.absolutePos(BlockPos.ZERO);
			BlockPos crank = helper.absolutePos(TestEngine.PRIMARY);
			SableTestSupport.Held held = SableTestSupport.assemble(level, origin, origin.offset(LINE_END, 5, 5),
				origin.getY() + 40);
			BlockPos moved = SableTestSupport.find(level, held, CEBlocks.CRANKSHAFT.get());
			helper.assertTrue(moved != null, "The engine did not move: " + SableTestSupport.contents(level, held));
			// The crank found is the first along the line, which is the engine's own
			rig.shift = moved.subtract(crank);
			rig.disturbed(helper);
		});
	}

	/**
	 * Swaps block entities for ones read from their own saved data, as their chunk unloading and loading does.
	 *
	 * @param whole the line as well as the engine's first crank
	 */
	private static void loadAgain(GameTestHelper helper, Rig rig, boolean whole) {
		for (int tick = REV_FROM + 137; tick < HALF_WAY + 500; tick += 211)
			helper.runAtTickTime(tick, () -> {
				ServerLevel level = helper.getLevel();
				List<BlockPos> found = new ArrayList<>();
				if (whole)
					for (BlockPos pos : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(LINE_END, 5, 5))) {
						if (level.getBlockEntity(helper.absolutePos(pos)) instanceof KineticBlockEntity)
							found.add(helper.absolutePos(pos));
					}
				else
					found.add(helper.absolutePos(TestEngine.PRIMARY));
				List<BlockEntity> loaded = new ArrayList<>();
				for (BlockPos pos : found) {
					BlockEntity old = level.getBlockEntity(pos);
					BlockEntity fresh = BlockEntity.loadStatic(pos, level.getBlockState(pos),
						old.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
					old.onChunkUnloaded();
					level.removeBlockEntity(pos);
					loaded.add(fresh);
				}
				// All gone before any comes back, as with a chunk
				loaded.forEach(level::setBlockEntity);
				rig.disturbed(helper);
			});
	}
}
