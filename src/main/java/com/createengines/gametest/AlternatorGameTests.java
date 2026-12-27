package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.alternator.AlternatorBlockEntity;
import com.createengines.content.battery.BatteryBlockEntity;
import com.createengines.registry.CEBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What an alternator remembers about its neighbours between ticks: blocks placed and broken beside a running one, a bank
 * that grows at its far end, and a tick that allocates nothing when there is nothing to charge.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class AlternatorGameTests {

	private static final BlockPos MOTOR = new BlockPos(1, 1, 1);
	private static final BlockPos ALTERNATOR = new BlockPos(2, 1, 1);
	private static final BlockPos BESIDE = new BlockPos(2, 1, 2);

	private static void running(GameTestHelper helper) {
		helper.setBlock(MOTOR, AllBlocks.CREATIVE_MOTOR.getDefaultState()
			.setValue(CreativeMotorBlock.FACING, Direction.EAST));
		CreativeMotorBlockEntity drive = helper.getBlockEntity(MOTOR);
		drive.generatedSpeed.setValue(64);
		helper.setBlock(ALTERNATOR, CEBlocks.ALTERNATOR.getDefaultState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.X));
	}

	private static float charge(GameTestHelper helper, BlockPos pos) {
		BatteryBlockEntity battery = helper.getBlockEntity(pos);
		return battery.charge();
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void aSinkPlacedBesideARunningAlternatorIsFedAtOnceAndABrokenOneIsLetGo(GameTestHelper helper) {
		running(helper);
		EnergyStorage[] sinks = new EnergyStorage[2];
		int[] atBreaking = new int[1];
		// Long enough for the alternator to have looked at the empty side every tick
		helper.runAtTickTime(40, () -> sinks[0] = TestEnergySinks.place(helper, BESIDE));
		helper.runAtTickTime(43, () -> {
			helper.assertTrue(sinks[0].getEnergyStored() > 0, "A sink placed mid-run is fed within a few ticks: " + sinks[0].getEnergyStored());
			helper.setBlock(BESIDE, Blocks.AIR);
			atBreaking[0] = sinks[0].getEnergyStored();
		});
		helper.runAtTickTime(60, () -> {
			helper.assertTrue(sinks[0].getEnergyStored() == atBreaking[0],
				"A broken sink is given nothing more: " + atBreaking[0] + ", then " + sinks[0].getEnergyStored());
			sinks[1] = TestEnergySinks.place(helper, BESIDE);
		});
		helper.runAtTickTime(63, () -> {
			helper.assertTrue(sinks[1].getEnergyStored() > 0, "and the one put back in its place is fed: " + sinks[1].getEnergyStored());
			helper.assertTrue(sinks[0].getEnergyStored() == atBreaking[0], "not the old one: " + sinks[0].getEnergyStored());
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void aBatteryPlacedBesideARunningAlternatorStartsCharging(GameTestHelper helper) {
		running(helper);
		helper.runAtTickTime(40, () -> helper.setBlock(BESIDE, CEBlocks.BATTERY.getDefaultState()));
		helper.runAtTickTime(45, () -> {
			helper.assertTrue(charge(helper, BESIDE) > 0, "A battery placed mid-run charges: " + charge(helper, BESIDE));
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void aBatteryAddedAtTheFarEndOfAnAttachedBankIsChargedToo(GameTestHelper helper) {
		running(helper);
		BlockPos middle = new BlockPos(2, 1, 3);
		BlockPos far = new BlockPos(2, 1, 4);
		helper.setBlock(BESIDE, CEBlocks.BATTERY.getDefaultState());
		helper.setBlock(middle, CEBlocks.BATTERY.getDefaultState());
		helper.runAtTickTime(40, () -> {
			helper.assertTrue(charge(helper, middle) > 0, "The bank is charging: " + charge(helper, middle));
			helper.setBlock(far, CEBlocks.BATTERY.getDefaultState());
		});
		// A bank is looked for again about once a second
		helper.runAtTickTime(90, () -> {
			helper.assertTrue(charge(helper, far) > 0, "A battery added two blocks from the alternator charges: " + charge(helper, far));
			helper.succeed();
		});
	}

	/**
	 * A full battery on one side and something drawing energy on another: every lookup an alternator makes in a tick.
	 * Sharing charge out between batteries with room still allocates, so this one has none.
	 */
	@GameTest(template = "empty", timeoutTicks = 200)
	public static void aRunningAlternatorWithNothingToChargeAllocatesNothingATick(GameTestHelper helper) {
		running(helper);
		helper.setBlock(BESIDE, CEBlocks.BATTERY.getDefaultState());
		EnergyStorage sink = TestEnergySinks.place(helper, ALTERNATOR.above());
		helper.runAtTickTime(5, () -> {
			BatteryBlockEntity battery = helper.getBlockEntity(BESIDE);
			battery.charge(Float.MAX_VALUE);
		});
		helper.runAtTickTime(80, () -> {
			AlternatorBlockEntity alternator = helper.getBlockEntity(ALTERNATOR);
			helper.assertTrue(alternator.getSpeed() != 0, "The alternator should be turning");
			int before = sink.getEnergyStored();
			double[] cost = StressRigs.cost(helper.getLevel(), helper.absolutePos(ALTERNATOR), 2000);
			// The first batch can run before the compiler has finished with the tick, and an allocation it removes then still
			// shows (40 bytes a tick in two of fourteen CI runs on 1.20.1). One that stays in the tick shows in every batch
			for (int batch = 1; batch < 5 && cost[1] >= 1; batch++)
				cost = StressRigs.cost(helper.getLevel(), helper.absolutePos(ALTERNATOR), 2000);
			helper.assertTrue(sink.getEnergyStored() > before, "The measured ticks fed the sink");
			org.slf4j.LoggerFactory.getLogger(AlternatorGameTests.class)
				.info("Alternator tick: {} ns, {} bytes allocated", Math.round(cost[0]), cost[1]);
			helper.assertTrue(cost[1] < 1, "An alternator with nothing to charge allocates nothing: " + cost[1] + " bytes a tick");
			helper.succeed();
		});
	}
}
