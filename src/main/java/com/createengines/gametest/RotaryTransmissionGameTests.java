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
