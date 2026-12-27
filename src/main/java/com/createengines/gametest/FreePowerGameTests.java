package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.PRESS;
import static com.createengines.gametest.EngineRigs.alongX;

import com.createengines.CreateEngines;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEDrivelineBlocks;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Ways to get more out of an engine than it makes, or to get it without the engine working for it. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class FreePowerGameTests {

	private static final BlockPos DIFF = new BlockPos(3, 1, 3);

	/** A differential at each end of one crankshaft: between them they take no more than the engine is rated for. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void twoDifferentialsOnOneEngineTakeItsRatingOnce(GameTestHelper helper) {
		differential(helper, DIFF.west());
		differential(helper, DIFF.east());
		press(helper, DIFF.west());
		press(helper, DIFF.east());
		CrankshaftBlockEntity shared = crank(helper, DIFF, 40, 6);
		crank(helper, DIFF.west(2), 40, 1000);
		crank(helper, DIFF.east(2), 40, 1000);
		helper.runAtTickTime(200, () -> {
			helper.assertTrue(shared.outsideLoad() > 0 && shared.outsideLoad() <= 6 && !shared.isOverStressed(),
				"Rated 6 per RPM, asked " + shared.outsideLoad());
			helper.succeed();
		});
	}

	/** An engine driving a press of its own lends a differential only what is left. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void anEngineBusyOnItsOwnLineLendsOnlyTheRest(GameTestHelper helper) {
		differential(helper, DIFF);
		press(helper, DIFF);
		CrankshaftBlockEntity a = crank(helper, DIFF.west(), 40, 10);
		crank(helper, DIFF.east(), 40, 1000);
		helper.setBlock(DIFF.west(2), AllBlocks.MECHANICAL_PRESS.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
		helper.runAtTickTime(200, () -> {
			helper.assertTrue(!a.isOverStressed() && a.networkStress() <= 10 * 40 + 0.5f,
				"Rated 400 SU, asked " + a.networkStress());
			helper.succeed();
		});
	}

	/** A load there for one tick, between two looks at the engines, is still charged to them. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aPulsedLoadIsNotFree(GameTestHelper helper) {
		differential(helper, DIFF);
		helper.setBlock(DIFF.north(), shaft(Axis.Z));
		CrankshaftBlockEntity a = crank(helper, DIFF.west(), 40, 100);
		crank(helper, DIFF.east(), 40, 100);
		boolean[] charged = new boolean[4];
		for (int i = 0; i < charged.length; i++) {
			// A tick further round the look each time, so no one phase of it decides the test
			int at = 100 + i * 33;
			int pulse = i;
			helper.runAtTickTime(at, () -> helper.setBlock(DIFF.north(2), AllBlocks.MECHANICAL_PRESS.getDefaultState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)));
			helper.runAtTickTime(at + 1, () -> helper.setBlock(DIFF.north(2), Blocks.AIR.defaultBlockState()));
			for (int after = 1; after <= 12; after++)
				helper.runAtTickTime(at + after, () -> charged[pulse] |= a.outsideLoad() > 0);
		}
		helper.runAtTickTime(250, () -> {
			for (int i = 0; i < charged.length; i++)
				helper.assertTrue(charged[i], "Pulse " + i + " was never charged to the engine");
			helper.succeed();
		});
	}

	/**
	 * A dry engine cranked from its batteries carries pumps to start it. An alternator further along its line is not one:
	 * it would make charge and Forge Energy out of the batteries' own, several times what the starter draws.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void anAlternatorOnABatteryCrankedLineMakesNothing(GameTestHelper helper) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		((CylinderHeadBlockEntity) helper.getBlockEntity(TestEngine.HEAD)).tank()
			.drain(1000, FluidAction.EXECUTE);
		helper.setBlock(TestEngine.ALTERNATOR, Blocks.AIR);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		((BatteryBlockEntity) helper.getBlockEntity(TestEngine.BATTERY)).charge(BatteryBlockEntity.CAPACITY);
		// Past a gearbox the engine no longer counts an alternator beside the line as its own
		helper.setBlock(PRESS, AllBlocks.GEARBOX.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Y));
		helper.setBlock(PRESS.east(), alongX(AllBlocks.SHAFT.getDefaultState()));
		BlockPos alternator = PRESS.east(2);
		helper.setBlock(alternator, alongX(CEBlocks.ALTERNATOR.getDefaultState()));
		helper.setBlock(alternator.above(), CEBlocks.BATTERY.getDefaultState());
		helper.runAtTickTime(300, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			helper.assertTrue(crank.getTheoreticalSpeed() != 0, "The batteries should be cranking the engine");
			BatteryBlockEntity far = helper.getBlockEntity(alternator.above());
			helper.assertTrue(far.charge() == 0, "Charged from the batteries' own cranking: " + far.charge());
			helper.succeed();
		});
	}

	/** A packed engine works for the load on its shaft, as the same engine built in the world does. */
	@GameTest(template = "empty_large", batch = "pack-block", timeoutTicks = 800)
	public static void aPackedEngineFeelsTheLoadOnItsShaft(GameTestHelper helper) {
		BlockPos at = new BlockPos(12, 2, 2);
		helper.setBlock(at, CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.EAST));
		PackedEngineBlockEntity pack = (PackedEngineBlockEntity) helper.getBlockEntity(at);
		pack.pack(PackedEngineGameTests.design(helper), PackSize.HALF);
		Direction face = helper.getBlockState(at)
			.getValue(DirectionalKineticBlock.FACING);
		helper.setBlock(at.relative(face), AllBlocks.SHAFT.getDefaultState()
			.setValue(RotatedPillarKineticBlock.AXIS, face.getAxis()));
		helper.setBlock(at.relative(face, 2), AllBlocks.ENCASED_FAN.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, face));
		PackRigs.starter(helper, pack, TestEngine.MOTOR_RPM);
		helper.runAtTickTime(500, () -> {
			helper.assertTrue(pack.summary() != null && pack.getSpeed() != 0 && !pack.isOverStressed(),
				"The pack should be driving the fan: " + pack.summary());
			helper.assertTrue(pack.summary()
				.loadTorque() > 0, "The fan's load should reach the engine: " + pack.summary());
			helper.succeed();
		});
	}

	private static BlockState shaft(Axis axis) {
		return AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, axis);
	}

	/** A differential with its output north. */
	private static void differential(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at, CEDrivelineBlocks.SUMMING_DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, Direction.NORTH)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
	}

	/** A shaft and a press on a differential's output. */
	private static void press(GameTestHelper helper, BlockPos diff) {
		helper.setBlock(diff.north(), shaft(Axis.Z));
		helper.setBlock(diff.north(2), AllBlocks.MECHANICAL_PRESS.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
	}

	/** A crank held at a speed and capacity: a lone crank's engine controller would send it to a stop. */
	private static CrankshaftBlockEntity crank(GameTestHelper helper, BlockPos at, float speed, float capacity) {
		helper.setBlock(at, CEBlocks.CRANKSHAFT.getDefaultState()
			.setValue(CrankshaftBlock.AXIS, Axis.X));
		CrankshaftBlockEntity crank = helper.getBlockEntity(at);
		crank.holdForTests(speed, capacity);
		return crank;
	}
}
