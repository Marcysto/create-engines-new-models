package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.transmission.Gears;
import com.createengines.content.transmission.TransmissionBlockEntity;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Two reports on Discord (2026-12-14, 2026-12-15): a rotary's transmission output sat at 36 rpm where about 187 was
 * expected (a low gear that never climbed), and a transmission on auto that would not leave its gear however it was set.
 * Both on a rotary engine driving a transmission, which {@link TransmissionGameTests} (a piston engine) does not cover.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class RotaryTransmissionGameTests {

	private static final BlockPos BOX = TestEngine.HOUSING.east();
	private static final BlockPos OUT = BOX.east();

	private static TransmissionBlockEntity startRotaryWithBox(GameTestHelper helper, int setting) {
		TestEngine.buildRotary(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.setBlock(BOX, CEBlocks.TRANSMISSION.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X));
		helper.setBlock(OUT, AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X));
		TransmissionBlockEntity box = helper.getBlockEntity(BOX);
		box.panel.setValue(setting);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		return box;
	}

	/** On auto with nothing to drive, a rotary's transmission climbs out of first, as a piston engine's does. */
	@GameTest(template = "empty", timeoutTicks = 4000)
	public static void anAutoTransmissionOnARotaryClimbsWhenUnloaded(GameTestHelper helper) {
		TransmissionBlockEntity box = startRotaryWithBox(helper, Gears.AUTO);
		helper.runAtTickTime(3500, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			helper.assertTrue(crank.publishedCapacity() > 0, "The rotary should publish a capacity: " + crank.publishedCapacity());
			helper.assertTrue(box.gear() > Gears.FIRST, "On auto with no load it should have climbed: gear " + box.gear()
				+ ", crank " + crank.getTheoreticalSpeed() + " rpm, stress " + crank.networkStress());
			helper.succeed();
		});
	}

	/** On auto with presses behind it, a rotary's box settles in a gear the engine carries, and the presses turn. */
	@GameTest(template = "empty_large", timeoutTicks = 4000)
	public static void anAutoTransmissionOnARotaryCarriesALoad(GameTestHelper helper) {
		TransmissionBlockEntity box = startRotaryWithBox(helper, Gears.AUTO);
		helper.runAtTickTime(500, () -> {
			for (int i = 0; i < 2; i++)
				helper.setBlock(OUT.east(i), AllBlocks.MECHANICAL_PRESS.getDefaultState()
					.setValue(BlockStateProperties.HORIZONTAL_FACING, net.minecraft.core.Direction.EAST));
		});
		helper.runAtTickTime(3500, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			KineticBlockEntity press = helper.getBlockEntity(OUT);
			helper.assertFalse(crank.isOverStressed(), "Auto should carry the presses: gear " + box.gear());
			helper.assertTrue(press.getSpeed() != 0, "The presses should turn: gear " + box.gear());
			helper.assertTrue(box.gear() > Gears.FIRST, "It should have climbed: gear " + box.gear()
				+ ", crank " + crank.getTheoreticalSpeed() + " rpm, stress " + crank.networkStress()
				+ ", capacity " + crank.publishedCapacity());
			helper.succeed();
		});
	}

	private static final BlockPos TWIN_BOX = TestEngine.HOUSING_2.east();
	private static final BlockPos TWIN_OUT = TWIN_BOX.east();

	private static TransmissionBlockEntity startTwinWithBox(GameTestHelper helper, int setting) {
		TestEngine.buildRotary(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		TestEngine.addSecondRotor(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
		helper.setBlock(TWIN_BOX, CEBlocks.TRANSMISSION.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X));
		helper.setBlock(TWIN_OUT, AllBlocks.SHAFT.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Axis.X));
		TransmissionBlockEntity box = helper.getBlockEntity(TWIN_BOX);
		box.panel.setValue(setting);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		return box;
	}

	/** Kimmo's report (2026-12-15): on auto a twin rotary's transmission stays in its gear, and a change of gear is not taken. */
	@GameTest(template = "empty", timeoutTicks = 4000)
	public static void anAutoTransmissionOnATwinRotaryClimbsAndThenObeysTheDial(GameTestHelper helper) {
		TransmissionBlockEntity box = startTwinWithBox(helper, Gears.AUTO);
		helper.runAtTickTime(3000, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			helper.assertTrue(box.gear() > Gears.FIRST, "On auto with no load it should have climbed: gear " + box.gear()
				+ ", crank " + crank.getTheoreticalSpeed() + " rpm, stress " + crank.networkStress()
				+ ", capacity " + crank.publishedCapacity());
			box.panel.setValue(4);
		});
		helper.runAtTickTime(3300, () -> {
			helper.assertTrue(box.gear() == 4, "The dial's fourth gear should have been taken: gear " + box.gear());
			helper.succeed();
		});
	}

	/**
	 * Banjo0300's report (2026-12-14): a rotary turning 818 rpm into a transmission in sixth gear (ratio 4.26) should
	 * turn the output at about 190 rpm and read 36. Create's speed limit and the engine scale are raised as in his world.
	 */
	@GameTest(template = "empty", timeoutTicks = 2000)
	public static void aHighSpeedRotaryInSixthGearTurnsTheOutputAtItsRatio(GameTestHelper helper) {
		var limit = com.simibubi.create.infrastructure.config.AllConfigs.server().kinetics.maxRotationSpeed;
		int limitBefore = limit.get();
		double scaleBefore = com.createengines.config.CEConfig.RPM_SCALE.get();
		limit.set(1024);
		com.createengines.config.CEConfig.RPM_SCALE.set(4.0);
		TransmissionBlockEntity box = startTwinWithBox(helper, 6);
		helper.runAtTickTime(1200, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			KineticBlockEntity out = helper.getBlockEntity(TWIN_OUT);
			float in = crank.getSpeed();
			float outSpeed = out.getSpeed();
			limit.set(limitBefore);
			com.createengines.config.CEConfig.RPM_SCALE.set(scaleBefore);
			float engineRpm = summary(helper).rpm();
			float housingOne = ((KineticBlockEntity) helper.getBlockEntity(TestEngine.HOUSING)).getSpeed();
			float housingTwo = ((KineticBlockEntity) helper.getBlockEntity(TestEngine.HOUSING_2)).getSpeed();
			helper.assertTrue(Math.abs(in) > 256, "The engine should turn past 256 rpm: " + in);
			// The engine's rpm in the summary is what the shaft turns at, as the goggles show it
			helper.assertTrue(Math.abs(in - engineRpm) < Math.max(10, engineRpm * 0.1),
				"The shaft should follow the engine: engine " + engineRpm + " rpm, crank " + in + ", housings " + housingOne
					+ " and " + housingTwo + ", output " + outSpeed);
			helper.assertTrue(box.gear() == 6, "Sixth gear: " + box.gear());
			double expected = in / Gears.ratio(6);
			helper.assertTrue(Math.abs(outSpeed - expected) < expected * 0.02 + 1,
				"Sixth gear should turn the output at " + expected + " rpm (input " + in + "), not " + outSpeed);
			helper.succeed();
		});
	}

	/**
	 * Banjo's screenshots: the housing reads 818 rpm but its stress capacity is 9699.55 su, which is its 63 su/rpm at 154 rpm,
	 * so the shaft turns at 154 and the box's output at 36.15. Something holds the shaft under the engine.
	 */
	@GameTest(template = "empty", timeoutTicks = 2000)
	public static void aRotaryWithAStarterLeftOnStillDrivesItsShaftAtItsOwnSpeed(GameTestHelper helper) {
		TransmissionBlockEntity box = startRotaryWithBox(helper, 6);
		// The starter's redstone stays on
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.REDSTONE_BLOCK));
		helper.runAtTickTime(1500, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			KineticBlockEntity out = helper.getBlockEntity(OUT);
			float rpm = summary(helper).rpm();
			helper.assertTrue(Math.abs(crank.getSpeed() - rpm) < rpm * 0.1 + 2, "Engine " + rpm + " rpm, shaft " + crank.getSpeed()
				+ ", theoretical " + crank.getTheoreticalSpeed() + ", output " + out.getSpeed() + ", gear " + box.gear());
			helper.succeed();
		});
	}

	/** A slow source on the output side of the box: the engine may not overrun it, and the report must say why. */
	@GameTest(template = "empty", timeoutTicks = 2000)
	public static void aRotaryBehindASlowSourceOnItsOutputStillDrivesItsShaftAtItsOwnSpeed(GameTestHelper helper) {
		TransmissionBlockEntity box = startRotaryWithBox(helper, 6);
		helper.runAtTickTime(400, () -> {
			helper.setBlock(OUT.east(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
				.setValue(com.simibubi.create.content.kinetics.motor.CreativeMotorBlock.FACING, net.minecraft.core.Direction.WEST));
			((com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity) helper.getBlockEntity(OUT.east()))
				.generatedSpeed.setValue(36);
		});
		helper.runAtTickTime(1500, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			KineticBlockEntity out = helper.getBlockEntity(OUT);
			float rpm = summary(helper).rpm();
			helper.assertTrue(Math.abs(crank.getSpeed() - rpm) < rpm * 0.1 + 2, "Engine " + rpm + " rpm, shaft " + crank.getSpeed()
				+ ", theoretical " + crank.getTheoreticalSpeed() + ", output " + out.getSpeed() + ", gear " + box.gear());
			helper.succeed();
		});
	}

	/** Changing the dial on a running rotary moves the output to the new gear's speed. */
	@GameTest(template = "empty", timeoutTicks = 2000)
	public static void aRunningRotaryTransmissionObeysAChangeOfGear(GameTestHelper helper) {
		TransmissionBlockEntity box = startRotaryWithBox(helper, 3);
		int[] gears = {8, 5, Gears.TOP};
		for (int i = 0; i < gears.length; i++) {
			int gear = gears[i];
			helper.runAtTickTime(800 + i * 300, () -> box.panel.setValue(gear));
			helper.runAtTickTime(1000 + i * 300, () -> {
				KineticBlockEntity out = helper.getBlockEntity(OUT);
				helper.assertTrue(box.gear() == gear, "The box should be in gear " + gear + ", not " + box.gear()
					+ " (output " + out.getSpeed() + " rpm)");
				if (gear == Gears.TOP) {
					CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
					helper.assertTrue(Math.abs(Math.abs(out.getSpeed()) - Math.abs(crank.getSpeed())) < 1,
						"Direct drive should turn the output at the crank's speed: " + out.getSpeed() + " vs " + crank.getSpeed());
				}
			});
		}
		helper.runAtTickTime(1700, helper::succeed);
	}
}
