package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.rotor.RotorHousingBlock;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Three rotor housings on one crankshaft: nine chambers, as in a player's report of the crankshaft breaking on a rotary
 * (Discord, 2026-12-05). Started from the battery or by a motor, nothing may break and no block may near Create's flicker
 * limit of 128.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class TripleRotaryGameTests {

	private static final BlockPos HOUSING_3 = new BlockPos(4, 2, 2);

	@GameTest(template = "empty", timeoutTicks = 1500)
	public static void aTripleRotaryStartedByMotorSurvives(GameTestHelper helper) {
		triple(helper, false, true);
	}

	@GameTest(template = "empty", timeoutTicks = 1500)
	public static void aTripleRotaryStartedFromTheBatterySurvives(GameTestHelper helper) {
		triple(helper, true, true);
	}

	/** The clip: the starter is still engaged as the engine passes from cranking to running. */
	@GameTest(template = "empty", timeoutTicks = 1500)
	public static void aTripleRotaryWithTheStarterHeldOnFromTheBatterySurvives(GameTestHelper helper) {
		triple(helper, true, false);
	}

	private static void triple(GameTestHelper helper, boolean fromBattery, boolean cutStarter) {
		TestEngine.buildRotary(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		TestEngine.addSecondRotor(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		helper.setBlock(HOUSING_3, TestEngine.axisX(CEBlocks.ROTOR_HOUSING.getDefaultState())
			.setValue(RotorHousingBlock.HAS_ROTOR, true)
			.setValue(RotorHousingBlock.HAS_INJECTOR, true)
			.setValue(RotorHousingBlock.HAS_SPARK_PLUG, true));
		helper.setBlock(HOUSING_3.north(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, net.minecraft.core.Direction.NORTH));
		helper.setBlock(HOUSING_3.above(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, net.minecraft.core.Direction.UP));
		RotorHousingBlockEntity third = helper.getBlockEntity(HOUSING_3);
		third.throwAngle.setValue(5);
		third.oilTank().fill(new net.neoforged.neoforge.fluids.FluidStack(
			com.createengines.registry.CEFluids.ENGINE_OIL.get().getSource(), 250),
			net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
		third.tank().fill(new net.neoforged.neoforge.fluids.FluidStack(
			com.createengines.registry.CEFluids.GASOLINE.get().getSource(), 250),
			net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
		if (fromBattery) {
			((CreativeMotorBlockEntity) helper.getBlockEntity(TestEngine.MOTOR)).generatedSpeed.setValue(0);
			// A new battery holds nothing, so the starter has nothing to crank from
			com.createengines.content.battery.BatteryBlockEntity battery = helper.getBlockEntity(TestEngine.BATTERY);
			com.createengines.content.battery.BatteryBank.fill(battery.bank(), 100000);
		}

		BlockPos[] watched = {TestEngine.PRIMARY, TestEngine.HOUSING, TestEngine.HOUSING_2, HOUSING_3, TestEngine.ALTERNATOR,
			new BlockPos(5, 2, 2), TestEngine.STARTER};
		int[] worst = {0};
		// The speeds the crank is sent, and the tick the engine first runs: the cranking-to-running switch is where a line is stressed
		float[] last = {0};
		int[] changes = {0};
		EveryTick.run(helper, () -> {
			long t = helper.getTick();
			if (helper.getBlockEntity(TestEngine.PRIMARY) instanceof KineticBlockEntity crank && crank.getSpeed() != last[0]) {
				last[0] = crank.getSpeed();
				changes[0]++;
			}
			for (BlockPos at : watched) {
				helper.assertFalse(helper.getBlockState(at).isAir(), "Block at " + at + " broke at tick " + t);
				if (helper.getBlockEntity(at) instanceof KineticBlockEntity k)
					worst[0] = Math.max(worst[0], k.getFlickerScore());
			}
		});
		if (cutStarter)
			helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(1200, () -> {
			helper.assertTrue(worst[0] < 100, "The rotation flickered to " + worst[0] + " of Create's limit of 128 ("
				+ changes[0] + " speed changes)");
			helper.assertTrue(EngineRigs.summary(helper).state() == EngineState.RUNNING,
				"The triple rotary should be running: " + EngineRigs.summary(helper));
			helper.succeed();
		});
	}
}
