package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A turning engine with no torque of its own lends its network capacity only while it coasts with nothing turning it. While
 * another source turns it, the lent capacity had no fuel behind it, so one weak source and a dry engine could carry any load.
 * Test engines as in {@link EngineGameTests}.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DryCarryGameTests {

	/** On the west end of the crankshaft, where the spark engine's alternator goes. */
	private static final BlockPos DRIVE = TestEngine.ALTERNATOR;
	private static final int DRIVE_RPM = 32;

	/** A dry engine with no starter, its crank turned by a creative motor, with two presses on its output. */
	private static void build(GameTestHelper helper) {
		buildSingleCylinder(helper, false);
		helper.setBlock(STARTER_POWER, Blocks.AIR);
		helper.setBlock(STARTER, Blocks.AIR);
		helper.setBlock(TestEngine.MOTOR, Blocks.AIR);
		helper.setBlock(DRIVE, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.EAST));
		((CreativeMotorBlockEntity) helper.getBlockEntity(DRIVE)).generatedSpeed.setValue(DRIVE_RPM);
		helper.setBlock(PRESS, alongX(AllBlocks.SHAFT.getDefaultState()));
		placePresses(helper, 2);
	}

	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aDryEngineTurnedByAMotorLendsNoCapacity(GameTestHelper helper) {
		build(helper);
		helper.runAtTickTime(300, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			helper.assertTrue(crank.getTheoreticalSpeed() != 0 && crank.networkStress() > 0,
				"The motor should turn the loaded line: speed " + crank.getTheoreticalSpeed() + ", stress " + crank.networkStress());
			helper.assertTrue(crank.publishedCapacity() == 0,
				"A dry engine something else turns has nothing to lend: " + crank.publishedCapacity() + " per RPM against "
					+ crank.networkStress() + " SU");
			helper.succeed();
		});
	}

	/** The carry is kept for the coast: when the drive lets go, the dry engine carries its line at once, so it is not overstressed. */
	@GameTest(template = "empty_large", timeoutTicks = 400)
	public static void aDryEngineStillCarriesItsLineOnceTheDriveLetsGo(GameTestHelper helper) {
		build(helper);
		helper.runAtTickTime(300, () -> helper.setBlock(DRIVE, Blocks.AIR));
		helper.runAtTickTime(305, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			helper.assertTrue(crank.getTheoreticalSpeed() != 0, "The engine should still be coasting");
			helper.assertTrue(crank.publishedCapacity() > 0 && !crank.isOverStressed(),
				"A coasting engine carries its line: capacity " + crank.publishedCapacity() + ", overstressed "
					+ crank.isOverStressed());
			helper.succeed();
		});
	}
}
