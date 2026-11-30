package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.transmission.Gears;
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

/** A transmission shifting while the speed behind it changes, as behind an engine that is revving on auto. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class TransmissionSpeedGameTests {

	private static final BlockPos MOTOR = new BlockPos(0, 1, 1);
	private static final BlockPos BOX = new BlockPos(1, 1, 1);
	private static final int LAST_SHAFT = 4;

	/**
	 * In every gear, the source sends a new speed in the same tick as a shift, before the box has put itself back. The
	 * speeds are the fastest ones whose trip through the gear's ratio and back comes out above itself in float, which
	 * is what broke the box, and two ordinary ones. A motor stands in for the engine.
	 */
	@GameTest(template = "empty", timeoutTicks = 8000)
	public static void aSpeedChangeDuringAShiftKeepsTheTransmission(GameTestHelper helper) {
		buildLine(helper);
		int tick = 10;
		for (int gear = Gears.FIRST; gear <= Gears.REVERSE; gear++) {
			int next = gear;
			int before = gear == Gears.FIRST ? gear + 1 : gear - 1;
			for (int speed : speedsFor(gear)) {
				helper.runAtTickTime(tick, () -> {
					motor(helper).generatedSpeed.setValue(64);
					box(helper).panel.setValue(before);
				});
				helper.runAtTickTime(tick + 5, () -> {
					box(helper).panel.setValue(next);
					motor(helper).generatedSpeed.setValue(speed);
				});
				helper.runAtTickTime(tick + 12, () -> check(helper, next, speed));
				// Long enough apart for Create to forget the changes: it breaks blocks that stop and start too often
				tick += 60;
			}
		}
		helper.runAtTickTime(tick, helper::succeed);
	}

	/**
	 * The source sends a new speed every ten ticks, as an engine does while it revs, and the box shifts every twenty.
	 * Neither gear loses anything to rounding, so only how often the output stops and starts is in play.
	 */
	@GameTest(template = "empty", timeoutTicks = 1000)
	public static void shiftingWhileTheSpeedKeepsChangingBreaksNothing(GameTestHelper helper) {
		buildLine(helper);
		for (int step = 0; step < 60; step++) {
			int speed = step % 2 == 0 ? 200 : 240;
			int gear = step % 4 < 2 ? 7 : 9;
			helper.runAtTickTime(10 + step * 10, () -> {
				box(helper).panel.setValue(gear);
				motor(helper).generatedSpeed.setValue(speed);
				for (int x = 2; x <= LAST_SHAFT; x++)
					helper.assertTrue(helper.getBlockState(new BlockPos(x, 1, 1))
						.is(AllBlocks.SHAFT.get()), "Shaft " + x + " was destroyed");
			});
		}
		// Left alone, it ends up in the gear last asked for
		helper.runAtTickTime(800, () -> {
			check(helper, 9, 240);
			helper.succeed();
		});
	}

	private static void buildLine(GameTestHelper helper) {
		helper.setBlock(MOTOR, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.EAST));
		helper.setBlock(BOX, CEBlocks.TRANSMISSION.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X));
		for (int x = 2; x <= LAST_SHAFT; x++)
			helper.setBlock(new BlockPos(x, 1, 1), AllBlocks.SHAFT.getDefaultState()
				.setValue(BlockStateProperties.AXIS, Axis.X));
	}

	private static List<Integer> speedsFor(int gear) {
		float modifier = Gears.speedModifier(gear);
		List<Integer> speeds = new ArrayList<>();
		for (int speed = 256; speed > 20 && speeds.size() < 5; speed--)
			if (Math.abs(speed * modifier * (1 / modifier)) > speed)
				speeds.add(speed);
		speeds.add(256);
		speeds.add(180);
		return speeds;
	}

	private static CreativeMotorBlockEntity motor(GameTestHelper helper) {
		return helper.getBlockEntity(MOTOR);
	}

	private static TransmissionBlockEntity box(GameTestHelper helper) {
		helper.assertTrue(helper.getBlockState(BOX)
			.is(CEBlocks.TRANSMISSION.get()), "The transmission was destroyed");
		return helper.getBlockEntity(BOX);
	}

	private static void check(GameTestHelper helper, int gear, int speed) {
		String at = " in gear " + Gears.label(gear) + " at " + speed + " RPM";
		helper.assertTrue(helper.getBlockState(BOX)
			.is(CEBlocks.TRANSMISSION.get()), "The transmission was destroyed" + at);
		helper.assertTrue(Math.abs(box(helper).getSpeed() - speed) < 0.1f,
			"The box should turn with its input" + at + ": " + box(helper).getSpeed());
		float want = speed * Gears.speedModifier(gear);
		for (int x = 2; x <= LAST_SHAFT; x++) {
			KineticBlockEntity shaft = helper.getBlockEntity(new BlockPos(x, 1, 1));
			helper.assertTrue(Math.abs(shaft.getSpeed() - want) < 0.1f,
				"Shaft " + x + " should turn at " + want + at + ": " + shaft.getSpeed());
		}
	}
}
