package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineState;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What Create's own Clutch does between an engine and its load: the engine is let off a load it cannot carry, a load
 * arrives all at once when it closes, and cycling it leaves the engine alone. (Its other job, parting a coupled crank
 * line, is in {@code EngineUpkeepGameTests}.) Test engines as in {@link EngineGameTests}.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class ClutchGameTests {

	/** Where the redstone block that opens the clutch goes: on top of it. */
	private static BlockPos power() {
		return PRESS.above();
	}

	/** The clutch on the output shaft, where the transmission tests put a transmission. */
	private static void placeClutch(GameTestHelper helper) {
		helper.setBlock(PRESS, alongX(AllBlocks.CLUTCH.getDefaultState()));
	}

	private static void open(GameTestHelper helper) {
		helper.setBlock(power(), Blocks.REDSTONE_BLOCK);
	}

	private static void close(GameTestHelper helper) {
		helper.setBlock(power(), Blocks.AIR);
	}

	private static CrankshaftBlockEntity crank(GameTestHelper helper) {
		return helper.getBlockEntity(PRIMARY);
	}

	private static float pressSpeed(GameTestHelper helper) {
		KineticBlockEntity press = helper.getBlockEntity(PRESS.east());
		return press.getSpeed();
	}

	private static String where(GameTestHelper helper) {
		EngineState state = summary(helper).state();
		return state + " at " + summary(helper).rpm() + " RPM, stress " + crank(helper).networkStress();
	}

	/** An open clutch carries no load back: presses that overstress the engine direct leave it running free. */
	@GameTest(template = "empty_large", timeoutTicks = 3000)
	public static void anOpenClutchLeavesAnEngineFreeOfALoadItCannotCarry(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		placeClutch(helper);
		open(helper);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(500, () -> placePresses(helper, scaledPresses(3)));
		helper.runAtTickTime(1500, () -> {
			helper.assertFalse(crank(helper).isOverStressed(), "Behind an open clutch the presses are no load: " + where(helper));
			helper.assertTrue(summary(helper).state() == EngineState.RUNNING, "The engine should be running free: " + where(helper));
			helper.assertTrue(pressSpeed(helper) == 0, "Nothing should turn behind an open clutch: " + pressSpeed(helper));
			helper.succeed();
		});
	}

	/** A closed clutch is a plain shaft: what a transmission's first gear carries, it does not, so the baseline overstresses. */
	@GameTest(template = "empty_large", timeoutTicks = 3000)
	public static void aClosedClutchPassesTheWholeLoadToTheEngine(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		placeClutch(helper);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(500, () -> placePresses(helper, scaledPresses(3)));
		helper.runAtTickTime(1500, () -> {
			helper.assertTrue(crank(helper).isOverStressed(), "Through a closed clutch these presses overstress the engine: " + where(helper));
			helper.succeed();
		});
	}

	/** Opening the clutch on an overloaded engine lets it recover, and the engine is still the same running engine afterwards. */
	@GameTest(template = "empty_large", timeoutTicks = 4000)
	public static void openingTheClutchOnAnOverloadedEngineLetsItRecover(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		placeClutch(helper);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(500, () -> placePresses(helper, scaledPresses(3)));
		helper.runAtTickTime(1500, () -> {
			helper.assertTrue(crank(helper).isOverStressed(), "The rig should be overloaded first: " + where(helper));
			open(helper);
		});
		helper.runAtTickTime(2300, () -> {
			helper.assertFalse(crank(helper).isOverStressed(), "Opened, the clutch should have let the engine go: " + where(helper));
			helper.assertTrue(summary(helper).state() == EngineState.RUNNING, "The engine should be running: " + where(helper));
			helper.succeed();
		});
	}

	/** Closing it again on a load the engine can carry gives the load back its speed without stalling the engine. */
	@GameTest(template = "empty_large", timeoutTicks = 4000)
	public static void closingTheClutchOnALoadTheEngineCanCarryTurnsItAndKeepsTheEngineRunning(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		placeClutch(helper);
		open(helper);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(500, () -> placePresses(helper, 1));
		helper.runAtTickTime(1200, () -> {
			helper.assertTrue(pressSpeed(helper) == 0, "Open, the press should stand: " + pressSpeed(helper));
			close(helper);
		});
		helper.runAtTickTime(2000, () -> {
			helper.assertTrue(pressSpeed(helper) != 0, "Closed, the press should turn: " + pressSpeed(helper));
			helper.assertFalse(crank(helper).isOverStressed(), "One press is a load the engine carries: " + where(helper));
			helper.assertTrue(summary(helper).state() == EngineState.RUNNING, "The engine should be running: " + where(helper));
			helper.succeed();
		});
	}

	/**
	 * Closing the clutch drops a load on the crank at once, from a standing start. The engine must not be destroyed or
	 * left stuck: after it settles it is either running or stalled, and a stalled engine starts again.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 6000)
	public static void aLoadDroppedOnTheEngineByTheClutchLeavesItRunningOrStartable(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		placeClutch(helper);
		open(helper);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(500, () -> placePresses(helper, scaledPresses(3)));
		helper.runAtTickTime(1200, () -> close(helper));
		helper.runAtTickTime(2400, () -> {
			EngineState state = summary(helper).state();
			helper.assertTrue(state != EngineState.BROKEN && state != EngineState.INCOMPLETE,
				"The engine should still be an engine: " + where(helper));
			// Whatever it did, letting go must bring it back, or a stalled engine must take the starter again
			open(helper);
			helper.setBlock(STARTER_POWER, Blocks.REDSTONE_BLOCK);
		});
		helper.runAtTickTime(3600, () -> {
			helper.assertTrue(summary(helper).state().turning(), "Opened and cranked, the engine should turn again: " + where(helper));
			helper.setBlock(STARTER_POWER, Blocks.AIR);
		});
		helper.runAtTickTime(4800, () -> {
			helper.assertTrue(summary(helper).state() == EngineState.RUNNING, "Free of the load it should run: " + where(helper));
			helper.succeed();
		});
	}

	/** Opening and closing the clutch over and over leaves the engine and the network as they were. */
	@GameTest(template = "empty_large", timeoutTicks = 6000)
	public static void cyclingTheClutchDoesNotUpsetTheEngine(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		placeClutch(helper);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(500, () -> placePresses(helper, 1));
		for (int cycle = 0; cycle < 6; cycle++) {
			helper.runAtTickTime(1000 + cycle * 200, () -> open(helper));
			helper.runAtTickTime(1100 + cycle * 200, () -> close(helper));
		}
		helper.runAtTickTime(2800, () -> {
			helper.assertTrue(summary(helper).state() == EngineState.RUNNING, "The engine should still be running: " + where(helper));
			helper.assertFalse(crank(helper).isOverStressed(), "One press is no overload: " + where(helper));
			helper.assertTrue(pressSpeed(helper) != 0, "The press should be turning again: " + pressSpeed(helper));
			helper.succeed();
		});
	}
}
