package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.config.CEConfig;
import com.createengines.content.starter.StarterBlock;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Plain shafts and cogwheels turning with the crank one to one are part of the engine (see {@code EngineDriveline}):
 * flywheels and alternators on them join it, a gear-up does not, and a starter still has to sit on the crankshaft. The test
 * engine's line runs on through a shaft at (4, 2, 2) to a cogwheel at (5, 2, 2); a cogwheel beside that at (5, 2, 1) turns
 * the other way at the same speed.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DrivelineGameTests {

	private static final BlockPos BESIDE_COG = new BlockPos(5, 2, 1);

	private static EngineLayout scan(GameTestHelper helper) {
		EngineLayout layout = EngineScanner.scan(helper.getLevel(), helper.absolutePos(PRIMARY));
		if (layout == null)
			helper.fail("The engine should scan");
		return layout;
	}

	/** A flywheel on a shaft geared to the crank one to one adds its mass, and the gearing joins the engine. */
	@GameTest(template = "empty")
	public static void aFlywheelGearedOneToOneAddsItsInertia(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		helper.assertTrue(scan(helper).flywheelInertia() == 0, "No flywheel yet");
		cog(helper, BESIDE_COG);
		helper.setBlock(new BlockPos(6, 2, 1), alongX(AllBlocks.FLYWHEEL.getDefaultState()));

		EngineLayout layout = scan(helper);
		helper.assertTrue(Math.abs(layout.flywheelInertia() - CEConfig.FLYWHEEL_INERTIA.get()) < 1e-9,
			"The geared flywheel should add its inertia: " + layout.flywheelInertia());
		helper.assertTrue(layout.members()
			.contains(helper.absolutePos(BESIDE_COG)), "The cogwheel turning with the crank is part of the engine");
		helper.succeed();
	}

	/**
	 * A flywheel behind a large cogwheel turns at half the crank's speed, so it is not on the engine's shaft: it adds nothing,
	 * though the crank does turn it.
	 */
	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aFlywheelBehindAGearChangeIsNotTheEngines(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		BlockPos flywheel = new BlockPos(6, 1, 1);
		helper.setBlock(new BlockPos(5, 1, 1), alongX(AllBlocks.LARGE_COGWHEEL.getDefaultState()));
		helper.setBlock(flywheel, alongX(AllBlocks.FLYWHEEL.getDefaultState()));

		helper.runAtTickTime(100, () -> {
			helper.assertTrue(scan(helper).flywheelInertia() == 0, "A flywheel at half speed should add nothing");
			KineticBlockEntity wheel = helper.getBlockEntity(flywheel);
			helper.assertTrue(wheel.getSpeed() != 0, "The crank should be turning it through the large cogwheel");
			helper.succeed();
		});
	}

	/** An alternator on a shaft geared to the crank one to one is one of the engine's. */
	@GameTest(template = "empty")
	public static void anAlternatorOnAGearedShaftBelongsToTheEngine(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		BlockPos alternator = new BlockPos(6, 2, 1);
		helper.assertTrue(scan(helper).alternators()
			.isEmpty(), "No alternator yet");
		cog(helper, BESIDE_COG);
		helper.setBlock(alternator, alongX(CEBlocks.ALTERNATOR.getDefaultState()));

		helper.assertTrue(scan(helper).alternators()
			.contains(helper.absolutePos(alternator)), "An alternator driven by the geared cogwheel should be the engine's");
		helper.succeed();
	}

	/** A starter facing a shaft of the driveline is not the engine's: a starter has to sit on the crankshaft itself. */
	@GameTest(template = "empty")
	public static void aStarterOnTheDrivelineIsNotTheEngines(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		BlockPos starter = new BlockPos(4, 1, 2);
		helper.setBlock(starter, CEBlocks.STARTER.getDefaultState()
			.setValue(StarterBlock.FACING, Direction.UP));

		EngineLayout layout = scan(helper);
		helper.assertTrue(layout.starters()
			.contains(helper.absolutePos(STARTER)), "The starter on the crankshaft is the engine's");
		helper.assertFalse(layout.starters()
			.contains(helper.absolutePos(starter)), "A starter on the shaft beyond the crankshaft should not be");
		helper.succeed();
	}
}
