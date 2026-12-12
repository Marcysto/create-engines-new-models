package com.createengines.gametest;

import com.createengines.CreateEngines;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A differential whose side feeds another differential, as a center differential does an axle: the outer one's loads must
 * be counted on the side of the center one they hang from. The center one's input comes from the north, its west output
 * runs into a front differential (two presses) and its east output into one press (the rear).
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class NestedDifferentialGameTests {

	private static final int SPEED = 64;
	private static final BlockPos MOTOR = new BlockPos(5, 1, 1);
	private static final BlockPos INPUT = new BlockPos(5, 1, 2);
	private static final BlockPos CENTER = new BlockPos(5, 1, 3);
	private static final BlockPos CENTER_LEFT = CENTER.west();
	private static final BlockPos CENTER_RIGHT = CENTER.east();
	private static final BlockPos FRONT = CENTER.west(2);
	private static final BlockPos FRONT_A = FRONT.north();
	private static final BlockPos FRONT_B = FRONT.south();

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aSideThatFeedsAnotherDifferentialCountsItsLoads(GameTestHelper helper) {
		helper.setBlock(MOTOR, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.SOUTH));
		helper.setBlock(INPUT, shaft(Axis.Z));
		helper.setBlock(CENTER, differential(Direction.NORTH, true));
		helper.setBlock(CENTER_LEFT, shaft(Axis.X));
		helper.setBlock(CENTER_RIGHT, shaft(Axis.X));
		helper.setBlock(CENTER_RIGHT.east(), press(Direction.EAST));
		// Input from the east, outputs along Z
		helper.setBlock(FRONT, differential(Direction.EAST, false));
		helper.setBlock(FRONT_A, shaft(Axis.Z));
		helper.setBlock(FRONT_B, shaft(Axis.Z));
		helper.setBlock(FRONT_A.north(), press(Direction.NORTH));
		helper.setBlock(FRONT_B.south(), press(Direction.NORTH));
		CreativeMotorBlockEntity motor = helper.getBlockEntity(MOTOR);
		motor.generatedSpeed.setValue(SPEED);
		helper.runAtTickTime(300, () -> {
			String all = "center left " + speed(helper, CENTER_LEFT) + ", center right " + speed(helper, CENTER_RIGHT)
				+ ", front " + speed(helper, FRONT_A) + " and " + speed(helper, FRONT_B);
			helper.assertTrue(helper.getBlockState(CENTER).is(CEDrivelineBlocks.DIFFERENTIAL.get())
				&& helper.getBlockState(FRONT).is(CEDrivelineBlocks.DIFFERENTIAL.get()), "A differential was destroyed: " + all);
			helper.assertTrue(speed(helper, CENTER_LEFT) > 0 && speed(helper, CENTER_RIGHT) > 0, "Nothing turns: " + all);
			// The front side asks twice the rear's torque, so it turns slower and the rear faster
			helper.assertTrue(speed(helper, CENTER_LEFT) < SPEED, "The heavier front side must slow: " + all);
			helper.assertTrue(speed(helper, CENTER_RIGHT) > SPEED, "The lighter rear side must speed up: " + all);
			// Both front wheels carry a press, so the axle differential stays even and passes its input on
			helper.assertTrue(speed(helper, FRONT_A) == speed(helper, FRONT_B), "Even axle: " + all);
			helper.assertTrue(speed(helper, FRONT_A) == speed(helper, CENTER_LEFT), "Axle at its input's speed: " + all);
			helper.succeed();
		});
	}

	private static BlockState differential(Direction input, boolean alongFirst) {
		return CEDrivelineBlocks.DIFFERENTIAL.getDefaultState()
			.setValue(DirectionalAxisKineticBlock.FACING, input)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, alongFirst);
	}

	private static BlockState shaft(Axis axis) {
		return AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, axis);
	}

	private static BlockState press(Direction facing) {
		return AllBlocks.MECHANICAL_PRESS.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
	}

	private static float speed(GameTestHelper helper, BlockPos at) {
		return helper.getBlockEntity(at) instanceof KineticBlockEntity be ? Math.abs(be.getSpeed()) : -1;
	}
}
