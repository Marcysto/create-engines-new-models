package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.alternator.AlternatorBlockEntity;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.airflow.CarburetorBlockEntity;
import com.createengines.content.airflow.HeatExchangerBlockEntity;
import com.createengines.content.airflow.MafSensorBlockEntity;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.content.supercharger.SuperchargerBlockEntity;
import com.createengines.content.turbo.TurbochargerBlock;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.HeatRecovery;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What a part shows and does once the engine that was telling it things says no more: the engine is broken, or the part was
 * loaded without it. Nothing may stay hot, whistle or fire on the last thing it heard.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class StaleReadingGameTests {

	private static final BlockPos EXHAUST = TestEngine.EXHAUST;

	private static EngineSummary summary(GameTestHelper helper) {
		CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
		return crank.summary();
	}

	private static HeatLevel shown(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockState(pos)
			.getValue(BlazeBurnerBlock.HEAT_LEVEL);
	}

	/** Puts a plain shaft in the middle of the crank line of {@link TestEngine#build}, which breaks the engine. */
	private static void breakCrank(GameTestHelper helper) {
		helper.setBlock(new BlockPos(4, 2, 2), TestEngine.axisX(CEBlocks.CRANKSHAFT.getDefaultState()));
		helper.setBlock(new BlockPos(3, 2, 2), TestEngine.axisX(AllBlocks.SHAFT.getDefaultState()));
	}

	private static BlockState pipe(BlockState pipe, Direction... open) {
		for (Direction direction : Direction.values())
			pipe = pipe.setValue(ManifoldBlock.CONNECTIONS.get(direction), java.util.List.of(open)
				.contains(direction));
		return pipe;
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void anExchangerThatHearsNoMoreFromAnEngineGoesCold(GameTestHelper helper) {
		BlockPos at = new BlockPos(2, 2, 2);
		helper.setBlock(at, CEBlocks.HEAT_EXCHANGER.getDefaultState());
		EveryTick.run(helper, () -> {
			if (helper.getTick() <= 150)
				helper.<HeatExchangerBlockEntity>getBlockEntity(at)
					.reading(1000);
		});
		helper.runAtTickTime(150, () -> {
			HeatExchangerBlockEntity exchanger = helper.getBlockEntity(at);
			helper.assertTrue(exchanger.heatLevel() == HeatRecovery.SEETHE && shown(helper, at) == HeatLevel.SEETHING,
				"fed this much it is superheated, or this proves nothing: " + exchanger.heat());
		});
		helper.runAtTickTime(250, () -> {
			HeatExchangerBlockEntity exchanger = helper.getBlockEntity(at);
			helper.assertTrue(!exchanger.onEngine() && exchanger.heat() == 0 && exchanger.heatLevel() == HeatRecovery.NONE,
				"with nothing feeding it, it is on no engine and cold: " + exchanger.heat());
			helper.assertTrue(shown(helper, at) == HeatLevel.NONE, "and a basin over it finds no heat: " + shown(helper, at));
			helper.assertTrue(exchanger.signal() == 0, "nor a redstone signal: " + exchanger.signal());
			helper.succeed();
		});
	}

	/** The exchanger warms by a few hundredths a tick, and every one of them counts towards what the goggles are sent. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void theGogglesAreSentAHeatThatClimbsSlowly(GameTestHelper helper) {
		BlockPos at = new BlockPos(2, 2, 2);
		helper.setBlock(at, CEBlocks.HEAT_EXCHANGER.getDefaultState());
		EveryTick.run(helper, () -> helper.<HeatExchangerBlockEntity>getBlockEntity(at)
			.reading(6));
		helper.runAtTickTime(200, () -> {
			HeatExchangerBlockEntity exchanger = helper.getBlockEntity(at);
			helper.assertTrue(exchanger.heat() > 5.5f, "it should have warmed through by now: " + exchanger.heat());
			helper.assertTrue(Math.abs(exchanger.sentHeatForTests() - exchanger.heat()) < 0.3f, "the goggles should show the heat it has, "
				+ exchanger.heat() + ", not " + exchanger.sentHeatForTests());
			helper.succeed();
		});
	}

	/**
	 * Drifts slower than a readout's step, for long enough to add up to many of them. A send is looked for after the readings: the
	 * end of a tick sends and forgets what was marked, and the supercharger is marked here, where the engine would tell it.
	 */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void theGogglesAreSentAReadingThatDriftsSlowly(GameTestHelper helper) {
		BlockPos governorAt = new BlockPos(1, 2, 2);
		BlockPos mafAt = new BlockPos(3, 2, 2);
		BlockPos carburetorAt = new BlockPos(5, 2, 2);
		BlockPos superchargerAt = new BlockPos(7, 2, 2);
		helper.setBlock(governorAt, CEBlocks.GOVERNOR.getDefaultState());
		helper.setBlock(mafAt, CEBlocks.MAF_SENSOR.getDefaultState());
		helper.setBlock(carburetorAt, CEBlocks.CARBURETOR.getDefaultState());
		helper.setBlock(superchargerAt, CEBlocks.SUPERCHARGER.getDefaultState());
		BlockPos[] parts = {governorAt, mafAt, carburetorAt, superchargerAt};
		int[] lastSent = new int[parts.length];
		EveryTick.run(helper, () -> {
			int t = (int) helper.getTick();
			helper.<GovernorBlockEntity>getBlockEntity(governorAt)
				.reading(80 + t * 0.1f, 0.5f, 80);
			helper.<MafSensorBlockEntity>getBlockEntity(mafAt)
				.reading(0.4f + t * 0.001f, 0, 0);
			helper.<CarburetorBlockEntity>getBlockEntity(carburetorAt)
				.reading(0.4f + t * 0.001f, 0, 0, false, false);
			helper.<SuperchargerBlockEntity>getBlockEntity(superchargerAt)
				.updateBlower(helper.absolutePos(governorAt), 1, 0.4f + t * 0.001f, 0);
			for (int i = 0; i < parts.length; i++)
				if (SentBlocks.marked(helper.getLevel(), helper.absolutePos(parts[i])))
					lastSent[i] = t;
			if (t == 200) {
				for (int i = 0; i < parts.length; i++)
					helper.assertTrue(t - lastSent[i] <= 25, helper.getBlockState(parts[i]) + " still drifts, but was last sent at tick " + lastSent[i]);
				helper.succeed();
			}
		});
	}

	/** Its alternator makes nothing while the batteries crank it, and must not go on making nothing once the engine is broken. */
	@GameTest(template = "empty", timeoutTicks = 500)
	public static void aBrokenEnginesAlternatorChargesForWhateverTurnsIt(GameTestHelper helper) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.<CylinderHeadBlockEntity>getBlockEntity(TestEngine.HEAD)
			.tank()
			.drain(1000, FluidAction.EXECUTE);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		helper.<BatteryBlockEntity>getBlockEntity(TestEngine.BATTERY)
			.charge(BatteryBlockEntity.CAPACITY * 0.25f);
		helper.runAtTickTime(200, () -> {
			AlternatorBlockEntity alternator = helper.getBlockEntity(TestEngine.ALTERNATOR);
			helper.assertTrue(alternator.getSpeed() != 0 && alternator.energyPerTick() == 0,
				"the batteries crank the engine, and its alternator makes nothing of them: " + alternator.getSpeed() + " RPM, "
					+ alternator.energyPerTick() + " FE");
			breakCrank(helper);
		});
		helper.runAtTickTime(260, () -> {
			helper.assertTrue(summary(helper).state() == EngineState.BROKEN, "a shaft in the crank line breaks the engine: " + summary(helper));
			BlockPos motor = new BlockPos(5, 2, 2);
			helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
				.setValue(CreativeMotorBlock.FACING, Direction.WEST));
			helper.<CreativeMotorBlockEntity>getBlockEntity(motor).generatedSpeed.setValue(64);
		});
		helper.runAtTickTime(380, () -> {
			AlternatorBlockEntity alternator = helper.getBlockEntity(TestEngine.ALTERNATOR);
			helper.assertTrue(alternator.getSpeed() != 0 && alternator.energyPerTick() > 0,
				"turned by the motor, the alternator should make energy: " + alternator.getSpeed() + " RPM, " + alternator.energyPerTick() + " FE");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 1300)
	public static void aBrokenEngineLeavesNoHeatInItsExchanger(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(EXHAUST, pipe(CEBlocks.HEAT_EXCHANGER.getDefaultState(), Direction.EAST, Direction.UP));
		helper.setBlock(EXHAUST.above(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP));
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(900, () -> {
			HeatExchangerBlockEntity exchanger = helper.getBlockEntity(EXHAUST);
			helper.assertTrue(exchanger.onEngine() && exchanger.heat() > 0.5f,
				"a firing cylinder should heat the exhaust: " + exchanger.heat() + ", " + summary(helper));
			breakCrank(helper);
		});
		helper.runAtTickTime(1050, () -> {
			EngineSummary summary = summary(helper);
			helper.assertTrue(summary != null && summary.state() == EngineState.BROKEN, "a shaft in the crank line breaks the engine: " + summary);
			helper.assertTrue(summary.firing() == 0, "and no cylinder of it fires: " + summary.firing());
			HeatExchangerBlockEntity exchanger = helper.getBlockEntity(EXHAUST);
			helper.assertTrue(exchanger.heat() == 0 && shown(helper, EXHAUST) == HeatLevel.NONE,
				"a broken engine makes no heat: " + exchanger.heat() + ", " + shown(helper, EXHAUST));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 1000)
	public static void aBrokenEnginesTurboStandsStill(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(EXHAUST, CEBlocks.TURBOCHARGER.getDefaultState()
			.setValue(TurbochargerBlock.FACING, Direction.WEST));
		helper.setBlock(EXHAUST.south(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.SOUTH));
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(600, () -> {
			TurbochargerBlockEntity turbo = helper.getBlockEntity(EXHAUST);
			helper.assertTrue(turbo.status() != null, "the turbo should be on the engine's exhaust: " + summary(helper));
			breakCrank(helper);
		});
		helper.runAtTickTime(700, () -> {
			TurbochargerBlockEntity turbo = helper.getBlockEntity(EXHAUST);
			helper.assertTrue(summary(helper).state() == EngineState.BROKEN, "a shaft in the crank line breaks the engine: " + summary(helper));
			helper.assertTrue(turbo.status() == null, "a broken engine spins no turbo: " + turbo.status());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 1000)
	public static void aBrokenEnginesRotorForgetsItsLastBurn(GameTestHelper helper) {
		TestEngine.buildRotary(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.runAtTickTime(300, () -> {
			RotorHousingBlockEntity housing = helper.getBlockEntity(TestEngine.HOUSING);
			helper.assertTrue(housing.chamber(0) != null, "the housing should be part of an engine: " + summary(helper));
			breakCrank(helper);
		});
		helper.runAtTickTime(400, () -> {
			RotorHousingBlockEntity housing = helper.getBlockEntity(TestEngine.HOUSING);
			helper.assertTrue(summary(helper).state() == EngineState.BROKEN, "a shaft in the crank line breaks the engine: " + summary(helper));
			for (int i = 0; i < 3; i++)
				helper.assertTrue(housing.chamber(i) == null, "chamber " + i + " should have nothing to show: " + housing.chamber(i));
			helper.succeed();
		});
	}

	/** A radiator saves its block as hot as it was. Loaded with no engine to say so, it is not. */
	@GameTest(template = "empty", timeoutTicks = 100)
	public static void aRadiatorLoadedHotWithoutItsEngineIsCold(GameTestHelper helper) {
		BlockPos at = new BlockPos(2, 2, 2);
		helper.setBlock(at, CEBlocks.RADIATOR.getDefaultState()
			.setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED));
		helper.runAtTickTime(20, () -> {
			helper.assertTrue(shown(helper, at) == HeatLevel.NONE, "a radiator on no engine gives no heat: " + shown(helper, at));
			helper.succeed();
		});
	}
}
