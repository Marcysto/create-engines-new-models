package com.createengines.gametest;

import static com.createengines.gametest.BrakeRigs.*;

import com.createengines.CreateEngines;
import com.createengines.config.CEConfig;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.topology.EngineTopology;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Compression Brake: it brakes only with the fuel cut, stops an engine sooner, and loads a network that something else
 * turns, without ever overstressing it. The figures it logs ({@code [brake]}) are those in docs/DESIGN.md.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompressionBrakeGameTests {

	private static final BlockPos HERE = BlockPos.ZERO;

	private static void startAlone(GameTestHelper helper, BlockPos corner) {
		helper.runAtTickTime(300, () -> helper.setBlock(corner.offset(TestEngine.STARTER_POWER), Blocks.AIR));
	}

	/** A signal at the brake is its own: it neither shuts the rack nor brakes an engine whose fuel is on. */
	@GameTest(template = "empty", timeoutTicks = 800)
	public static void theBrakeNeverFightsAFiringEngine(GameTestHelper helper) {
		piston(helper, HERE);
		startAlone(helper, HERE);
		helper.runAtTickTime(350, () -> signal(helper, BRAKE_SIGNAL, 15));
		float[] before = new float[1];
		helper.runAtTickTime(348, () -> before[0] = shaft(helper, HERE));
		helper.runAtTickTime(700, () -> {
			CrankshaftBlockEntity crank = crank(helper, HERE);
			helper.assertTrue(crank.summary()
				.state() == EngineState.RUNNING, "The engine should run on: " + crank.summary());
			helper.assertTrue(brake(helper, HERE).signal() == 15, "The brake should hear its signal: " + brake(helper, HERE).signal());
			helper.assertTrue(brake(helper, HERE).strength() == 0, "And not brake with the fuel on: " + brake(helper, HERE).strength());
			helper.assertTrue(load(helper, HERE) == 0, "Nor load the network: " + load(helper, HERE));
			helper.assertTrue(shaft(helper, HERE) >= before[0] * 0.9f,
				"Its speed should not fall: " + before[0] + " then " + shaft(helper, HERE));
			helper.succeed();
		});
	}

	/** Two engines side by side lose their fuel on one tick: the braked one is at rest first. */
	@GameTest(template = "empty_large", timeoutTicks = 1600)
	public static void aBrakedEngineStopsSooner(GameTestHelper helper) {
		BlockPos plain = new BlockPos(2, 1, 2);
		BlockPos braked = new BlockPos(2, 1, 14);
		for (BlockPos corner : new BlockPos[] {plain, braked}) {
			piston(helper, corner);
			startAlone(helper, corner);
		}
		long cut = 400;
		long[] stopped = new long[2];
		helper.runAtTickTime(cut, () -> {
			signal(helper, plain.offset(RACK_SIGNAL), 15);
			signal(helper, braked.offset(RACK_SIGNAL), 15);
			signal(helper, braked.offset(BRAKE_SIGNAL), 15);
		});
		EveryTick.run(helper, () -> {
			long tick = helper.getTick();
			if (tick <= cut + 2)
				return;
			if (stopped[0] == 0 && shaft(helper, plain) == 0)
				stopped[0] = tick - cut;
			if (stopped[1] == 0 && shaft(helper, braked) == 0)
				stopped[1] = tick - cut;
			if (stopped[0] == 0 || stopped[1] == 0)
				return;
			CreateEngines.LOGGER.info("[brake] one cylinder coasting to rest: {} ticks unbraked, {} braked", stopped[0], stopped[1]);
			helper.assertTrue(stopped[1] < stopped[0], "The braked engine should stop first: " + stopped[1] + " against " + stopped[0]);
			helper.succeed();
		});
	}

	/** Turned by a motor with its fuel cut, the load rises with the signal and with the speed. */
	private static void loads(GameTestHelper helper, int rpm) {
		BlockPos[] corners = {new BlockPos(2, 1, 2), new BlockPos(2, 1, 12), new BlockPos(2, 1, 22), new BlockPos(2, 1, 32)};
		int[] signals = {0, 5, 10, 15};
		for (int i = 0; i < corners.length; i++) {
			piston(helper, corners[i]);
			helper.setBlock(corners[i].offset(TestEngine.STARTER_POWER), Blocks.AIR);
			signal(helper, corners[i].offset(RACK_SIGNAL), 15);
			signal(helper, corners[i].offset(BRAKE_SIGNAL), signals[i]);
			drive(helper, corners[i], rpm);
		}
		helper.runAtTickTime(700, () -> {
			float last = -1;
			for (int i = 0; i < corners.length; i++) {
				float load = load(helper, corners[i]);
				CreateEngines.LOGGER.info("[brake] one cylinder turned at {} RPM, signal {}: {} SU", rpm, signals[i], load);
				helper.assertTrue(i == 0 ? load == 0 : load > last, "Signal " + signals[i] + " should take more than the one before: "
					+ load + " after " + last);
				helper.assertTrue(!crank(helper, corners[i]).isOverStressed(), "The motor's network should not be overstressed");
				helper.assertTrue(i == 0 || Math.abs(brake(helper, corners[i]).stress() - load) <= Math.max(2, load * 0.1f),
					"The goggles should say what is taken: " + brake(helper, corners[i]).stress() + " of " + load);
				last = load;
			}
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 900)
	public static void theLoadRisesWithTheSignalAtThirtyTwo(GameTestHelper helper) {
		loads(helper, 32);
	}

	@GameTest(template = "empty_large", timeoutTicks = 900)
	public static void theLoadRisesWithTheSignalAtSixtyFour(GameTestHelper helper) {
		loads(helper, 64);
	}

	@GameTest(template = "empty_large", timeoutTicks = 900)
	public static void theLoadRisesWithTheSignalAtOneHundredAndTwentyEight(GameTestHelper helper) {
		loads(helper, 128);
	}

	/** An engine turning only its own network is never charged for braking: it would overstress itself and stop dead. */
	@GameTest(template = "empty", timeoutTicks = 800)
	public static void anEngineAloneIsNeverCharged(GameTestHelper helper) {
		piston(helper, HERE);
		startAlone(helper, HERE);
		helper.runAtTickTime(400, () -> {
			signal(helper, RACK_SIGNAL, 15);
			signal(helper, BRAKE_SIGNAL, 15);
		});
		EveryTick.run(helper, () -> {
			if (helper.getTick() <= 400)
				return;
			helper.assertTrue(load(helper, HERE) == 0, "Nothing else turns it, so nothing is charged: " + load(helper, HERE));
			helper.assertTrue(!crank(helper, HERE).isOverStressed(), "It should never overstress itself");
			if (helper.getTick() == 700)
				helper.succeed();
		});
	}

	/** Taking the brake away, or its signal, takes the load off; building the engine again puts it back as it was. */
	@GameTest(template = "empty", timeoutTicks = 1200)
	public static void theLoadComesAndGoesWithTheBrake(GameTestHelper helper) {
		piston(helper, HERE);
		helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR);
		signal(helper, RACK_SIGNAL, 15);
		signal(helper, BRAKE_SIGNAL, 15);
		drive(helper, HERE, 64);
		float[] taken = new float[1];
		helper.runAtTickTime(300, () -> {
			taken[0] = load(helper, HERE);
			helper.assertTrue(taken[0] > 0, "A driven brake should load the network");
			signal(helper, BRAKE_SIGNAL, 0);
		});
		helper.runAtTickTime(303, () -> {
			helper.assertTrue(load(helper, HERE) == 0, "No signal, no load, at once: " + load(helper, HERE));
			signal(helper, BRAKE_SIGNAL, 15);
		});
		helper.runAtTickTime(500, () -> {
			helper.assertTrue(load(helper, HERE) > taken[0] * 0.8f, "It should take hold again: " + load(helper, HERE));
			// What leaving the world and rejoining does: the controller goes, and one is built from what was saved
			CrankshaftBlockEntity crank = crank(helper, HERE);
			var registries = helper.getLevel()
				.registryAccess();
			CompoundTag tag = crank.saveWithFullMetadata(registries);
			crank.releaseEngine();
			crank.loadWithComponents(tag, registries);
			EngineTopology.rebuild(helper.getLevel(), crank.getBlockPos());
		});
		helper.runAtTickTime(750, () -> {
			helper.assertTrue(Math.abs(load(helper, HERE) - taken[0]) <= taken[0] * 0.2f,
				"Loaded again it should take what it took: " + load(helper, HERE) + " against " + taken[0]);
			helper.setBlock(BRAKE, TestEngine.axisX(com.createengines.registry.CEBlocks.CAMSHAFT.getDefaultState()));
		});
		helper.runAtTickTime(800, () -> {
			helper.assertTrue(load(helper, HERE) == 0, "With the brake gone the load should be: " + load(helper, HERE));
			helper.assertTrue(!crank(helper, HERE).isOverStressed(), "And the network free");
			helper.succeed();
		});
	}

	/**
	 * Another engine is something else that turns the crank. Two engines on one shaft, each its own engine: the firing one
	 * is loaded by the braked one and never overstressed; once neither fires, neither is charged.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 1400, batch = "brake-two-engines")
	public static void anotherFiringEngineIsADriveAndIsNeverOverstressed(GameTestHelper helper) {
		int lines = CEConfig.MAX_COUPLED_LINES.get();
		CEConfig.MAX_COUPLED_LINES.set(1);
		BlockPos braked = new BlockPos(2, 1, 2);
		BlockPos driver = braked.offset(6, 0, 0);
		piston(helper, braked);
		piston(helper, driver);
		helper.setBlock(braked.offset(TestEngine.STARTER_POWER), Blocks.AIR);
		signal(helper, braked.offset(RACK_SIGNAL), 15);
		signal(helper, braked.offset(BRAKE_SIGNAL), 15);
		helper.runAtTickTime(300, () -> helper.setBlock(driver.offset(TestEngine.STARTER_POWER), Blocks.AIR));
		helper.runAtTickTime(400, () -> helper.setBlock(braked.offset(6, 2, 2), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState())));
		float[] most = new float[1];
		int[] overstressed = new int[1];
		EveryTick.run(helper, () -> {
			if (helper.getTick() <= 400 || helper.getTick() > 900)
				return;
			most[0] = Math.max(most[0], load(helper, braked));
			// A machine joining a braked network can overstress it for the tick the brake takes to give way; no longer
			if (crank(helper, driver).isOverStressed())
				overstressed[0]++;
		});
		helper.runAtTickTime(900, () -> {
			CreateEngines.LOGGER.info("[brake] driven by one firing cylinder: up to {} SU, overstressed {} ticks", most[0], overstressed[0]);
			helper.assertTrue(most[0] > 0, "A firing engine should count as a drive");
			helper.assertTrue(overstressed[0] <= 2, "The brake should not hold the network overstressed: " + overstressed[0] + " ticks");
			helper.assertTrue(load(helper, driver) == 0, "The engine with no brake on charges nothing");
			signal(helper, driver.offset(RACK_SIGNAL), 15);
			signal(helper, driver.offset(BRAKE_SIGNAL), 15);
		});
		helper.runAtTickTime(1000, () -> {
			CEConfig.MAX_COUPLED_LINES.set(lines);
			helper.assertTrue(load(helper, braked) == 0 && load(helper, driver) == 0,
				"With neither firing neither is a drive: " + load(helper, braked) + " and " + load(helper, driver));
			helper.succeed();
		});
	}
}
