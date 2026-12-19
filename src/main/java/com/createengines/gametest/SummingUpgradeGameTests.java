package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.differential.SummingDifferentialBlockEntity;
import com.createengines.engine.sim.DifferentialSum;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEDrivelineBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The summing differential's torque bias dial, overrun clutch and load-sharing readout, on held cranks (the law is in
 * {@code DifferentialSumTest}) and against a real engine.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class SummingUpgradeGameTests {

	private static final BlockPos DIFF = new BlockPos(3, 1, 3);
	private static final BlockPos A = DIFF.west();
	private static final BlockPos B = DIFF.east();
	private static final BlockPos OUT = DIFF.north();

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void theBiasDialMovesTheLoadAndTheCapacity(GameTestHelper helper) {
		build(helper, 60, 60, 14, 6);
		SummingDifferentialBlockEntity d = helper.getBlockEntity(DIFF);
		helper.assertTrue(d.biasDial.getValue() == 50 && d.clutchDial.getValue() == 0, "Defaults are today's behaviour");
		d.biasDial.setValue(70);
		helper.runAtTickTime(150, () -> {
			CrankshaftBlockEntity a = helper.getBlockEntity(A);
			CrankshaftBlockEntity b = helper.getBlockEntity(B);
			helper.assertTrue(Math.abs(d.calculateAddedStressCapacity() - 20) < 0.01f,
				"14 / 0.7 and 6 / 0.3 are both 20: " + d.calculateAddedStressCapacity());
			helper.assertTrue(a.outsideLoad() > 0 && b.outsideLoad() > 0, "Both carry something");
			helper.assertTrue(Math.abs(a.outsideLoad() / (a.outsideLoad() + b.outsideLoad()) - 0.7) < 0.01,
				"A carries 70%: " + a.outsideLoad() + " and " + b.outsideLoad());
			helper.assertTrue(Math.abs(d.shareShown(Direction.AxisDirection.NEGATIVE) - 0.7f) < 0.01f, "The readout agrees");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void theClutchDropsASlowEngineAndTakesItBack(GameTestHelper helper) {
		build(helper, 30, 80, 10, 10);
		SummingDifferentialBlockEntity d = helper.getBlockEntity(DIFF);
		d.clutchDial.setValue(1);
		helper.runAtTickTime(100, () -> {
			KineticBlockEntity out = helper.getBlockEntity(OUT);
			CrankshaftBlockEntity a = helper.getBlockEntity(A);
			CrankshaftBlockEntity b = helper.getBlockEntity(B);
			helper.assertTrue(d.dropped() == DifferentialSum.Dropped.A, "A is dropped: " + d.dropped());
			helper.assertTrue(Math.abs(Math.abs(out.getSpeed()) - 80) < 0.5f, "The output turns at the running engine's speed: " + out.getSpeed());
			helper.assertTrue(a.outsideLoad() == 0 && b.outsideLoad() > 0, "Only B is loaded: " + a.outsideLoad() + ", " + b.outsideLoad());
			helper.assertTrue(d.shareShown(Direction.AxisDirection.NEGATIVE) == 0 && d.shareShown(Direction.AxisDirection.POSITIVE) == 1,
				"The readout says so");
			a.holdForTests(70, 10);
		});
		helper.runAtTickTime(200, () -> {
			helper.assertTrue(d.dropped() == DifferentialSum.Dropped.NONE, "Picked up again at 70/80: " + d.dropped());
			KineticBlockEntity out = helper.getBlockEntity(OUT);
			helper.assertTrue(Math.abs(Math.abs(out.getSpeed()) - 75) < 0.5f, "The mean again: " + out.getSpeed());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void withTheClutchOffAStoppedEngineStillHalvesTheOutput(GameTestHelper helper) {
		build(helper, 0, 80, 10, 10);
		helper.runAtTickTime(150, () -> {
			SummingDifferentialBlockEntity d = helper.getBlockEntity(DIFF);
			KineticBlockEntity out = helper.getBlockEntity(OUT);
			helper.assertTrue(d.dropped() == DifferentialSum.Dropped.NONE, "Nothing dropped with the clutch off");
			helper.assertTrue(Math.abs(Math.abs(out.getSpeed()) - 40) < 0.5f, "Half of 80: " + out.getSpeed());
			helper.succeed();
		});
	}

	/** A real engine on one side, a stopped crank on the other, clutch on: the output follows the engine instead of halving. */
	@GameTest(template = "empty", timeoutTicks = 900)
	public static void aRealEngineAgainstAStoppedPartnerWithTheClutch(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockPos diff = new BlockPos(4, 2, 2);
		BlockPos out = diff.north();
		helper.setBlock(new BlockPos(5, 2, 2), crank());
		CrankshaftBlockEntity partner = helper.getBlockEntity(new BlockPos(5, 2, 2));
		partner.holdForTests(0, 10);
		helper.setBlock(diff, CEDrivelineBlocks.SUMMING_DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, Direction.NORTH)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
		helper.setBlock(out, AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Z));
		SummingDifferentialBlockEntity d = helper.getBlockEntity(diff);
		d.clutchDial.setValue(1);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR.defaultBlockState()));
		helper.runAtTickTime(700, () -> {
			CrankshaftBlockEntity engine = helper.getBlockEntity(TestEngine.PRIMARY);
			KineticBlockEntity shaft = helper.getBlockEntity(out);
			helper.assertTrue(Math.abs(engine.getSpeed()) >= 20, "The engine runs: " + engine.getSpeed());
			helper.assertTrue(d.dropped() == DifferentialSum.Dropped.B, "The stopped partner is dropped: " + d.dropped());
			// The engine's speed moves between looks; halved (the clutch off) would be far below this
			helper.assertTrue(Math.abs(Math.abs(shaft.getSpeed()) - Math.abs(engine.getTheoreticalSpeed())) < 0.2f * Math.abs(engine.getTheoreticalSpeed()),
				"The output turns at the engine's speed: " + shaft.getSpeed() + " vs " + engine.getTheoreticalSpeed());
			helper.succeed();
		});
	}

	/** Both dials and a dropped engine survive a save: at 56 against 80 (between the two thresholds) it stays dropped. */
	@GameTest(template = "empty", timeoutTicks = 400)
	public static void theDialsAndADroppedEngineSurviveASaveAndReload(GameTestHelper helper) {
		build(helper, 30, 80, 10, 10);
		SummingDifferentialBlockEntity first = helper.getBlockEntity(DIFF);
		first.biasDial.setValue(65);
		first.clutchDial.setValue(1);
		helper.runAtTickTime(100, () -> {
			helper.assertTrue(first.dropped() == DifferentialSum.Dropped.A, "A is dropped: " + first.dropped());
			((CrankshaftBlockEntity) helper.getBlockEntity(A)).holdForTests(56, 10);
		});
		helper.runAtTickTime(150, () -> {
			var registries = helper.getLevel()
				.registryAccess();
			var saved = first.saveWithFullMetadata(registries);
			var loaded = BlockEntity.loadStatic(helper.absolutePos(DIFF), first.getBlockState(), saved, registries);
			helper.getLevel()
				.removeBlockEntity(helper.absolutePos(DIFF));
			helper.getLevel()
				.setBlockEntity(loaded);
		});
		helper.runAtTickTime(250, () -> {
			SummingDifferentialBlockEntity d = helper.getBlockEntity(DIFF);
			KineticBlockEntity out = helper.getBlockEntity(OUT);
			helper.assertTrue(d != first, "A new block entity");
			helper.assertTrue(d.biasDial.getValue() == 65 && d.clutchDial.getValue() == 1,
				"The dials: " + d.biasDial.getValue() + ", " + d.clutchDial.getValue());
			helper.assertTrue(d.dropped() == DifferentialSum.Dropped.A, "Still dropped: " + d.dropped());
			helper.assertTrue(Math.abs(Math.abs(out.getSpeed()) - 80) < 0.5f, "Still on B: " + out.getSpeed());
			helper.succeed();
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
		helper.setBlock(OUT.north(), AllBlocks.MECHANICAL_PRESS.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
		CrankshaftBlockEntity a = helper.getBlockEntity(A);
		CrankshaftBlockEntity b = helper.getBlockEntity(B);
		a.holdForTests(speedA, capacityA);
		b.holdForTests(speedB, capacityB);
	}

	private static net.minecraft.world.level.block.state.BlockState crank() {
		return CEBlocks.CRANKSHAFT.getDefaultState()
			.setValue(CrankshaftBlock.AXIS, Axis.X);
	}
}
