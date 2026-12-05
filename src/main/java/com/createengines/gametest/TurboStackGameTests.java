package com.createengines.gametest;

import static com.createengines.gametest.EngineRigs.*;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.turbo.TurbochargerBlock;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.TurboStatus;
import com.createengines.engine.sim.Turbocharger;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A column of turbochargers stacked on the test engine's exhaust, touching side to side, so the exhaust and the intake both
 * run through every one in turn: a stack in series. Before 2.8.0 their ratios multiplied without limit (four reached 49 bar,
 * eight 193) and a stack of eight held on its starter lent the network 58 times what one turbo does. See {@code TurboStackTest}.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class TurboStackGameTests {

	/** What one turbo lets this engine lend, SU per RPM: 46.6 when measured. A stack may lend a few times that, never fifty. */
	private static final float ONE_TURBO_CAPACITY = 47;

	/** Four turbos at the strongest limit hold the charge near that limit, never beyond what one turbo can reach at the most. */
	@GameTest(template = "empty_large", timeoutTicks = 1400)
	public static void aColumnOfTurbosHoldsItsLimitInsteadOfCompounding(GameTestHelper helper) {
		build(helper, 4);
		helper.runAtTickTime(300, () -> helper.setBlock(STARTER_POWER, Blocks.AIR));
		float[] highest = {0};
		EveryTick.run(helper, () -> {
			if (helper.getTick() < 400)
				return;
			TurboStatus status = ((TurbochargerBlockEntity) helper.getBlockEntity(EXHAUST)).status();
			if (status != null)
				highest[0] = Math.max(highest[0], status.charge());
		});
		helper.runAtTickTime(1200, () -> {
			EngineSummary summary = summary(helper);
			helper.assertTrue(summary.state() == EngineState.RUNNING, "The stacked engine should run on its own: " + summary);
			helper.assertTrue(highest[0] > 0.5f, "The stack should spool: highest charge " + highest[0]);
			helper.assertTrue(highest[0] <= Turbocharger.MAX_STACK_BOOST + 0.01f,
				"The stack's charge should stay under one turbo's ceiling: " + highest[0] + " bar");
			helper.succeed();
		});
	}

	/** Eight turbos with the starter kept on: what the engine lends is bounded by what a turbo really gives, not a driven dynamometer's runaway. */
	@GameTest(template = "empty_large", timeoutTicks = 1200)
	public static void aStackHeldOnItsStarterLendsNoMoreThanAFewTurbosWould(GameTestHelper helper) {
		build(helper, 8);
		float[] highest = {0};
		EveryTick.run(helper, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(PRIMARY);
			highest[0] = Math.max(highest[0], crank.publishedCapacity());
		});
		helper.runAtTickTime(1000, () -> {
			helper.assertTrue(highest[0] < 4 * ONE_TURBO_CAPACITY,
				"A stack of eight held on its starter lent " + highest[0] + " SU per RPM; one turbo lends about " + ONE_TURBO_CAPACITY);
			helper.succeed();
		});
	}

	/** The test engine with a MAF sensor in its intake and {@code count} turbos up its exhaust at the strongest limit, kept fuelled. */
	private static void build(GameTestHelper helper, int count) {
		buildSingleCylinder(helper, true);
		for (int i = 0; i < count; i++) {
			BlockPos pos = EXHAUST.above(i);
			helper.setBlock(pos, CEBlocks.TURBOCHARGER.getDefaultState()
				.setValue(TurbochargerBlock.FACING, Direction.WEST));
			TurbochargerBlockEntity be = helper.getBlockEntity(pos);
			be.limit.setValue(TurbochargerBlockEntity.MAX_LIMIT);
		}
		BlockPos top = EXHAUST.above(count - 1);
		helper.setBlock(top.above(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP));
		helper.setBlock(top.south(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.SOUTH));
		BlockPos headPipe = TestEngine.AIR_INTAKE;
		helper.setBlock(headPipe, Blocks.AIR);
		helper.setBlock(headPipe, placePipe(helper, CEBlocks.MAF_SENSOR.get(), headPipe));
		BlockPos turboPipe = EXHAUST.north();
		helper.setBlock(turboPipe, placePipe(helper, CEBlocks.INTAKE_MANIFOLD.get(), turboPipe));
		for (int tick = 50; tick <= 1350; tick += 50)
			helper.runAtTickTime(tick, () -> {
				CylinderHeadBlockEntity head = helper.getBlockEntity(HEAD);
				head.tank()
					.fill(new FluidStack(CEFluids.DIESEL.get()
						.getSource(), 1000), FluidAction.EXECUTE);
			});
	}
}
