package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.content.transmission.Gears;
import com.createengines.content.transmission.ShiftSafety;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A transmission whose power goes away while it is shifting. A report from a server (SilverThorn, 2.9.1, an auto box running
 * around the clock) had one acting as a source of unlimited stress and turning what sat behind it with nothing driving it. A
 * shift takes the box off the network and a scheduled tick puts it back, so power lost in between is the case that could
 * leave it holding a source that is gone. A motor stands in for the engine; the lines are 2 apart so they do not touch.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class TransmissionPowerLossGameTests {

	private static final int LINES = 6;

	private static BlockPos motorAt(int line) {
		return new BlockPos(0, 1, 1 + line);
	}

	private static BlockPos boxAt(int line) {
		return motorAt(line).east();
	}

	private static BlockPos shaftAt(int line) {
		return motorAt(line).east(2);
	}

	/** Lines of motor, transmission and two shafts along X, at 64 RPM, one gear short of {@code gear}. */
	private static void buildLines(GameTestHelper helper, int before) {
		for (int line = 0; line < LINES; line += 2) {
			helper.setBlock(motorAt(line), AllBlocks.CREATIVE_MOTOR.getDefaultState()
				.setValue(CreativeMotorBlock.FACING, Direction.EAST));
			CreativeMotorBlockEntity motor = helper.getBlockEntity(motorAt(line));
			motor.generatedSpeed.setValue(64);
			helper.setBlock(boxAt(line), CEBlocks.TRANSMISSION.getDefaultState()
				.setValue(BlockStateProperties.AXIS, Axis.X));
			helper.setBlock(shaftAt(line), AllBlocks.SHAFT.getDefaultState()
				.setValue(BlockStateProperties.AXIS, Axis.X));
			helper.setBlock(shaftAt(line).east(), AllBlocks.SHAFT.getDefaultState()
				.setValue(BlockStateProperties.AXIS, Axis.X));
			TransmissionBlockEntity box = helper.getBlockEntity(boxAt(line));
			box.panel.setValue(before);
		}
	}

	private static void assertDead(GameTestHelper helper, int line, String when) {
		TransmissionBlockEntity box = helper.getBlockEntity(boxAt(line));
		KineticBlockEntity shaft = helper.getBlockEntity(shaftAt(line));
		KineticBlockEntity last = helper.getBlockEntity(shaftAt(line).east());
		helper.assertTrue(!box.hasSource(), when + ": the box still names a source with the motor gone");
		helper.assertTrue(box.getSpeed() == 0, when + ": the box still turns at " + box.getSpeed());
		helper.assertTrue(shaft.getSpeed() == 0, when + ": the shaft behind it still turns at " + shaft.getSpeed());
		helper.assertTrue(last.getSpeed() == 0, when + ": the last shaft still turns at " + last.getSpeed());
		helper.assertTrue(box.calculateStressApplied() == 0 && box.getTheoreticalSpeed() == 0,
			when + ": the box still claims a speed of " + box.getTheoreticalSpeed());
	}

	/**
	 * The motor goes in the same tick as a shift, one tick later (after the shift's scheduled tick has run or is about to) and
	 * two ticks later; nothing may keep turning, and putting the motor back must drive the line again at the new gear.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void powerLostDuringAShiftLeavesNothingTurning(GameTestHelper helper) {
		buildLines(helper, Gears.FIRST);
		int[] gears = {Gears.TOP, 7};
		for (int round = 0; round < gears.length; round++) {
			int start = 20 + round * 120;
			int gear = gears[round];
			for (int line = 0; line < LINES; line += 2) {
				int delay = line / 2;
				int at = line;
				helper.runAtTickTime(start, () -> {
					TransmissionBlockEntity box = helper.getBlockEntity(boxAt(at));
					box.panel.setValue(gear);
				});
				helper.runAtTickTime(start + delay, () -> helper.setBlock(motorAt(at), Blocks.AIR));
			}
			helper.runAtTickTime(start + 40, () -> {
				for (int line = 0; line < LINES; line += 2)
					assertDead(helper, line, "Round " + gear + " line " + line);
			});
			helper.runAtTickTime(start + 50, () -> {
				for (int line = 0; line < LINES; line += 2) {
					helper.setBlock(motorAt(line), AllBlocks.CREATIVE_MOTOR.getDefaultState()
						.setValue(CreativeMotorBlock.FACING, Direction.EAST));
					CreativeMotorBlockEntity motor = helper.getBlockEntity(motorAt(line));
					motor.generatedSpeed.setValue(64);
				}
			});
			helper.runAtTickTime(start + 90, () -> {
				for (int line = 0; line < LINES; line += 2) {
					KineticBlockEntity shaft = helper.getBlockEntity(shaftAt(line));
					float expected = 64 * Gears.speedModifier(gear);
					helper.assertTrue(Math.abs(shaft.getSpeed() - expected) < 0.1f,
						"With the motor back, gear " + gear + " should turn the shaft at " + expected + ", not " + shaft.getSpeed());
				}
			});
		}
		helper.runAtTickTime(260, helper::succeed);
	}

	/**
	 * On auto the box shifts by itself. Cut the power while it is waiting to shift (the gear chosen is not yet the gear in use)
	 * and the shift that follows must not bring a source back.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void anAutoBoxLosingPowerBeforeItsShiftLandsHoldsNoSource(GameTestHelper helper) {
		buildLines(helper, Gears.AUTO);
		for (int line = 0; line < LINES; line += 2) {
			int at = line;
			helper.runAtTickTime(30, () -> {
				TransmissionBlockEntity box = helper.getBlockEntity(boxAt(at));
				// Put a different gear in front of the box's own choice, then cut the power before the next look
				box.panel.setValue(Gears.TOP);
				box.panel.setValue(Gears.AUTO);
				helper.setBlock(motorAt(at), Blocks.AIR);
			});
		}
		helper.runAtTickTime(120, () -> {
			for (int line = 0; line < LINES; line += 2)
				assertDead(helper, line, "Auto line " + line);
			helper.succeed();
		});
	}

	/**
	 * The same with a real engine behind an auto box that has settled in the top gear, so the box has learned which end the engine
	 * drives it from. The crankshaft goes in the tick of a shift and one and two ticks after it; the box and the shaft behind it
	 * must stop, as a stopped engine's line does, and not go on turning on a source that is gone.
	 */
	private static void engineLostDuringAShift(GameTestHelper helper, int delay) {
		buildSingleCylinder(helper, true);
		helper.setBlock(PRESS, CEBlocks.TRANSMISSION.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X));
		TransmissionBlockEntity box = helper.getBlockEntity(PRESS);
		box.panel.setValue(Gears.AUTO);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(500, () -> {
			helper.setBlock(PRESS.east(), AllBlocks.SHAFT.getDefaultState()
				.setValue(BlockStateProperties.AXIS, Axis.X));
			helper.setBlock(PRESS.east(2), AllBlocks.SHAFT.getDefaultState()
				.setValue(BlockStateProperties.AXIS, Axis.X));
		});
		helper.runAtTickTime(1300, () -> {
			helper.assertTrue(box.gear() == Gears.TOP, "With no load auto should have climbed to the top gear: " + box.gear());
			// Leave auto for a gear it is not in, and take the engine away as that shift lands
			box.panel.setValue(Gears.FIRST + 2);
		});
		helper.runAtTickTime(1300 + delay, () -> helper.setBlock(PRIMARY, Blocks.AIR));
		helper.runAtTickTime(1500, () -> {
			KineticBlockEntity shaft = helper.getBlockEntity(PRESS.east());
			KineticBlockEntity last = helper.getBlockEntity(PRESS.east(2));
			helper.assertTrue(!box.hasSource(), "The box still names a source with the engine gone");
			helper.assertTrue(box.getSpeed() == 0, "The box still turns at " + box.getSpeed());
			helper.assertTrue(shaft.getSpeed() == 0, "The shaft behind it still turns at " + shaft.getSpeed());
			helper.assertTrue(last.getSpeed() == 0, "The last shaft still turns at " + last.getSpeed());
			helper.succeed();
		});
	}

	@GameTest(template = "empty_large", timeoutTicks = 2000)
	public static void anEngineLostInTheTickOfAShiftLeavesTheLineStopped(GameTestHelper helper) {
		engineLostDuringAShift(helper, 0);
	}

	@GameTest(template = "empty_large", timeoutTicks = 2000)
	public static void anEngineLostATickAfterAShiftLeavesTheLineStopped(GameTestHelper helper) {
		engineLostDuringAShift(helper, 1);
	}

	@GameTest(template = "empty_large", timeoutTicks = 2000)
	public static void anEngineLostTwoTicksAfterAShiftLeavesTheLineStopped(GameTestHelper helper) {
		engineLostDuringAShift(helper, 2);
	}

	/** A shift waits while a block beside the box, or the one that drives it, is in an unloaded chunk. */
	@GameTest(template = "empty")
	public static void aShiftWaitsForUnloadedNeighboursAndSource(GameTestHelper helper) {
		BlockPos box = new BlockPos(10, 64, 10);
		BlockPos source = box.west(4);
		helper.assertTrue(ShiftSafety.lineLoaded(p -> true, box, Axis.X, source),
			"With everything loaded it may shift");
		helper.assertTrue(ShiftSafety.lineLoaded(p -> true, box, Axis.X, null),
			"With everything loaded and no source it may shift");
		helper.assertFalse(ShiftSafety.lineLoaded(p -> !p.equals(box.east()), box, Axis.X, null),
			"It waits for the block on one side");
		helper.assertFalse(ShiftSafety.lineLoaded(p -> !p.equals(box.west()), box, Axis.X, null),
			"It waits for the block on the other side");
		helper.assertFalse(ShiftSafety.lineLoaded(p -> !p.equals(source), box, Axis.X, source),
			"It waits for the source, even a few blocks along the line");
		helper.assertTrue(ShiftSafety.lineLoaded(p -> !p.equals(box.north()), box, Axis.X, null),
			"A block off the axis does not matter");
		helper.succeed();
	}
}
