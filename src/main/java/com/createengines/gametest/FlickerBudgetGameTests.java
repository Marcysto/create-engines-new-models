package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.transmission.TransmissionBlockEntity;
import com.createengines.content.governor.GovernorBlockEntity;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Create adds 5 to a block's flicker score each time it stops or starts, takes 1 off a tick, and breaks the block past 128.
 * Every speed an engine sends stops and starts its whole network (10), as often as once in 10 ticks, which by itself only
 * just drains; so everything else that stops a line (a shift, a second box) must leave room for it. These lines shift as
 * fast as they are asked to while the speed behind them keeps changing, and nothing in them may break.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class FlickerBudgetGameTests {

	private static final int LIMIT = 128;

	/**
	 * Two transmissions one after the other behind a source that changes speed every 10 ticks, each asked to shift every
	 * 20. The shafts past the second box are stopped by both boxes' shifts and by the source.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 1400)
	public static void twoTransmissionsInARowBreakNothing(GameTestHelper helper) {
		BlockPos motor = new BlockPos(0, 1, 1);
		helper.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.EAST));
		line(helper, 1, 1, 1);
		int[] worst = watch(helper, 1, 1, 1, 8);
		for (int step = 0; step < 120; step++) {
			int speed = step % 2 == 0 ? 200 : 240;
			int first = step % 4 < 2 ? 7 : 9;
			int second = (step + 1) % 4 < 2 ? 7 : 9;
			helper.runAtTickTime(10 + step * 10, () -> {
				box(helper, new BlockPos(1, 1, 1)).panel.setValue(first);
				box(helper, new BlockPos(5, 1, 1)).panel.setValue(second);
				((CreativeMotorBlockEntity) helper.getBlockEntity(motor)).generatedSpeed.setValue(speed);
			});
		}
		helper.runAtTickTime(1300, () -> {
			intact(helper, 1, 1, 1, 8);
			CreateEngines.LOGGER.info("[flicker] two boxes in a row: worst {}", worst[0]);
			helper.succeed();
		});
	}

	/**
	 * A governed engine pumped between two speeds, which keeps it sending speeds as often as it ever does, with a
	 * transmission behind it asked to shift every 20 ticks.
	 */
	@GameTest(template = "empty_large", timeoutTicks = 1700)
	public static void aRevvingEngineAndAShiftingBoxBreakNothing(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockPos governor = new BlockPos(3, 3, 2);
		helper.setBlock(governor, CEBlocks.GOVERNOR.getDefaultState());
		((GovernorBlockEntity) helper.getBlockEntity(governor)).target.setValue(160);
		BlockPos signal = governor.north();
		// Past the cogwheel that drives the camshaft: shaft, box, shafts, box, shafts
		line(helper, 6, 2, 2);
		int[] worst = watch(helper, 1, 2, 2, 13);
		helper.runAtTickTime(1, () -> signal(helper, signal, 8));
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		for (int tick = 400, turn = 0; tick < 1500; tick += 40, turn++) {
			int power = turn % 2 == 0 ? 15 : 8;
			helper.runAtTickTime(tick, () -> signal(helper, signal, power));
		}
		for (int tick = 400, step = 0; tick < 1500; tick += 20, step++) {
			int gear = step % 2 == 0 ? 7 : 9;
			helper.runAtTickTime(tick, () -> box(helper, new BlockPos(6, 2, 2)).panel.setValue(gear));
		}
		helper.runAtTickTime(1600, () -> {
			intact(helper, 1, 2, 2, 13);
			helper.assertTrue(helper.getBlockState(TestEngine.THROW)
				.is(CEBlocks.CRANK_THROW.get()), "The crank throw was broken");
			CreateEngines.LOGGER.info("[flicker] revving engine and a box: worst {}", worst[0]);
			helper.succeed();
		});
	}

	/**
	 * A speed sent while the engine runs is not a real stop and start, and is not kept in the flicker score: a governed
	 * engine pumped between two speeds, with plain shafts behind it, never climbs, and keeps sending speeds (none waits).
	 */
	@GameTest(template = "empty_large", timeoutTicks = 1500)
	public static void aRevvingEngineLeavesNoFlickerBehind(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		BlockPos governor = new BlockPos(3, 3, 2);
		helper.setBlock(governor, CEBlocks.GOVERNOR.getDefaultState());
		((GovernorBlockEntity) helper.getBlockEntity(governor)).target.setValue(160);
		BlockPos signal = governor.north();
		for (int i = 0; i < 6; i++)
			helper.setBlock(new BlockPos(6 + i, 2, 2), AllBlocks.SHAFT.getDefaultState()
				.setValue(BlockStateProperties.AXIS, Axis.X));
		int[] worst = new int[1];
		helper.runAtTickTime(1, () -> signal(helper, signal, 8));
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		for (int tick = 400, turn = 0; tick < 1300; tick += 40, turn++) {
			int power = turn % 2 == 0 ? 15 : 8;
			helper.runAtTickTime(tick, () -> signal(helper, signal, power));
		}
		EveryTick.run(helper, () -> {
			if (helper.getTick() < 400)
				return;
			for (int x = 6; x <= 11; x++)
				if (helper.getLevel()
					.getBlockEntity(helper.absolutePos(new BlockPos(x, 2, 2))) instanceof KineticBlockEntity k)
					worst[0] = Math.max(worst[0], k.getFlickerScore());
		});
		helper.runAtTickTime(1400, () -> {
			CreateEngines.LOGGER.info("[flicker] revving engine, plain shafts: worst {}", worst[0]);
			helper.assertTrue(worst[0] <= 20, "Speeds sent while running still counted: worst score " + worst[0]);
			helper.succeed();
		});
	}

	/** Box, three shafts, box, three shafts, along x from {@code x0}. */
	private static void line(GameTestHelper helper, int x0, int y, int z) {
		for (int i = 0; i < 8; i++) {
			BlockState state = i == 0 || i == 4 ? CEBlocks.TRANSMISSION.getDefaultState() : AllBlocks.SHAFT.getDefaultState();
			helper.setBlock(new BlockPos(x0 + i, y, z), state.setValue(BlockStateProperties.AXIS, Axis.X));
		}
	}

	/** Fails the moment any kinetic block on the row from {@code x0} to {@code x1} gets near Create's limit. */
	private static int[] watch(GameTestHelper helper, int x0, int y, int z, int x1) {
		int[] worst = new int[1];
		EveryTick.run(helper, () -> {
			for (int x = x0; x <= x1; x++)
				if (helper.getLevel()
					.getBlockEntity(helper.absolutePos(new BlockPos(x, y, z))) instanceof KineticBlockEntity k)
					worst[0] = Math.max(worst[0], k.getFlickerScore());
			helper.assertTrue(worst[0] <= LIMIT - 10, "A block's flicker score reached " + worst[0] + " of Create's " + LIMIT);
		});
		return worst;
	}

	private static void intact(GameTestHelper helper, int x0, int y, int z, int x1) {
		for (int x = x0; x <= x1; x++) {
			BlockPos pos = new BlockPos(x, y, z);
			helper.assertTrue(!helper.getBlockState(pos)
				.isAir(), "A block was broken: " + pos);
		}
	}

	private static TransmissionBlockEntity box(GameTestHelper helper, BlockPos at) {
		helper.assertTrue(helper.getBlockState(at)
			.is(CEBlocks.TRANSMISSION.get()), "The transmission at " + at + " was broken");
		return helper.getBlockEntity(at);
	}

	private static void signal(GameTestHelper helper, BlockPos at, int power) {
		BlockState state = Blocks.TARGET.defaultBlockState();
		if (!helper.getBlockState(at)
			.is(Blocks.TARGET))
			helper.setBlock(at, state);
		helper.setBlock(at, state.setValue(BlockStateProperties.POWER, power));
	}
}
