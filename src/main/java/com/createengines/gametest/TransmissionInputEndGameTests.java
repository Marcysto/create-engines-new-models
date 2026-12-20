package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.transmission.Gears;
import com.createengines.content.transmission.InputEnd;
import com.createengines.content.transmission.TransmissionBlockEntity;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The end an engine drives a transmission from ({@link InputEnd}). A box that was driven by an engine and then turned with a
 * wrench kept that end, which is no end of its shaft any more, and so refused every drive it was given: dead until the next
 * look found the block beside the old end was no shaft, and for good if it happened to be one.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class TransmissionInputEndGameTests {

	@GameTest(template = "empty")
	public static void anEndIsRefusedOnlyWhileItIsOnTheShaft(GameTestHelper helper) {
		helper.assertTrue(InputEnd.refuses(Direction.WEST, Axis.X, Direction.EAST), "The far end of a known input is refused");
		helper.assertFalse(InputEnd.refuses(Direction.WEST, Axis.X, Direction.WEST), "The input itself is not");
		for (Direction source : Direction.values())
			helper.assertFalse(InputEnd.refuses(null, source.getAxis(), source), "Nothing is refused before an engine has driven it: " + source);
		for (Direction source : new Direction[] {Direction.NORTH, Direction.SOUTH})
			helper.assertFalse(InputEnd.refuses(Direction.WEST, Axis.Z, source), "A face off the shaft refuses nothing: " + source);
		helper.assertFalse(InputEnd.onShaft(null, Axis.Y), "No end is not on the shaft");
		helper.assertTrue(InputEnd.onShaft(Direction.UP, Axis.Y) && InputEnd.onShaft(Direction.DOWN, Axis.Y), "Both ends of a shaft are on it");
		helper.assertFalse(InputEnd.onShaft(Direction.UP, Axis.X), "A face across the shaft is not");
		helper.succeed();
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aBoxTurnedWithAWrenchStillPassesDriveAndForgetsTheOldEnd(GameTestHelper helper) {
		BlockPos box = new BlockPos(2, 1, 2);
		BlockPos motor = box.north();
		BlockPos shaft = box.south();
		helper.setBlock(box, CEBlocks.TRANSMISSION.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Z));
		helper.setBlock(shaft, AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.Z));
		TransmissionBlockEntity entity = helper.getBlockEntity(box);
		// What an engine driving it from the west, before the box was turned, left behind
		entity.rememberInputEnd(Direction.WEST);
		entity.panel.setValue(Gears.TOP);
		helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.SOUTH));
		CreativeMotorBlockEntity drive = helper.getBlockEntity(motor);
		drive.generatedSpeed.setValue(64);
		helper.runAtTickTime(60, () -> {
			KineticBlockEntity out = helper.getBlockEntity(shaft);
			helper.assertTrue(Math.abs(out.getSpeed()) > 63 && Math.abs(out.getSpeed()) < 65,
				"A box with a stale input end must pass the drive of the motor now behind it, not " + out.getSpeed());
		});
		helper.runAtTickTime(100, () -> {
			TransmissionBlockEntity now = helper.getBlockEntity(box);
			helper.assertTrue(now.inputEnd() == null, "The end off the shaft is forgotten, not " + now.inputEnd());
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aKnownInputEndStillRefusesTheFarSide(GameTestHelper helper) {
		BlockPos box = new BlockPos(2, 1, 2);
		BlockPos motor = box.east();
		BlockPos shaft = box.west();
		helper.setBlock(box, CEBlocks.TRANSMISSION.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X));
		helper.setBlock(shaft, AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X));
		TransmissionBlockEntity entity = helper.getBlockEntity(box);
		// An engine drove it from the west, so a source arriving from the east is the far side driving back
		entity.rememberInputEnd(Direction.WEST);
		entity.panel.setValue(Gears.TOP);
		helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.WEST));
		CreativeMotorBlockEntity drive = helper.getBlockEntity(motor);
		drive.generatedSpeed.setValue(64);
		helper.runAtTickTime(60, () -> {
			KineticBlockEntity out = helper.getBlockEntity(shaft);
			helper.assertTrue(out.getSpeed() == 0, "The far side must not drive through the box, but the shaft turns at " + out.getSpeed());
			helper.succeed();
		});
	}
}
