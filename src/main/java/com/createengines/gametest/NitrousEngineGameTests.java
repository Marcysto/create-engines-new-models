package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.vaporiser.NitrousVaporiserBlock;
import com.createengines.content.vaporiser.NitrousVaporiserBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CENitrousBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** An engine breathing through a Nitrous Vaporiser: the scan finds it, and it uses liquid only when switched on and running. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class NitrousEngineGameTests {

	private static final int LIQUID = 600;

	private static BlockPos rig(GameTestHelper helper, boolean switchedOn) {
		buildSingleCylinder(helper, true);
		BlockPos vaporiser = HEAD.east();
		helper.setBlock(TestEngine.AIR_INTAKE, Blocks.AIR);
		helper.setBlock(vaporiser.east(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.EAST));
		helper.setBlock(vaporiser, CENitrousBlocks.NITROUS_VAPORISER.getDefaultState()
			.setValue(NitrousVaporiserBlock.AXIS, Axis.X));
		NitrousVaporiserBlockEntity be = helper.getBlockEntity(vaporiser);
		be.tank()
			.fill(new FluidStack(CEFluids.NITROUS_OXIDE.get()
				.getSource(), LIQUID), FluidAction.EXECUTE);
		if (switchedOn)
			helper.setBlock(vaporiser.above(), Blocks.REDSTONE_BLOCK);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		return vaporiser;
	}

	@GameTest(template = "empty", timeoutTicks = 1700)
	public static void aSwitchedOnVaporiserUsesLiquidWhileTheEngineRuns(GameTestHelper helper) {
		BlockPos vaporiser = rig(helper, true);
		helper.runAtTickTime(900, () -> {
			EngineSummary summary = summary(helper);
			helper.assertTrue(summary.state() == EngineState.RUNNING,
				"The engine should run through the vaporiser: " + summary + ", cylinder " + cylinder(helper));
			EngineLayout layout = EngineScanner.scan(helper.getLevel(), helper.absolutePos(PRIMARY));
			helper.assertTrue(layout != null && layout.vaporisers()
				.size() == 1, "The scan should list the vaporiser on the engine: " + layout);
			NitrousVaporiserBlockEntity be = helper.getBlockEntity(vaporiser);
			int left = be.tank()
				.getFluidAmount();
			helper.assertTrue(left < LIQUID, "A running engine should have boiled some liquid off: " + left);
			helper.assertTrue(left > 0, "It should not be gone in a few seconds: " + left);
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 1700)
	public static void aSwitchedOffVaporiserKeepsItsLiquid(GameTestHelper helper) {
		BlockPos vaporiser = rig(helper, false);
		helper.runAtTickTime(900, () -> {
			helper.assertTrue(summary(helper).state() == EngineState.RUNNING, "The engine should run: " + summary(helper));
			NitrousVaporiserBlockEntity be = helper.getBlockEntity(vaporiser);
			helper.assertTrue(be.tank()
				.getFluidAmount() == LIQUID, "Nothing should be used with no signal: " + be.tank()
					.getFluidAmount());
			helper.succeed();
		});
	}
}
