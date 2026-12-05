package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.registry.CEDrivelineBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Offroad's wheel mounts on a differential's two outputs: a mount with a redstone signal above it is braked, which only makes
 * its wheel push less (its shaft turns on and asks the same), so the differential counts the brake as load on that side.
 * Found by block id, with nothing of Offroad named in the code, so these run only with Offroad (the Aeronautics bundle) in the
 * run and pass at once without it.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class OffroadDifferentialGameTests {

	private static final int SPEED = 64;
	private static final BlockPos DIFF = new BlockPos(3, 1, 3);
	private static final BlockPos LEFT = DIFF.west();
	private static final BlockPos RIGHT = DIFF.east();
	private static final BlockPos LEFT_MOUNT = LEFT.west();
	private static final BlockPos RIGHT_MOUNT = RIGHT.east();

	private static Block mount() {
		return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("offroad:wheel_mount"))
			.orElse(null);
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aBrakedWheelSideSlowsAndTheOtherSpeedsUp(GameTestHelper helper) {
		Block mount = mount();
		if (mount == null) {
			helper.succeed();
			return;
		}
		BlockPos motor = new BlockPos(3, 1, 1);
		helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.SOUTH));
		helper.setBlock(new BlockPos(3, 1, 2), AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Z));
		helper.setBlock(DIFF, CEDrivelineBlocks.DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, Direction.NORTH)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
		helper.setBlock(LEFT, shaft());
		helper.setBlock(RIGHT, shaft());
		helper.setBlock(LEFT_MOUNT, mountTowards(helper, mount, LEFT_MOUNT, Direction.EAST));
		helper.setBlock(RIGHT_MOUNT, mountTowards(helper, mount, RIGHT_MOUNT, Direction.WEST));
		((CreativeMotorBlockEntity) helper.getBlockEntity(motor)).generatedSpeed.setValue(SPEED);
		helper.runAtTickTime(100, () -> {
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED, "Unbraked, both sides alike: " + speeds(helper));
			helper.setBlock(LEFT_MOUNT.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		helper.runAtTickTime(250, () -> {
			helper.assertTrue(speed(helper, LEFT) < SPEED && speed(helper, RIGHT) > SPEED,
				"The braked side slows and the free one speeds up: " + speeds(helper));
			helper.setBlock(LEFT_MOUNT.above(), Blocks.AIR.defaultBlockState());
		});
		helper.runAtTickTime(390, () -> {
			helper.assertTrue(speed(helper, LEFT) == SPEED && speed(helper, RIGHT) == SPEED, "Released, even again: " + speeds(helper));
			helper.succeed();
		});
	}

	/** A mount turning on the X axis with its shaft end towards {@code shaft}: it takes its drive on one face only. */
	private static BlockState mountTowards(GameTestHelper helper, Block mount, BlockPos at, Direction shaft) {
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			BlockState state = mount.defaultBlockState()
				.setValue(HorizontalKineticBlock.HORIZONTAL_FACING, facing);
			if (((IRotate) mount).getRotationAxis(state) == Axis.X
				&& ((IRotate) mount).hasShaftTowards(helper.getLevel(), helper.absolutePos(at), state, shaft))
				return state;
		}
		throw new IllegalStateException("No facing gives the wheel mount a shaft towards " + shaft);
	}

	private static BlockState shaft() {
		return AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X);
	}

	private static float speed(GameTestHelper helper, BlockPos at) {
		return helper.getBlockEntity(at) instanceof KineticBlockEntity be ? Math.abs(be.getSpeed()) : -1;
	}

	private static String speeds(GameTestHelper helper) {
		return "left " + speed(helper, LEFT) + ", right " + speed(helper, RIGHT);
	}
}
