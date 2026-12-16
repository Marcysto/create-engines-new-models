package com.createengines.gametest;

import static com.createengines.gametest.SpeedFreezeGameTests.*;

import com.createengines.CreateEngines;
import com.createengines.compat.sable.SableCompat;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * {@link SpeedFreezeGameTests}' revved rotary carried into a moving structure half way (the reporter's engine only caught
 * up when moved into or out of one). These run only when Sable is in the run ({@code runGameTestServerSable}); without it
 * they pass at once.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SpeedFreezeSableGameTests {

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
}
