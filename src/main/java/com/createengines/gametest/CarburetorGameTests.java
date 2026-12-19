package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.CarburetorBlockEntity;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.sim.CycleResult;
import com.createengines.engine.topology.CylinderFault;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The carburetor: it mixes the fuel for its intake, so a head with no Fuel Injector runs. Test engines as in {@link EngineGameTests}. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class CarburetorGameTests {

	private static void fit(GameTestHelper helper, boolean carburetor) {
		buildSingleCylinder(helper, true);
		helper.setBlock(HEAD, helper.getBlockState(HEAD)
			.setValue(CylinderHeadBlock.HAS_INJECTOR, false));
		BlockPos intake = TestEngine.AIR_INTAKE;
		helper.setBlock(intake, Blocks.AIR);
		helper.setBlock(intake, placePipe(helper, carburetor ? CEBlocks.CARBURETOR.get() : CEBlocks.INTAKE_MANIFOLD.get(), intake));
		helper.setBlock(intake.west(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.WEST));
	}

	/** A head with no injector is a fault, as it always was, unless a carburetor sits in its intake. */
	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aHeadWithNoInjectorStillFaultsOnAPlainIntake(GameTestHelper helper) {
		fit(helper, false);
		helper.runAtTickTime(60, () -> {
			helper.assertTrue(CylinderFault.NO_INJECTOR.in(cylinder(helper).faults()),
				"A plain intake should not stand in for the injector");
			helper.succeed();
		});
	}

	/** The carburetor feeds a head with no injector at its one rich mixture, and belongs to the engine. */
	@GameTest(template = "empty", timeoutTicks = 1300)
	public static void aCarburetorFeedsAHeadWithNoInjector(GameTestHelper helper) {
		fit(helper, true);
		BlockPos intake = TestEngine.AIR_INTAKE;
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(900, () -> {
			CylinderStatus status = cylinder(helper);
			helper.assertFalse(CylinderFault.NO_INJECTOR.in(status.faults()), "The carburetor should stand in for the injector: " + status);
			helper.assertTrue(status.result() == CycleResult.FIRED,
				"Engine should run on the carburetor: " + status + ", " + summary(helper));
			helper.assertTrue(status.mixture() > 1.0f && status.mixture() < 1.3f,
				"The shot should be held near 1.15 times balanced: " + status);
			CarburetorBlockEntity carburetor = helper.getBlockEntity(intake);
			helper.assertTrue(carburetor.onEngine(), "The carburetor should belong to the engine");
			helper.succeed();
		});
	}
}
