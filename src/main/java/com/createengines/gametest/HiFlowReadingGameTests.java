package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.HiFlowManifoldBlockEntity;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.registry.CEAirflowBlocks;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What a Hi-flow pipe's goggles are told when the other side of its cylinders cannot breathe at all. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class HiFlowReadingGameTests {

	/** A blocked intake opening is not "even" seen from the exhaust: both pipes say the intake side holds back. */
	@GameTest(template = "empty_large", timeoutTicks = 200)
	public static void aBlockedIntakeHoldsBackSeenFromTheExhaustToo(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockPos intake = TestEngine.AIR_INTAKE;
		BlockPos exhaust = TestEngine.EXHAUST;
		helper.setBlock(intake.above(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP));
		helper.setBlock(intake.above(2), Blocks.STONE);
		helper.setBlock(intake, CEAirflowBlocks.HI_FLOW_INTAKE_MANIFOLD.getDefaultState()
			.setValue(ManifoldBlock.CONNECTIONS.get(Direction.SOUTH), true)
			.setValue(ManifoldBlock.CONNECTIONS.get(Direction.UP), true));
		helper.setBlock(exhaust.above(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP));
		helper.setBlock(exhaust, CEAirflowBlocks.HI_FLOW_EXHAUST_MANIFOLD.getDefaultState()
			.setValue(ManifoldBlock.CONNECTIONS.get(Direction.EAST), true)
			.setValue(ManifoldBlock.CONNECTIONS.get(Direction.UP), true));
		helper.runAtTickTime(100, () -> {
			HiFlowManifoldBlockEntity.Reading in = helper.<HiFlowManifoldBlockEntity>getBlockEntity(intake)
				.reading();
			HiFlowManifoldBlockEntity.Reading out = helper.<HiFlowManifoldBlockEntity>getBlockEntity(exhaust)
				.reading();
			helper.assertTrue(in != null && in.side() == HiFlowManifoldBlockEntity.THIS_SIDE, "intake: " + in);
			helper.assertTrue(out != null && out.side() == HiFlowManifoldBlockEntity.OTHER_SIDE, "exhaust: " + out);
			helper.succeed();
		});
	}
}
