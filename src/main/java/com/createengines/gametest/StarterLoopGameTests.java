package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.starter.StarterBlock;
import com.createengines.content.starter.StarterBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A starter never keeps an engine turning on engine output that no fuel is behind. Test engines as in {@link EngineGameTests}. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class StarterLoopGameTests {

	/** On the west face of the gearbox under the starter: the drive that spins a looped engine up. */
	private static final BlockPos KICK = new BlockPos(0, 0, 2);
	/** The second engine's corner. */
	private static final BlockPos SECOND = new BlockPos(0, 0, 4);

	@GameTest(template = "empty", timeoutTicks = 1200)
	public static void aDryEngineStopsThoughItsOutputTurnsItsStarter(GameTestHelper helper) {
		loopStops(helper, CEBlocks.STARTER.getDefaultState());
	}

	@GameTest(template = "empty", timeoutTicks = 1200)
	public static void aDryEngineStopsThoughItsOutputTurnsItsHeavyStarter(GameTestHelper helper) {
		loopStops(helper, CEBlocks.HEAVY_STARTER.getDefaultState());
	}

	private static void loopStops(GameTestHelper helper, BlockState starter) {
		buildSingleCylinder(helper, false);
		loop(helper, starter);
		helper.runAtTickTime(200, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			helper.assertTrue(crank.getTheoreticalSpeed() != 0, "The motor should be turning the engine");
			helper.setBlock(KICK, Blocks.AIR);
		});
		helper.runAtTickTime(1100, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			StarterBlockEntity be = helper.getBlockEntity(STARTER);
			helper.assertTrue(crank.getTheoreticalSpeed() == 0 && crank.getGeneratedSpeed() == 0 && be.getTheoreticalSpeed() == 0,
				"With no fuel and no outside drive the loop should have run down: " + crank.getTheoreticalSpeed());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 600)
	public static void aLoopedStarterStillTurnsASparkEngineFromItsBatteries(GameTestHelper helper) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.ALTERNATOR, Blocks.AIR);
		((CylinderHeadBlockEntity) helper.getBlockEntity(HEAD)).tank()
			.drain(1000, FluidAction.EXECUTE);
		((BatteryBlockEntity) helper.getBlockEntity(TestEngine.BATTERY)).charge(BatteryBlockEntity.CAPACITY);
		loop(helper, CEBlocks.STARTER.getDefaultState());
		helper.setBlock(KICK, Blocks.AIR);
		helper.runAtTickTime(100, () -> {
			StarterBlockEntity starter = helper.getBlockEntity(STARTER);
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			helper.assertTrue(starter.isUnfed() && starter.isElectric() && crank.getTheoreticalSpeed() != 0,
				"Its own output is no input, so the batteries turn it: unfed " + starter.isUnfed() + ", electric "
					+ starter.isElectric() + ", crank " + crank.getTheoreticalSpeed());
			helper.succeed();
		});
	}

	/**
	 * A spark engine's starter geared onto the engine's own crank, turned by the batteries alone: the stress on the line stays
	 * what the engine's own drag is (it once climbed for ever, to tens of digits), and when the bank goes flat the engine stops.
	 */
	@GameTest(template = "empty", timeoutTicks = 1500)
	public static void aStarterLoopedOnItsOwnCrankDoesNotRunAwayAndStopsWhenTheBankIsFlat(GameTestHelper helper) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(TestEngine.ALTERNATOR, Blocks.AIR);
		((CylinderHeadBlockEntity) helper.getBlockEntity(HEAD)).tank()
			.drain(1000, FluidAction.EXECUTE);
		((BatteryBlockEntity) helper.getBlockEntity(TestEngine.BATTERY)).charge(BatteryBlockEntity.CAPACITY);
		loop(helper, CEBlocks.STARTER.getDefaultState());
		helper.setBlock(KICK, Blocks.AIR);
		for (int t = 100; t <= 1400; t += 100) {
			int at = t;
			helper.runAtTickTime(at, () -> {
				CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
				helper.assertTrue(crank.networkStress() < 4000,
					"The starter's drag must not feed itself: " + crank.networkStress() + " SU at tick " + at);
				if (at == 1400) {
					helper.assertTrue(crank.getTheoreticalSpeed() == 0,
						"A flat bank should have stopped the engine: " + crank.getTheoreticalSpeed());
					helper.succeed();
				}
			});
		}
	}

	/**
	 * A dry spark engine turned by its starter on the batteries, with its own alternator on the crank: the alternator once made about
	 * three times what the starter drew, so the bank filled and the engine turned for ever. It must make nothing, and the bank runs down.
	 */
	@GameTest(template = "empty", timeoutTicks = 1500)
	public static void anAlternatorOnABatteryCrankedDryEngineMakesNoCharge(GameTestHelper helper) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		((CylinderHeadBlockEntity) helper.getBlockEntity(HEAD)).tank()
			.drain(1000, FluidAction.EXECUTE);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		BatteryBlockEntity battery = helper.getBlockEntity(TestEngine.BATTERY);
		battery.charge(BatteryBlockEntity.CAPACITY * 0.25f);
		float[] start = new float[1];
		helper.runAtTickTime(100, () -> start[0] = battery.charge());
		for (int t = 200; t <= 1400; t += 200) {
			int at = t;
			helper.runAtTickTime(at, () -> {
				CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
				helper.assertTrue(battery.charge() <= start[0] + 0.01f,
					"Cranking on the batteries must not charge them: " + battery.charge() + " from " + start[0] + " at tick " + at);
				if (at == 1400) {
					helper.assertTrue(crank.getTheoreticalSpeed() == 0,
						"The bank should have run down and stopped the engine: " + crank.getTheoreticalSpeed() + ", charge " + battery.charge());
					helper.succeed();
				}
			});
		}
	}

	@GameTest(template = "empty_large", timeoutTicks = 1600)
	public static void aStarterCranksFromAnotherEngineOnlyWhileThatOneRuns(GameTestHelper helper) {
		buildSingleCylinder(helper, false);
		TestEngine.build(helper.getLevel(), helper.absolutePos(SECOND), false);
		// The first engine's output, down and across to the second one's starter
		gearbox(helper, new BlockPos(4, 2, 2), Axis.Z);
		shaft(helper, new BlockPos(4, 1, 2), Axis.Y);
		gearbox(helper, new BlockPos(4, 0, 2), Axis.X);
		for (int z = 3; z <= 5; z++)
			shaft(helper, new BlockPos(4, 0, z), Axis.Z);
		gearbox(helper, new BlockPos(4, 0, 6), Axis.Y);
		for (int x = 2; x <= 3; x++)
			shaft(helper, new BlockPos(x, 0, 6), Axis.X);
		gearbox(helper, SECOND.offset(TestEngine.MOTOR), Axis.Z);
		BlockPos secondStarter = SECOND.offset(STARTER);
		BlockPos secondCrank = SECOND.offset(PRIMARY);

		helper.runAtTickTime(200, () -> {
			StarterBlockEntity starter = helper.getBlockEntity(secondStarter);
			CrankshaftBlockEntity crank = helper.getBlockEntity(secondCrank);
			helper.assertTrue(starter.getTheoreticalSpeed() != 0, "The cranked first engine should turn the second starter's input");
			helper.assertTrue(starter.isUnfed() && crank.getTheoreticalSpeed() == 0,
				"A dry engine's output cranks nothing: unfed " + starter.isUnfed() + ", second " + crank.getTheoreticalSpeed());
			((CylinderHeadBlockEntity) helper.getBlockEntity(HEAD)).tank()
				.fill(new FluidStack(CEFluids.DIESEL.get()
					.getSource(), 250), FluidAction.EXECUTE);
		});
		helper.runAtTickTime(500, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(900, () -> {
			StarterBlockEntity starter = helper.getBlockEntity(secondStarter);
			CrankshaftBlockEntity crank = helper.getBlockEntity(secondCrank);
			helper.assertTrue(!starter.isUnfed() && crank.getTheoreticalSpeed() != 0,
				"A running engine cranks another: unfed " + starter.isUnfed() + ", second " + crank.getTheoreticalSpeed()
					+ ", first " + summary(helper));
			helper.succeed();
		});
	}

	/** Gears the engine's output back under its starter, with a creative motor on the end to spin it up. */
	private static void loop(GameTestHelper helper, BlockState starter) {
		helper.setBlock(STARTER, starter.setValue(StarterBlock.FACING, Direction.UP));
		gearbox(helper, TestEngine.MOTOR, Axis.Z);
		for (int x = 2; x <= 3; x++)
			shaft(helper, new BlockPos(x, 0, 2), Axis.X);
		gearbox(helper, new BlockPos(4, 0, 2), Axis.Z);
		shaft(helper, new BlockPos(4, 1, 2), Axis.Y);
		gearbox(helper, new BlockPos(4, 2, 2), Axis.Z);
		helper.setBlock(KICK, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.EAST));
		((CreativeMotorBlockEntity) helper.getBlockEntity(KICK)).generatedSpeed.setValue(TestEngine.MOTOR_RPM);
	}

	/** A gearbox turns the shafts on the four faces that are not along {@code axis}. */
	private static void gearbox(GameTestHelper helper, BlockPos pos, Axis axis) {
		set(helper, pos, AllBlocks.GEARBOX.getDefaultState(), axis);
	}

	private static void shaft(GameTestHelper helper, BlockPos pos, Axis axis) {
		set(helper, pos, AllBlocks.SHAFT.getDefaultState(), axis);
	}

	private static void set(GameTestHelper helper, BlockPos pos, BlockState state, Axis axis) {
		helper.setBlock(pos, state.setValue(BlockStateProperties.AXIS, axis));
	}
}
