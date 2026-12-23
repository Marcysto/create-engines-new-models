package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.differential.SummingDifferentialBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEDrivelineBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Two bare crankshafts, their speeds and capacities set by hand, end against a summing differential whose output shaft
 * drives a press. The law is unit-tested ({@code DifferentialSumTest}); these check the block turns its output at the mean,
 * puts half the load on each crank, keeps the two cranks in networks of their own, and lets go when it is taken away.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SummingDifferentialGameTests {

	private static final BlockPos DIFF = new BlockPos(3, 1, 3);
	private static final BlockPos A = DIFF.west();
	private static final BlockPos B = DIFF.east();
	private static final BlockPos OUT = DIFF.north();
	private static final BlockPos PRESS = OUT.north();

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void outputTurnsAtTheMeanAndEachEngineCarriesHalf(GameTestHelper helper) {
		build(helper, 40, 80, 10, 10);
		helper.runAtTickTime(150, () -> {
			KineticBlockEntity out = helper.getBlockEntity(OUT);
			CrankshaftBlockEntity ca = helper.getBlockEntity(A);
			CrankshaftBlockEntity cb = helper.getBlockEntity(B);
			SummingDifferentialBlockEntity d = helper.getBlockEntity(DIFF);
			helper.assertTrue(Math.abs(out.getSpeed()) == 60, "The mean of 40 and 80: " + out.getSpeed() + " [A theo " + ca.getTheoreticalSpeed()
				+ " gen " + ca.getGeneratedSpeed() + " cap " + ca.publishedCapacity() + "; B theo " + cb.getTheoreticalSpeed() + " cap "
				+ cb.publishedCapacity() + "; diff gen " + d.getGeneratedSpeed() + " cap " + d.calculateAddedStressCapacity() + " theo "
				+ d.getTheoreticalSpeed() + "]");
			helper.assertTrue(!out.isOverStressed(), "Carried, not overstressed");
			CrankshaftBlockEntity a = helper.getBlockEntity(A);
			CrankshaftBlockEntity b = helper.getBlockEntity(B);
			helper.assertTrue(a.outsideLoad() > 0 && a.outsideLoad() == b.outsideLoad(),
				"Equal torque on each: " + a.outsideLoad() + " and " + b.outsideLoad());
			helper.assertTrue(a.getTheoreticalSpeed() == 40 && b.getTheoreticalSpeed() == 80,
				"The engines keep their own speeds: " + a.getTheoreticalSpeed() + " and " + b.getTheoreticalSpeed());
			helper.assertTrue(Math.abs(a.networkStress() - a.outsideLoad() * 40) < 1,
				"Each crank's network carries only its own half, at its own speed: " + a.networkStress());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void theWeakerEngineSetsWhatTheOutputCanCarry(GameTestHelper helper) {
		build(helper, 60, 60, 10, 2);
		helper.runAtTickTime(150, () -> {
			SummingDifferentialBlockEntity diff = helper.getBlockEntity(DIFF);
			helper.assertTrue(diff.calculateAddedStressCapacity() == 4, "Twice the weaker's capacity: " + diff.calculateAddedStressCapacity());
			CrankshaftBlockEntity b = helper.getBlockEntity(B);
			helper.assertTrue(b.outsideLoad() <= 2, "Never asked past what it offers: " + b.outsideLoad());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void takingTheBlockAwayLetsBothEnginesGo(GameTestHelper helper) {
		build(helper, 40, 80, 10, 10);
		helper.runAtTickTime(100, () -> {
			CrankshaftBlockEntity a = helper.getBlockEntity(A);
			helper.assertTrue(a.outsideLoad() > 0, "Loaded while it is there");
			helper.setBlock(DIFF, Blocks.AIR.defaultBlockState());
		});
		helper.runAtTickTime(110, () -> {
			CrankshaftBlockEntity a = helper.getBlockEntity(A);
			CrankshaftBlockEntity b = helper.getBlockEntity(B);
			helper.assertTrue(a.outsideLoad() == 0 && b.outsideLoad() == 0, "Both let go: " + a.outsideLoad() + ", " + b.outsideLoad());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aStoppedEngineHalvesTheOutput(GameTestHelper helper) {
		build(helper, 0, 80, 10, 10);
		helper.runAtTickTime(150, () -> {
			KineticBlockEntity out = helper.getBlockEntity(OUT);
			helper.assertTrue(Math.abs(out.getSpeed()) == 40, "Half of 80: " + out.getSpeed());
			helper.succeed();
		});
	}

	/** The differential joins loads, not gearing: the two engines it sums are not one coupled engine. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void theTwoEnginesAreNotReportedAsGearedTogether(GameTestHelper helper) {
		build(helper, 40, 80, 10, 10);
		helper.runAtTickTime(150, () -> {
			var layoutA = com.createengines.engine.topology.EngineScanner.scan(helper.getLevel(), helper.absolutePos(A));
			helper.assertTrue(layoutA != null && layoutA.lines() == 1,
				"A alone: " + (layoutA == null ? "none" : layoutA.lines() + " lines"));
			var layoutB = com.createengines.engine.topology.EngineScanner.scan(helper.getLevel(), helper.absolutePos(B));
			helper.assertTrue(layoutB != null && layoutB.lines() == 1,
				"B alone: " + (layoutB == null ? "none" : layoutB.lines() + " lines"));
			helper.succeed();
		});
	}

	/** The crank at a side is usually not its engine's primary; the rating still has to reach the output. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aSideCrankThatIsNotThePrimaryStillCarriesItsEnginesRating(GameTestHelper helper) {
		build(helper, 60, 60, 10, 10);
		BlockPos far = A.west();
		helper.setBlock(far, crank());
		CrankshaftBlockEntity primary = helper.getBlockEntity(far);
		CrankshaftBlockEntity side = helper.getBlockEntity(A);
		// The old side crank gives up its figures; the one beyond it is the engine's primary
		side.holdForTests(0, 0);
		side.setPrimary(helper.absolutePos(far), 1);
		primary.holdForTests(60, 10);
		helper.runAtTickTime(150, () -> {
			SummingDifferentialBlockEntity diff = helper.getBlockEntity(DIFF);
			helper.assertTrue(diff.calculateAddedStressCapacity() == 20,
				"Twice the weaker's capacity, read from the primary: " + diff.calculateAddedStressCapacity());
			helper.assertTrue(primary.outsideLoad() > 0, "The primary carries the load: " + primary.outsideLoad());
			helper.succeed();
		});
	}

	/** A real running engine, not a held crank: its crank's end against the differential turns the output. */
	@GameTest(template = "empty", timeoutTicks = 900)
	public static void aRealEngineTurnsTheOutput(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockPos diff = new BlockPos(4, 2, 2);
		BlockPos out = diff.north();
		helper.setBlock(new BlockPos(5, 2, 2), Blocks.AIR.defaultBlockState());
		helper.setBlock(diff, CEDrivelineBlocks.SUMMING_DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, Direction.NORTH)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
		helper.setBlock(out, AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Z));
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR.defaultBlockState()));
		helper.runAtTickTime(700, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			KineticBlockEntity shaft = helper.getBlockEntity(out);
			SummingDifferentialBlockEntity d = helper.getBlockEntity(diff);
			helper.assertTrue(Math.abs(crank.getSpeed()) >= 20, "The engine runs: " + crank.getSpeed());
			helper.assertTrue(Math.abs(shaft.getSpeed()) > 0, "The output turns: " + shaft.getSpeed() + " [crank theo "
				+ crank.getTheoreticalSpeed() + " cap " + crank.publishedCapacity() + "; diff gen " + d.getGeneratedSpeed() + " theo "
				+ d.getTheoreticalSpeed() + " speed " + d.getSpeed() + "]");
			helper.succeed();
		});
	}

	/** A plain shaft driven by a motor is an input too, not only a crankshaft: the output turns at the mean of its speed and the crank's. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aPlainShaftIsAnInputToo(GameTestHelper helper) {
		build(helper, 40, 80, 10, 10);
		helper.setBlock(A, AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X));
		helper.setBlock(A.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.EAST));
		helper.runAtTickTime(150, () -> {
			KineticBlockEntity out = helper.getBlockEntity(OUT);
			KineticBlockEntity shaft = helper.getBlockEntity(A);
			float expected = (Math.abs(shaft.getTheoreticalSpeed()) + 80) / 2;
			helper.assertTrue(shaft.getTheoreticalSpeed() != 0, "The motor turns the shaft");
			helper.assertTrue(Math.abs(Math.abs(out.getSpeed()) - expected) < 0.01f,
				"The mean of the shaft and the crank: " + out.getSpeed() + " vs " + expected);
			helper.succeed();
		});
	}

	/** It looks at its inputs twice a second, and with nothing changed that is no reason to send anything. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aSteadyOutputSendsNothing(GameTestHelper helper) {
		build(helper, 40, 80, 10, 10);
		int[] sent = new int[2];
		EveryTick.run(helper, () -> {
			long t = helper.getTick();
			if (t < 150)
				return;
			if (t == 200) {
				CrankshaftBlockEntity a = helper.getBlockEntity(A);
				helper.assertTrue(a.outsideLoad() > 0, "loaded, or this proves nothing");
				helper.assertTrue(sent[0] == 0, "nothing changed, but it was sent " + sent[0] + " times in 50 ticks");
				a.holdForTests(40, 1);
			}
			if (SentBlocks.marked(helper.getLevel(), helper.absolutePos(DIFF)))
				sent[t < 200 ? 0 : 1]++;
			if (t == 230) {
				helper.assertTrue(sent[1] > 0, "a weaker engine changes what it shows, which is sent");
				helper.succeed();
			}
		});
	}

	private static void build(GameTestHelper helper, float speedA, float speedB, float capacityA, float capacityB) {
		helper.setBlock(DIFF, CEDrivelineBlocks.SUMMING_DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, Direction.NORTH)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
		helper.setBlock(A, crank());
		helper.setBlock(B, crank());
		helper.setBlock(OUT, AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Z));
		helper.setBlock(PRESS, AllBlocks.MECHANICAL_PRESS.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		CrankshaftBlockEntity a = helper.getBlockEntity(A);
		CrankshaftBlockEntity b = helper.getBlockEntity(B);
		// A lone crank's engine controller would send it to a stop every tick, so the cranks are held at these figures
		a.holdForTests(speedA, capacityA);
		b.holdForTests(speedB, capacityB);
	}

	private static BlockState crank() {
		return CEBlocks.CRANKSHAFT.getDefaultState()
			.setValue(CrankshaftBlock.AXIS, Axis.X);
	}
}
