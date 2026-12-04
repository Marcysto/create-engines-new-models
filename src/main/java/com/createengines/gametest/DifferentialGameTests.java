package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.differential.DifferentialBlockEntity;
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
 * A motor drives a differential from the north; its outputs run west and east into a press each. The split law itself is
 * unit-tested ({@code DifferentialSplitTest}); these check the block turns its shafts as the law says and breaks nothing.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DifferentialGameTests {

	private static final int SPEED = 64;
	private static final BlockPos MOTOR = new BlockPos(3, 1, 1);
	private static final BlockPos INPUT = new BlockPos(3, 1, 2);
	private static final BlockPos DIFF = new BlockPos(3, 1, 3);
	private static final BlockPos LEFT = DIFF.west();
	private static final BlockPos RIGHT = DIFF.east();
	private static final BlockPos LEFT_PRESS = LEFT.west();
	private static final BlockPos RIGHT_PRESS = RIGHT.east();

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void evenLoadsTurnBothSidesAtTheInput(GameTestHelper helper) {
		build(helper, true, true);
		helper.runAtTickTime(80, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED,
				"Both sides at the input: " + speeds(helper));
			sameWay(helper);
			helper.assertTrue(diff(helper).comparatorSignal() == 0, "No slip, no signal: " + diff(helper).comparatorSignal());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aSideThatLosesItsLoadSpinsUpAndTheOtherCreeps(GameTestHelper helper) {
		build(helper, true, true);
		helper.runAtTickTime(60, () -> helper.setBlock(RIGHT_PRESS, Blocks.AIR.defaultBlockState()));
		helper.runAtTickTime(200, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, RIGHT) == SPEED * DifferentialSplit.MOST, "The unloaded side at twice: " + speeds(helper));
			helper.assertTrue(speed(helper, LEFT) == SPEED * DifferentialSplit.CREEP, "The loaded side creeps: " + speeds(helper));
			sameWay(helper);
			helper.assertTrue(diff(helper).comparatorSignal() == 15, "Full slip reads 15: " + diff(helper).comparatorSignal());
			// Loaded again, it evens out
			helper.setBlock(RIGHT_PRESS, press());
		});
		helper.runAtTickTime(290, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED, "Even again: " + speeds(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void redstoneLocksItAndTheComparatorStillReadsTheSlip(GameTestHelper helper) {
		build(helper, true, false);
		helper.runAtTickTime(100, () -> {
			helper.assertTrue(speed(helper, RIGHT) > SPEED, "Unlocked, the free side spins up: " + speeds(helper));
			helper.setBlock(DIFF.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAtTickTime(180, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED, "Locked: " + speeds(helper));
			// What it would slip by unlocked, so a comparator wired back into the lock holds it
			helper.assertTrue(diff(helper).comparatorSignal() == 15, "Locked still reads the slip: " + diff(helper).comparatorSignal());
			helper.setBlock(DIFF.below(), Blocks.AIR.defaultBlockState());
		});
		helper.runAtTickTime(280, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, RIGHT) > SPEED, "Unlocked again: " + speeds(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void theDialAtFullTurnsItIntoAShaft(GameTestHelper helper) {
		build(helper, true, false);
		helper.runAtTickTime(5, () -> diff(helper).lockDial.setValue(100));
		helper.runAtTickTime(150, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED, "At 100% it is locked: " + speeds(helper));
			diff(helper).lockDial.setValue(50);
		});
		helper.runAtTickTime(280, () -> {
			intact(helper);
			// Half way between open (2 and 0, before the creep) and locked (1 and 1)
			helper.assertTrue(speed(helper, RIGHT) == SPEED * 1.5 && speed(helper, LEFT) == SPEED * 0.5,
				"At 50% half way to open: " + speeds(helper));
			helper.succeed();
		});
	}

	/**
	 * The outputs geared back together over the top: cogs on both output shafts, meshing with cogs above, joined by a shaft.
	 * Create would break a block the moment the sides differed, so it is held locked whatever the loads.
	 */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void outputsGearedTogetherAreHeldLocked(GameTestHelper helper) {
		build(helper, true, true);
		helper.setBlock(LEFT, cog());
		helper.setBlock(RIGHT, cog());
		helper.setBlock(LEFT.above(), cog());
		helper.setBlock(DIFF.above(), shaft(Axis.X));
		helper.setBlock(RIGHT.above(), cog());
		helper.runAtTickTime(60, () -> helper.setBlock(RIGHT_PRESS, Blocks.AIR.defaultBlockState()));
		helper.runAtTickTime(200, () -> {
			intact(helper);
			for (BlockPos at : new BlockPos[] {LEFT.above(), DIFF.above(), RIGHT.above()})
				helper.assertTrue(helper.getBlockState(at)
					.getBlock() != Blocks.AIR, "The loop was broken at " + at);
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED, "Held locked: " + speeds(helper));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void theSharesAndLockAreSavedAndLoaded(GameTestHelper helper) {
		build(helper, true, false);
		helper.runAtTickTime(150, () -> {
			DifferentialBlockEntity running = diff(helper);
			CompoundTag saved = running.saveWithoutMetadata(helper.getLevel()
				.registryAccess());
			helper.assertTrue(saved.contains("LeftShare") && saved.contains("RightShare"), "Shares saved: " + saved.getAllKeys());
			BlockPos spare = new BlockPos(6, 1, 1);
			helper.setBlock(spare, differential());
			DifferentialBlockEntity other = helper.getBlockEntity(spare);
			other.loadWithComponents(saved, helper.getLevel()
				.registryAccess());
			helper.assertTrue(other.shares().equals(running.shares()), "Loaded as saved: " + other.shares() + " vs " + running.shares());
			helper.assertTrue(other.lockDial.getValue() == running.lockDial.getValue(), "And the dial");
			// A differential saved by nothing (no keys at all) turns both sides at the input
			other.loadWithComponents(new CompoundTag(), helper.getLevel()
				.registryAccess());
			helper.assertTrue(other.shares().equals(new DifferentialBlockEntity.Shares(1, 1)), "Empty save is even: " + other.shares());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void drivenThroughAnOutputItPassesNothing(GameTestHelper helper) {
		helper.setBlock(DIFF, differential());
		helper.setBlock(LEFT, shaft(Axis.X));
		helper.setBlock(LEFT.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.EAST));
		helper.setBlock(RIGHT, shaft(Axis.X));
		helper.setBlock(INPUT, shaft(Axis.Z));
		helper.runAtTickTime(60, () -> {
			intact(helper);
			helper.assertTrue(speed(helper, RIGHT) == 0 && speed(helper, INPUT) == 0, "Not a summing differential: " + speeds(helper)
				+ ", input " + speed(helper, INPUT));
			helper.succeed();
		});
	}

	private static void build(GameTestHelper helper, boolean leftLoad, boolean rightLoad) {
		helper.setBlock(MOTOR, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.SOUTH));
		helper.setBlock(INPUT, shaft(Axis.Z));
		helper.setBlock(DIFF, differential());
		helper.setBlock(LEFT, shaft(Axis.X));
		helper.setBlock(RIGHT, shaft(Axis.X));
		if (leftLoad)
			helper.setBlock(LEFT_PRESS, press());
		if (rightLoad)
			helper.setBlock(RIGHT_PRESS, press());
		CreativeMotorBlockEntity motor = helper.getBlockEntity(MOTOR);
		motor.generatedSpeed.setValue(SPEED);
	}

	private static BlockState differential() {
		return CEDrivelineBlocks.DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, Direction.NORTH)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true);
	}

	private static BlockState shaft(Axis axis) {
		return AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, axis);
	}

	private static BlockState cog() {
		return AllBlocks.COGWHEEL.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X);
	}

	private static BlockState press() {
		return AllBlocks.MECHANICAL_PRESS.getDefaultState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
	}

	private static DifferentialBlockEntity diff(GameTestHelper helper) {
		helper.assertTrue(helper.getBlockState(DIFF)
			.is(CEDrivelineBlocks.DIFFERENTIAL.get()), "The differential was destroyed");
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

	private static void sameWay(GameTestHelper helper) {
		KineticBlockEntity left = helper.getBlockEntity(LEFT);
		KineticBlockEntity right = helper.getBlockEntity(RIGHT);
		helper.assertTrue(Math.signum(left.getSpeed()) == Math.signum(right.getSpeed()),
			"Both sides turn the same way: " + left.getSpeed() + " and " + right.getSpeed());
	}

	private static String speeds(GameTestHelper helper) {
		return "left " + speed(helper, LEFT) + ", right " + speed(helper, RIGHT);
	}
}
