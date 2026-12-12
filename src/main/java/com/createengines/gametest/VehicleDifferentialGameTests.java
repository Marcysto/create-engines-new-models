package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.differential.CenterDifferentialBlock;
import com.createengines.content.differential.CenterDifferentialBlockEntity;
import com.createengines.content.differential.DifferentialBlockEntity;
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
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Center Differential as a transfer case: a motor from above, the front output out to the east and the rear one to
 * the west. The law is unit-tested ({@code DrivelineSplitTest}).
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class VehicleDifferentialGameTests {

	private static final int SPEED = 64;
	private static final BlockPos DIFF = new BlockPos(3, 1, 3);
	private static final BlockPos INPUT = DIFF.above();
	private static final BlockPos MOTOR = INPUT.above();
	private static final BlockPos FRONT = DIFF.east();
	private static final BlockPos REAR = DIFF.west();

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void theTorqueSplitMovesSpeedBetweenEqualLoads(GameTestHelper helper) {
		build(helper);
		helper.setBlock(FRONT.east(), press(Direction.EAST));
		helper.setBlock(REAR.west(), press(Direction.EAST));
		helper.runAtTickTime(60, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, FRONT) == SPEED && speed(helper, REAR) == SPEED, "Even at 50: " + speeds(helper));
			KineticBlockEntity in = helper.getBlockEntity(INPUT);
			KineticBlockEntity rear = helper.getBlockEntity(REAR);
			KineticBlockEntity front = helper.getBlockEntity(FRONT);
			helper.assertTrue(Math.abs(rear.getSpeed()) == Math.abs(in.getSpeed()) && front.getSpeed() == rear.getSpeed(), "Front and rear turn the same way, at the input's speed: " + rear.getSpeed());
			CenterDifferentialBlockEntity be = helper.getBlockEntity(DIFF);
			be.lockDial.setValue(70);
		});
		helper.runAtTickTime(160, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, FRONT) > speed(helper, REAR), "Front given more: " + speeds(helper));
			helper.assertTrue(speed(helper, FRONT) + speed(helper, REAR) == 2 * SPEED, "Mean kept: " + speeds(helper));
			// Open, 70% to the front would be 1.4 times the input; the coupling holds it well under that
			helper.assertTrue(speed(helper, FRONT) < 1.3 * SPEED, "Coupling: " + speeds(helper));
			helper.setBlock(DIFF.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAtTickTime(260, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, FRONT) == SPEED && speed(helper, REAR) == SPEED, "Locked: " + speeds(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void theCenterDialAndCouplingAreSaved(GameTestHelper helper) {
		build(helper);
		helper.runAtTickTime(10, () -> {
			CenterDifferentialBlockEntity be = helper.getBlockEntity(DIFF);
			be.lockDial.setValue(35);
			CompoundTag saved = be.saveWithoutMetadata(helper.getLevel()
				.registryAccess());
			BlockPos spare = new BlockPos(6, 1, 1);
			helper.setBlock(spare, diff());
			CenterDifferentialBlockEntity other = helper.getBlockEntity(spare);
			other.loadWithComponents(saved, helper.getLevel()
				.registryAccess());
			helper.assertTrue(other.lockDial.getValue() == 35 && other.bias() == be.bias(),
				"Saved: " + other.lockDial.getValue() + ", " + other.bias());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void theFrontOutputFlipsAndTurnsWithTheBlock(GameTestHelper helper) {
		BlockState state = diff();
		CenterDifferentialBlock block = (CenterDifferentialBlock) state.getBlock();
		helper.assertTrue(block.frontOutput(state) == Direction.EAST, "East first");
		BlockState flipped = block.getRotatedBlockState(state, Direction.EAST);
		helper.assertTrue(block.frontOutput(flipped) == Direction.WEST, "A wrench on an output swaps front and rear");
		for (Rotation rotation : Rotation.values())
			for (BlockState at : new BlockState[] {state, flipped}) {
				BlockState turned = at.rotate(rotation);
				helper.assertTrue(block.frontOutput(turned) == rotation.rotate(block.frontOutput(at))
					&& turned.getValue(DirectionalAxisKineticBlock.FACING) == Direction.UP,
					"Turned " + rotation + ": " + turned);
			}
		helper.succeed();
	}

	private static void build(GameTestHelper helper) {
		helper.setBlock(MOTOR, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.DOWN));
		helper.setBlock(INPUT, shaft(Axis.Y));
		helper.setBlock(DIFF, diff());
		helper.setBlock(FRONT, shaft(Axis.X));
		helper.setBlock(REAR, shaft(Axis.X));
		CreativeMotorBlockEntity motor = helper.getBlockEntity(MOTOR);
		motor.generatedSpeed.setValue(SPEED);
	}

	private static BlockState diff() {
		return CEDrivelineBlocks.CENTER_DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, Direction.UP)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true);
	}

	private static BlockState shaft(Axis axis) {
		return AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, axis);
	}

	private static BlockState press(Direction facing) {
		return AllBlocks.MECHANICAL_PRESS.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
	}

	private static void intact(GameTestHelper helper) {
		helper.assertTrue(helper.getBlockEntity(DIFF) instanceof DifferentialBlockEntity, "The differential was destroyed");
		for (BlockPos at : new BlockPos[] {INPUT, FRONT, REAR})
			helper.assertTrue(helper.getBlockState(at)
				.getBlock() != Blocks.AIR, "A shaft was destroyed at " + at);
	}

	private static float speed(GameTestHelper helper, BlockPos at) {
		return helper.getBlockEntity(at) instanceof KineticBlockEntity be ? Math.abs(be.getSpeed()) : -1;
	}

	private static String speeds(GameTestHelper helper) {
		return "front " + speed(helper, FRONT) + ", rear " + speed(helper, REAR);
	}
}
