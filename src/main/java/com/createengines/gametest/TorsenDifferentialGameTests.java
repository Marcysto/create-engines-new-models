package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.differential.TorsenDifferentialBlockEntity;
import com.createengines.engine.sim.DifferentialSplit;
import com.createengines.registry.CEDrivelineBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The torque-sensing differential on the same rig as {@link DifferentialGameTests}: a motor from the north, a press on each
 * output. The law is unit-tested ({@code TorsenSplitTest}); these check the block follows it with loads that change, and
 * that the dial and the redstone lock are as on the Differential.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class TorsenDifferentialGameTests {

	private static final int SPEED = 64;
	private static final BlockPos MOTOR = new BlockPos(3, 1, 1);
	private static final BlockPos INPUT = new BlockPos(3, 1, 2);
	private static final BlockPos DIFF = new BlockPos(3, 1, 3);
	private static final BlockPos LEFT = DIFF.west();
	private static final BlockPos RIGHT = DIFF.east();
	private static final BlockPos LEFT_PRESS = LEFT.west();
	private static final BlockPos RIGHT_PRESS = RIGHT.east();

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void equalLoadsStayLocked(GameTestHelper helper) {
		build(helper, true, true);
		helper.runAtTickTime(80, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED, "Both sides at the input: " + speeds(helper));
			helper.assertTrue(diff(helper).comparatorSignal() == 0, "No slip, no signal: " + diff(helper).comparatorSignal());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aSideThatLosesItsLoadIsLetGoAndTakenBackWhenLoaded(GameTestHelper helper) {
		build(helper, true, true);
		helper.runAtTickTime(60, () -> helper.setBlock(RIGHT_PRESS, Blocks.AIR.defaultBlockState()));
		helper.runAtTickTime(200, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, RIGHT) == SPEED * DifferentialSplit.MOST, "The unloaded side at twice: " + speeds(helper));
			helper.assertTrue(speed(helper, LEFT) == SPEED * DifferentialSplit.CREEP, "The loaded side creeps: " + speeds(helper));
			helper.assertTrue(diff(helper).comparatorSignal() == 15, "Full slip reads 15: " + diff(helper).comparatorSignal());
			helper.setBlock(RIGHT_PRESS, press());
		});
		helper.runAtTickTime(290, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED, "Locked again: " + speeds(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void redstoneLocksItWhateverTheLoads(GameTestHelper helper) {
		build(helper, true, false);
		helper.runAtTickTime(100, () -> {
			helper.assertTrue(speed(helper, RIGHT) > SPEED, "Unlocked, the free side spins up: " + speeds(helper));
			helper.setBlock(DIFF.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAtTickTime(180, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED, "Locked: " + speeds(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void theDialIsTheBiasRatioAndIsSaved(GameTestHelper helper) {
		build(helper, true, true);
		helper.runAtTickTime(10, () -> {
			TorsenDifferentialBlockEntity be = diff(helper);
			helper.assertTrue(be.lockDial.getValue() == TorsenDifferentialBlockEntity.DEFAULT_DIAL, "Default 3:1: " + be.lockDial.getValue());
			helper.assertTrue(be.biasRatio() == 3, "Ratio 3: " + be.biasRatio());
			be.lockDial.setValue(45);
			helper.assertTrue(be.biasRatio() == 4.5, "Ratio 4.5: " + be.biasRatio());
			CompoundTag saved = be.saveWithoutMetadata(helper.getLevel()
				.registryAccess());
			BlockPos spare = new BlockPos(6, 1, 1);
			helper.setBlock(spare, torsen());
			TorsenDifferentialBlockEntity other = helper.getBlockEntity(spare);
			other.loadWithComponents(saved, helper.getLevel()
				.registryAccess());
			helper.assertTrue(other.lockDial.getValue() == 45, "The dial is saved: " + other.lockDial.getValue());
			helper.succeed();
		});
	}

	private static void build(GameTestHelper helper, boolean leftLoad, boolean rightLoad) {
		helper.setBlock(MOTOR, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.SOUTH));
		helper.setBlock(INPUT, shaft(Axis.Z));
		helper.setBlock(DIFF, torsen());
		helper.setBlock(LEFT, shaft(Axis.X));
		helper.setBlock(RIGHT, shaft(Axis.X));
		if (leftLoad)
			helper.setBlock(LEFT_PRESS, press());
		if (rightLoad)
			helper.setBlock(RIGHT_PRESS, press());
		CreativeMotorBlockEntity motor = helper.getBlockEntity(MOTOR);
		motor.generatedSpeed.setValue(SPEED);
	}

	private static BlockState torsen() {
		return CEDrivelineBlocks.TORSEN_DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, Direction.NORTH)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true);
	}

	private static BlockState shaft(Axis axis) {
		return AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, axis);
	}

	private static BlockState press() {
		return AllBlocks.MECHANICAL_PRESS.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
	}

	private static TorsenDifferentialBlockEntity diff(GameTestHelper helper) {
		helper.assertTrue(helper.getBlockState(DIFF)
			.is(CEDrivelineBlocks.TORSEN_DIFFERENTIAL.get()), "The differential was destroyed");
		return helper.getBlockEntity(DIFF);
	}

	private static void intact(GameTestHelper helper) {
		diff(helper);
		for (BlockPos at : new BlockPos[] {INPUT, LEFT, RIGHT})
			helper.assertTrue(helper.getBlockState(at)
				.getBlock() != Blocks.AIR, "A shaft was destroyed at " + at);
	}

	private static float speed(GameTestHelper helper, BlockPos at) {
		return helper.getBlockEntity(at) instanceof KineticBlockEntity be ? Math.abs(be.getSpeed()) : -1;
	}

	private static String speeds(GameTestHelper helper) {
		return "left " + speed(helper, LEFT) + ", right " + speed(helper, RIGHT);
	}
}
