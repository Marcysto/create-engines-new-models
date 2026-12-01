package com.createengines.gametest;


import com.createengines.CreateEngines;
import com.createengines.compat.sable.SableCompat;
import com.createengines.content.alternator.AlternatorBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.engine.Diagnosis;
import com.createengines.engine.EngineController;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.WearKeeper;
import com.createengines.engine.sim.ChargeRate;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the goggles and the rating say of an engine whose parts have failed or whose surroundings have changed. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class EngineHealthGameTests {

	private static final String FAILED = "health-failed";

	@AfterBatch(batch = FAILED)
	public static void restoreTheMode(ServerLevel level) {
		GameTestConfig.wearMode(false);
		WearKeeper.roller = null;
	}

	private static EngineSummary summary(GameTestHelper helper) {
		CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
		return crank.summary();
	}

	/** A cylinder out with a blown gasket is left out of the simulation, and the health line has to say the engine is short of it. */
	@GameTest(template = "empty", timeoutTicks = 700, batch = FAILED)
	public static void anEngineStoppedByABlownGasketIsFailing(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.runAtTickTime(300, () -> helper.<CylinderHeadBlockEntity>getBlockEntity(TestEngine.HEAD)
			.blow());
		helper.runAtTickTime(340, () -> {
			EngineSummary summary = summary(helper);
			helper.assertTrue(summary.firing() == 0, "The cylinder under a blown gasket does not fire: " + summary);
			helper.assertTrue(summary.health() == Diagnosis.Health.FAILING && summary.cause() == Diagnosis.Cause.BUILD,
				"and the engine is failing for want of it: " + summary.health() + ", " + summary.cause());
			helper.succeed();
		});
	}

	/**
	 * A craft climbing into thin air can do less, and what its network is offered has to follow. A test world stays where it is, so
	 * the engine is told the air, as the moving structure's height would have it told.
	 */
	@GameTest(template = "empty", timeoutTicks = 1300)
	public static void theRatingFollowsTheAir(GameTestHelper helper) {
		// With Sable the engine reads the air for itself every second, and would take back what it is told here
		if (SableCompat.installed()) {
			helper.succeed();
			return;
		}
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		float[] thick = {0};
		helper.runAtTickTime(1000, () -> {
			EngineController controller = helper.<CrankshaftBlockEntity>getBlockEntity(TestEngine.PRIMARY)
				.controller();
			helper.assertTrue(summary(helper).state() == EngineState.RUNNING, "The engine is running: " + summary(helper));
			thick[0] = peak(controller.curve());
			controller.setAmbientDensityForTests(0.5);
		});
		helper.runAtTickTime(1100, () -> {
			EngineController controller = helper.<CrankshaftBlockEntity>getBlockEntity(TestEngine.PRIMARY)
				.controller();
			EngineController.Curve curve = controller.curve();
			helper.assertTrue(curve.complete(), "The curve has been measured again");
			helper.assertTrue(peak(curve) < thick[0] * 0.8f, "Half the air is far less torque: " + peak(curve) + " of " + thick[0]);
			helper.succeed();
		});
	}

	private static float peak(EngineController.Curve curve) {
		float best = 0;
		for (float torque : curve.torque())
			best = Math.max(best, torque);
		return best;
	}

	/** What the goggles say the alternator makes is what can be drawn from it, its dial turned down or not. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void theEnergyAnAlternatorIsSaidToMakeIsWhatItMakes(GameTestHelper helper) {
		BlockPos at = new BlockPos(2, 2, 2);
		helper.setBlock(at, CEBlocks.ALTERNATOR.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.X));
		helper.setBlock(at.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.EAST));
		helper.<CreativeMotorBlockEntity>getBlockEntity(at.west()).generatedSpeed.setValue(100);
		helper.<AlternatorBlockEntity>getBlockEntity(at).chargeRateDial.setValue(ChargeRate.MIN_SETTING);
		long[] drawn = {0};
		EveryTick.run(helper, () -> {
			int out = helper.<AlternatorBlockEntity>getBlockEntity(at)
				.energyOutput()
				.extractEnergy(100000, false);
			if (helper.getTick() > 100 && helper.getTick() <= 200)
				drawn[0] += out;
		});
		helper.runAtTickTime(201, () -> {
			AlternatorBlockEntity alternator = helper.getBlockEntity(at);
			long said = 100 * alternator.energyPerTick();
			helper.assertTrue(alternator.outputShare() < 1 && drawn[0] > 0, "It should be turned down and supplying: " + drawn[0]);
			helper.assertTrue(Math.abs(drawn[0] - said) <= said * 0.02, "It made " + drawn[0] + " FE in 100 ticks and said " + said);
			helper.succeed();
		});
	}
}
