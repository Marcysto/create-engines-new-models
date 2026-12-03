package com.createengines.gametest;

import java.util.function.IntConsumer;

import com.createengines.CreateEngines;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.registry.CEBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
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
