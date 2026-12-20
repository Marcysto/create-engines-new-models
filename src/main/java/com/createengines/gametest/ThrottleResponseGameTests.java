package com.createengines.gametest;

import java.util.function.IntConsumer;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlock;
import com.createengines.content.head.CylinderHeadBlock;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.tool.TimingToolItem;
import com.createengines.engine.topology.FiringPlanner;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * How soon the shaft answers when an engine is asked for more, and that answering sooner does not ask more of Create than
 * it will stand. The tick limits sit between what was measured when the response was quickened (see docs/DESIGN.md) and
 * what the engines took before.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class ThrottleResponseGameTests {

	private static final int CHANGE = 400;

	/** A target block gives whatever signal it is set to, as long as the block itself is not replaced. */
	private static void signal(GameTestHelper helper, BlockPos at, int power) {
		BlockState state = Blocks.TARGET.defaultBlockState();
		if (!helper.getBlockState(at)
			.is(Blocks.TARGET))
			helper.setBlock(at, state);
		helper.setBlock(at, state.setValue(BlockStateProperties.POWER, power));
	}

	private static float shaft(GameTestHelper helper) {
		CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
		return Math.abs(crank.getGeneratedSpeed());
	}

	/** Changes the signal from {@code from} to {@code to} and wants the shaft 5% faster within {@code limit} ticks. */
	private static void climbs(GameTestHelper helper, String name, IntConsumer set, int from, int to, int limit) {
		helper.runAtTickTime(1, () -> set.accept(from));
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		float[] before = new float[1];
		helper.runAtTickTime(CHANGE, () -> {
			before[0] = shaft(helper);
			helper.assertTrue(before[0] > 0, "The engine should be running before it is asked for more");
			set.accept(to);
		});
		EveryTick.run(helper, () -> {
			long since = helper.getTick() - CHANGE;
			if (since <= 0 || shaft(helper) < before[0] * 1.05f)
				return;
			CreateEngines.LOGGER.info("[throttleresponse] {}: {} ticks from {} RPM", name, since, before[0]);
			helper.assertTrue(since <= limit, name + ": the shaft took " + since + " ticks to answer, at most " + limit);
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 700, batch = "throttle-response")
	public static void aFuelRackIsAnsweredAtOnce(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockPos at = TestEngine.LOBE.above();
		climbs(helper, "fuel rack", power -> signal(helper, at, power), 8, 0, 30);
	}

	@GameTest(template = "empty", timeoutTicks = 700, batch = "throttle-response")
	public static void aThrottleBodyIsAnsweredAtOnce(GameTestHelper helper) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockPos body = TestEngine.AIR_INTAKE;
		helper.setBlock(body, Blocks.AIR);
		helper.setBlock(body, EngineRigs.placePipe(helper, CEBlocks.THROTTLE.get(), body));
		helper.setBlock(body.west(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.WEST));
		BlockPos at = body.above();
		climbs(helper, "throttle body", power -> signal(helper, at, power), 6, 15, 50);
	}

	/**
	 * The note follows the engine's summary, which used to go out only with a new shaft speed or every 10 ticks: a stabbed
	 * throttle was heard as late as the first speed worth sending. Now it goes out every couple of ticks while one settles.
	 */
	@GameTest(template = "empty", timeoutTicks = 700, batch = "throttle-response")
	public static void aStabbedThrottleIsHeardWithinTicks(GameTestHelper helper) {
		TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockPos body = TestEngine.AIR_INTAKE;
		helper.setBlock(body, Blocks.AIR);
		helper.setBlock(body, EngineRigs.placePipe(helper, CEBlocks.THROTTLE.get(), body));
		helper.setBlock(body.west(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.WEST));
		BlockPos at = body.above();
		helper.runAtTickTime(1, () -> signal(helper, at, 6));
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		Object[] before = new Object[1];
		helper.runAtTickTime(CHANGE, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			before[0] = crank.summary();
			helper.assertTrue(before[0] != null, "The engine should have a summary before it is stabbed");
			signal(helper, at, 15);
		});
		EveryTick.run(helper, () -> {
			long since = helper.getTick() - CHANGE;
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			if (since <= 0 || crank.summary() == before[0])
				return;
			CreateEngines.LOGGER.info("[throttleresponse] summary: {} ticks to change", since);
			helper.assertTrue(since <= 4, "the note was told " + since + " ticks after the stab, at most 4");
			helper.succeed();
		});
	}

	/**
	 * An evenly firing twin: its crank surges twice a cycle, so the shaft is told the mean over half a cycle, which lags half
	 * as much as the single's whole cycle. Measured 23 ticks with the whole cycle, 20 with the half.
	 */
	@GameTest(template = "empty", timeoutTicks = 700, batch = "throttle-response")
	public static void aFuelRackOnAnEvenTwinIsAnsweredSooner(GameTestHelper helper) {
		buildTwin(helper);
		BlockPos at = TestEngine.LOBE.above();
		climbs(helper, "fuel rack, even twin", power -> signal(helper, at, power), 8, 0, 21);
	}

	/**
	 * The test engine with a second throw, cylinder and head where its plain shaft was, the second head's lobe on the same
	 * cam line, both timed by the Timing Tool to fire a turn apart.
	 */
	private static void buildTwin(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockPos second = new BlockPos(4, 2, 2);
		helper.setBlock(second, TestEngine.axisX(CEBlocks.CRANK_THROW.getDefaultState()));
		helper.setBlock(second.above(), CEBlocks.CYLINDER.getDefaultState()
			.setValue(CylinderBlock.FACING, Direction.UP)
			.setValue(CylinderBlock.HAS_PISTON, true)
			.setValue(CylinderBlock.HAS_ROD, true));
		BlockPos head = second.above(2);
		helper.setBlock(head, CEBlocks.CYLINDER_HEAD.getDefaultState()
			.setValue(CylinderHeadBlock.FACING, Direction.UP)
			.setValue(CylinderHeadBlock.HAS_INJECTOR, true));
		helper.setBlock(head.north(), CEBlocks.AIR_INTAKE.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.NORTH));
		helper.setBlock(head.above(), CEBlocks.EXHAUST_OUTLET.getDefaultState()
			.setValue(PortOpeningBlock.FACING, Direction.UP));
		helper.setBlock(head.south(), TestEngine.axisX(CEBlocks.CAM_LOBE.getDefaultState()));
		CylinderHeadBlockEntity entity = helper.getBlockEntity(head);
		entity.oilTank()
			.fill(new FluidStack(CEFluids.ENGINE_OIL.get()
				.getSource(), 250), FluidAction.EXECUTE);
		entity.tank()
			.fill(new FluidStack(CEFluids.DIESEL.get()
				.getSource(), 250), FluidAction.EXECUTE);
		TimingToolItem.Result timed = TimingToolItem.apply(helper.getLevel(), helper.absolutePos(TestEngine.THROW),
			FiringPlanner.Style.SMOOTH);
		helper.assertTrue(timed != null && timed.plan() != null, "The twin should be timed: " + timed);
		CreateEngines.LOGGER.info("[throttleresponse] even twin timed: {}", timed);
	}

	@GameTest(template = "empty", timeoutTicks = 700, batch = "throttle-response")
	public static void aGovernorIsAnsweredAtOnce(GameTestHelper helper) {
		BlockPos at = governed(helper);
		climbs(helper, "governor", power -> signal(helper, at, power), 8, 15, 30);
	}

	/** The diesel test engine with a governor set to 160 RPM; returns where its signal goes, clear of the camshaft. */
	private static BlockPos governed(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockPos at = new BlockPos(3, 3, 2);
		helper.setBlock(at, CEBlocks.GOVERNOR.getDefaultState());
		GovernorBlockEntity governor = helper.getBlockEntity(at);
		governor.target.setValue(160);
		return at.north();
	}

	/**
	 * A throttle pumped back and forth keeps the shaft being told of its speed as often as it ever is. Create counts every
	 * block of a network as flickering each time its source speeds up, and breaks one past its limit.
	 */
	@GameTest(template = "empty", timeoutTicks = 1500, batch = "throttle-response")
	public static void aPumpedThrottleBreaksNothing(GameTestHelper helper) {
		BlockPos at = governed(helper);
		helper.runAtTickTime(1, () -> signal(helper, at, 8));
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		for (int tick = CHANGE, turn = 0; tick < 1400; tick += 40, turn++) {
			int power = turn % 2 == 0 ? 15 : 8;
			helper.runAtTickTime(tick, () -> signal(helper, at, power));
		}
		helper.runAtTickTime(1450, () -> {
			for (BlockPos pos : new BlockPos[] {TestEngine.PRIMARY, TestEngine.THROW, new BlockPos(5, 2, 2), TestEngine.LOBE,
				new BlockPos(5, 3, 3), new BlockPos(6, 4, 3)})
				helper.assertTrue(!helper.getBlockState(pos)
					.isAir(), "A block of the engine was broken: " + pos);
			helper.assertTrue(shaft(helper) > 0, "The engine should still be turning");
			helper.succeed();
		});
	}
}
