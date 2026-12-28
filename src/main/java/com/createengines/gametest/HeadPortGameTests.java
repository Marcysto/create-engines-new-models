package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.turbo.TurbochargerBlock;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.topology.CylinderFault;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Which duct a cylinder head or rotor housing takes for a port when it has two of one kind on it. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class HeadPortGameTests {

	/** On top of the head: the faces are read with this one before the west face, where the test engine's exhaust is. */
	private static final BlockPos ON_HEAD = HEAD.above();

	/**
	 * A turbo bolted to a head that already has an exhaust leaves the engine running through that one, is taken up as soon
	 * as it has an outlet of its own, and is let go again when that outlet is broken.
	 */
	@GameTest(template = "empty", timeoutTicks = 1400)
	public static void aDeadEndTurboLeavesTheHeadsWorkingExhaust(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		turbo(helper, ON_HEAD, Direction.UP);
		EngineLayout layout = scan(helper);
		assertBreathes(helper, layout);
		helper.assertTrue(layout.members()
			.contains(helper.absolutePos(ON_HEAD)), "The turbo stays part of the engine, so a change beside it is noticed");
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(900, () -> {
			helper.assertTrue(summary(helper).state() == EngineState.RUNNING,
				"Engine should run past the turbo: " + summary(helper) + ", cylinder " + cylinder(helper));
			helper.setBlock(ON_HEAD.south(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
				.setValue(PortOpeningBlock.FACING, Direction.SOUTH));
		});
		helper.runAtTickTime(1000, () -> {
			TurbochargerBlockEntity turbo = helper.getBlockEntity(ON_HEAD);
			helper.assertTrue(turbo.status() != null && turbo.status()
				.turbine(), "With an outlet the turbine should be on the engine's exhaust: " + turbo.status());
			helper.setBlock(ON_HEAD.south(), Blocks.AIR);
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(helper.getTick() > 1100, "The outlet is not broken yet");
			TurbochargerBlockEntity turbo = helper.getBlockEntity(ON_HEAD);
			helper.assertTrue(turbo.status() == null, "Back to a dead end, the turbo should stop: " + turbo.status());
			helper.assertTrue(summary(helper).state() == EngineState.RUNNING, "And the engine keep running: " + summary(helper));
		});
	}

	@GameTest(template = "empty")
	public static void aDeadEndTurboAloneStillReadsBlocked(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		helper.setBlock(EXHAUST, Blocks.AIR);
		turbo(helper, ON_HEAD, Direction.UP);
		int faults = scan(helper).cylinders()
			.get(0)
			.faults();
		helper.assertTrue(CylinderFault.EXHAUST_BLOCKED.in(faults), "Nowhere for the gas to go: faults " + faults);
		helper.succeed();
	}

	/** The compressor side of a turbo turned to face the head hides the air intake no more than the turbine side does. */
	@GameTest(template = "empty")
	public static void aDeadEndCompressorLeavesTheHeadsWorkingIntake(GameTestHelper helper) {
		buildSingleCylinder(helper, true);
		turbo(helper, ON_HEAD, Direction.DOWN);
		assertBreathes(helper, scan(helper));
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aDeadEndTurboLeavesARotorHousingsWorkingExhaust(GameTestHelper helper) {
		TestEngine.buildRotary(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		// Under the housing, which is read before its exhaust on top; the turbine faces up into it
		turbo(helper, TestEngine.HOUSING.below(), Direction.DOWN);
		assertBreathes(helper, scan(helper));
		helper.succeed();
	}

	private static void turbo(GameTestHelper helper, BlockPos pos, Direction compressor) {
		helper.setBlock(pos, CEBlocks.TURBOCHARGER.getDefaultState()
			.setValue(TurbochargerBlock.FACING, compressor));
	}

	private static EngineLayout scan(GameTestHelper helper) {
		return EngineScanner.scan(helper.getLevel(), helper.absolutePos(PRIMARY));
	}

	private static void assertBreathes(GameTestHelper helper, EngineLayout layout) {
		helper.assertTrue(!layout.cylinders()
			.isEmpty(), "No cylinders found");
		for (EngineLayout.Cylinder cylinder : layout.cylinders())
			helper.assertTrue(!CylinderFault.intakeShut(cylinder.faults()) && !CylinderFault.exhaustShut(cylinder.faults()),
				"Should breathe through its working ducts: faults " + cylinder.faults());
	}
}
