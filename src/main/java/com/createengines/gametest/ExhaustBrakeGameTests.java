package com.createengines.gametest;

import static com.createengines.gametest.BrakeRigs.*;

import java.util.Arrays;

import com.createengines.CreateEngines;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.registry.CEControlBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Exhaust Brake: any signal cuts a rotor's fuel and stops it, a higher one loads a driven network harder, pistons are
 * left alone, and with no signal a rotary runs as it did. The figures it logs ({@code [brake]}) are in docs/DESIGN.md.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class ExhaustBrakeGameTests {

	private static final BlockPos HERE = BlockPos.ZERO;

	@GameTest(template = "empty", timeoutTicks = 800)
	public static void withNoSignalARotaryRunsOn(GameTestHelper helper) {
		rotary(helper, HERE);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(700, () -> {
			helper.assertTrue(crank(helper, HERE).summary()
				.state() == EngineState.RUNNING, "The rotary should run: " + crank(helper, HERE).summary());
			helper.assertTrue(valve(helper, HERE).rotors() == 1, "The valve should serve the rotor: " + valve(helper, HERE).rotors());
			helper.assertTrue(load(helper, HERE) == 0, "An open valve takes nothing: " + load(helper, HERE));
			helper.succeed();
		});
	}

	/** Each of three rotaries is told to stop on one tick: with no signal it runs, and the harder the signal the sooner. */
	@GameTest(template = "empty_large", timeoutTicks = 3000)
	public static void aSignalStopsARotaryAndAFullOneSoonest(GameTestHelper helper) {
		BlockPos[] corners = {new BlockPos(2, 1, 2), new BlockPos(2, 1, 12), new BlockPos(2, 1, 22)};
		int[] signals = {0, 1, 15};
		for (BlockPos corner : corners) {
			rotary(helper, corner);
			helper.runAtTickTime(300, () -> helper.setBlock(corner.offset(TestEngine.STARTER_POWER), Blocks.AIR));
		}
		long cut = 400;
		long[] stopped = new long[corners.length];
		helper.runAtTickTime(cut, () -> {
			for (int i = 1; i < corners.length; i++)
				signal(helper, corners[i].offset(VALVE_SIGNAL), signals[i]);
		});
		EveryTick.run(helper, () -> {
			long tick = helper.getTick();
			if (tick <= cut + 2)
				return;
			for (int i = 1; i < corners.length; i++)
				if (stopped[i] == 0 && shaft(helper, corners[i]) == 0)
					stopped[i] = tick - cut;
			if (stopped[1] == 0 || stopped[2] == 0)
				return;
			CreateEngines.LOGGER.info("[brake] one rotor stopping: {} ticks on signal 1, {} on signal 15", stopped[1], stopped[2]);
			helper.assertTrue(stopped[2] < stopped[1], "A full signal should stop it sooner: " + stopped[2] + " against " + stopped[1]);
			helper.assertTrue(shaft(helper, corners[0]) > 0, "With no signal it should still be turning");
			helper.succeed();
		});
	}

	/** What the note is told: nothing with the blade open, the signal's share once it shuts, and the sync carries it. */
	@GameTest(template = "empty", timeoutTicks = 800)
	public static void theNoteIsToldHowFarTheBladeIsShut(GameTestHelper helper) {
		rotary(helper, HERE);
		drive(helper, HERE, 64);
		helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR);
		helper.runAtTickTime(100, () -> {
			helper.assertTrue(crank(helper, HERE).summary()
				.sound()
				.chokes().length == 0, "With no signal no outlet is choked");
			signal(helper, VALVE_SIGNAL, 15);
		});
		helper.runAtTickTime(140, () -> {
			EngineSummary summary = crank(helper, HERE).summary();
			float[] chokes = summary.sound()
				.chokes();
			helper.assertTrue(chokes.length == 1 && chokes[0] == 1, "A full signal shuts its outlet: " + Arrays.toString(chokes));
			float[] synced = EngineSummary.read(summary.write())
				.sound()
				.chokes();
			helper.assertTrue(Arrays.equals(chokes, synced), "The sync should carry it: " + Arrays.toString(synced));
			signal(helper, VALVE_SIGNAL, 0);
		});
		helper.runAtTickTime(180, () -> {
			helper.assertTrue(crank(helper, HERE).summary()
				.sound()
				.chokes().length == 0, "Let go, nothing is choked");
			helper.succeed();
		});
	}

	private static void loads(GameTestHelper helper, int rpm) {
		BlockPos[] corners = {new BlockPos(2, 1, 2), new BlockPos(2, 1, 12), new BlockPos(2, 1, 22), new BlockPos(2, 1, 32)};
		int[] signals = {0, 5, 10, 15};
		for (int i = 0; i < corners.length; i++) {
			rotary(helper, corners[i]);
			helper.setBlock(corners[i].offset(TestEngine.STARTER_POWER), Blocks.AIR);
			// The motor takes the alternator's place on the end of the crank
			drive(helper, corners[i], rpm);
			signal(helper, corners[i].offset(VALVE_SIGNAL), signals[i]);
		}
		helper.runAtTickTime(700, () -> {
			float last = -1;
			for (int i = 0; i < corners.length; i++) {
				float load = load(helper, corners[i]);
				CreateEngines.LOGGER.info("[brake] one rotor turned at {} RPM, signal {}: {} SU", rpm, signals[i], load);
				helper.assertTrue(i == 0 ? load == 0 : load > last, "Signal " + signals[i] + " should take more than the one before: "
					+ load + " after " + last);
				helper.assertTrue(!crank(helper, corners[i]).isOverStressed(), "The motor's network should not be overstressed");
				last = load;
			}
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 900)
	public static void aRotorsLoadRisesWithTheSignalAtSixtyFour(GameTestHelper helper) {
		loads(helper, 64);
	}

	@GameTest(template = "empty_large", timeoutTicks = 900)
	public static void aRotorsLoadRisesWithTheSignalAtOneHundredAndTwentyEight(GameTestHelper helper) {
		loads(helper, 128);
	}

	/** Pistons on a braked exhaust are left alone: theirs is the compression brake. */
	@GameTest(template = "empty", timeoutTicks = 800)
	public static void pistonsOnItsExhaustAreLeftAlone(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(HERE), true);
		BlockPos at = TestEngine.EXHAUST;
		// The outlet stands on top: at the template's edge, one facing out would read as covered
		helper.setBlock(at.above(), com.createengines.registry.CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(com.createengines.content.airflow.PortOpeningBlock.FACING, net.minecraft.core.Direction.UP));
		helper.setBlock(at, Blocks.AIR);
		helper.setBlock(at, EngineRigs.placePipe(helper, CEControlBlocks.EXHAUST_BRAKE.get(), at));
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(345, () -> helper.assertTrue(crank(helper, HERE).summary()
			.state() == EngineState.RUNNING, "The piston engine should be running first: " + crank(helper, HERE).summary()));
		helper.runAtTickTime(350, () -> signal(helper, at.north(), 15));
		helper.runAtTickTime(700, () -> {
			helper.assertTrue(crank(helper, HERE).summary()
				.state() == EngineState.RUNNING, "The piston engine should run on: " + crank(helper, HERE).summary());
			com.createengines.content.exhaust.ExhaustBrakeBlockEntity valve = helper.getBlockEntity(at);
			helper.assertTrue(valve.rotors() == 0 && load(helper, HERE) == 0,
				"It serves no rotor and takes nothing: " + valve.rotors() + ", " + load(helper, HERE));
			helper.assertTrue(crank(helper, HERE).summary()
				.sound()
				.chokes().length == 0, "Nor is it heard on pistons");
			helper.succeed();
		});
	}
}
