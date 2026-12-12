package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.differential.CentreDifferentialBlockEntity;
import com.createengines.content.differential.DifferentialBlockEntity;
import com.createengines.content.differential.SteeringDifferentialBlockEntity;
import com.createengines.registry.CEDrivelineBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.tterrag.registrate.util.entry.BlockEntry;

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
 * The Centre and Steering Differentials on {@link TorsenDifferentialGameTests}' rig: a motor from the north, outputs west
 * and east. The laws are unit-tested ({@code DrivelineSplitTest}).
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class VehicleDifferentialGameTests {

	private static final int SPEED = 64;
	private static final BlockPos MOTOR = new BlockPos(3, 1, 1);
	private static final BlockPos INPUT = new BlockPos(3, 1, 2);
	private static final BlockPos DIFF = new BlockPos(3, 1, 3);
	private static final BlockPos LEFT = DIFF.west();
	private static final BlockPos RIGHT = DIFF.east();

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void theTorqueSplitMovesSpeedBetweenEqualLoads(GameTestHelper helper) {
		build(helper, CEDrivelineBlocks.CENTRE_DIFFERENTIAL);
		helper.setBlock(LEFT.west(), press());
		helper.setBlock(RIGHT.east(), press());
		helper.runAtTickTime(60, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED, "Even at 50: " + speeds(helper));
			CentreDifferentialBlockEntity be = helper.getBlockEntity(DIFF);
			be.splitDial.setValue(70);
		});
		helper.runAtTickTime(160, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) > speed(helper, RIGHT), "West given more: " + speeds(helper));
			helper.assertTrue(speed(helper, LEFT) + speed(helper, RIGHT) == 2 * SPEED, "Mean kept: " + speeds(helper));
			helper.setBlock(DIFF.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAtTickTime(260, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED, "Locked: " + speeds(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void bothCentreDialsAreSaved(GameTestHelper helper) {
		build(helper, CEDrivelineBlocks.CENTRE_DIFFERENTIAL);
		helper.runAtTickTime(10, () -> {
			CentreDifferentialBlockEntity be = helper.getBlockEntity(DIFF);
			be.lockDial.setValue(40);
			be.splitDial.setValue(35);
			CompoundTag saved = be.saveWithoutMetadata(helper.getLevel()
				.registryAccess());
			BlockPos spare = new BlockPos(6, 1, 1);
			helper.setBlock(spare, diff(CEDrivelineBlocks.CENTRE_DIFFERENTIAL));
			CentreDifferentialBlockEntity other = helper.getBlockEntity(spare);
			other.loadWithComponents(saved, helper.getLevel()
				.registryAccess());
			helper.assertTrue(other.lockDial.getValue() == 40 && other.splitDial.getValue() == 35,
				"Dials: " + other.lockDial.getValue() + ", " + other.splitDial.getValue());
			helper.succeed();
		});
	}

	/** The two free faces beside the input are up and down here; up speeds up the east side. */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void redstoneSteersIt(GameTestHelper helper) {
		build(helper, CEDrivelineBlocks.STEERING_DIFFERENTIAL);
		helper.setBlock(LEFT.west(), press());
		helper.runAtTickTime(40, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED,
				"Straight whatever the loads: " + speeds(helper));
			helper.setBlock(DIFF.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAtTickTime(100, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) == SPEED / 2 && speed(helper, RIGHT) == SPEED * 3 / 2,
				"East sped up: " + speeds(helper));
			helper.assertTrue(steering(helper).comparatorSignal() == 15, "Slip 1 reads 15");
			helper.setBlock(DIFF.above(), Blocks.AIR.defaultBlockState());
			helper.setBlock(DIFF.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAtTickTime(160, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) == SPEED * 3 / 2 && speed(helper, RIGHT) == SPEED / 2,
				"West sped up: " + speeds(helper));
			// The face opposite the input holds it straight over the steering
			helper.setBlock(DIFF.south(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAtTickTime(220, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED, "Held: " + speeds(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void aSteeredOneKeepsItsSteeringThroughASave(GameTestHelper helper) {
		build(helper, CEDrivelineBlocks.STEERING_DIFFERENTIAL);
		helper.setBlock(DIFF.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		helper.runAtTickTime(60, () -> {
			SteeringDifferentialBlockEntity be = steering(helper);
			CompoundTag saved = be.saveWithoutMetadata(helper.getLevel()
				.registryAccess());
			BlockPos spare = new BlockPos(6, 1, 1);
			helper.setBlock(spare, diff(CEDrivelineBlocks.STEERING_DIFFERENTIAL));
			SteeringDifferentialBlockEntity other = helper.getBlockEntity(spare);
			other.loadWithComponents(saved, helper.getLevel()
				.registryAccess());
			helper.assertTrue(other.steering() == 15 && other.shares().right() == 1.5,
				"Steering " + other.steering() + ", right " + other.shares().right());
			helper.succeed();
		});
	}

	private static void build(GameTestHelper helper, BlockEntry<?> block) {
		helper.setBlock(MOTOR, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.SOUTH));
		helper.setBlock(INPUT, shaft(Axis.Z));
		helper.setBlock(DIFF, diff(block));
		helper.setBlock(LEFT, shaft(Axis.X));
		helper.setBlock(RIGHT, shaft(Axis.X));
		CreativeMotorBlockEntity motor = helper.getBlockEntity(MOTOR);
		motor.generatedSpeed.setValue(SPEED);
	}

	private static BlockState diff(BlockEntry<?> block) {
		return block.getDefaultState()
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

	private static SteeringDifferentialBlockEntity steering(GameTestHelper helper) {
		return helper.getBlockEntity(DIFF);
	}

	private static void intact(GameTestHelper helper) {
		helper.assertTrue(helper.getBlockEntity(DIFF) instanceof DifferentialBlockEntity, "The differential was destroyed");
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
