package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.pack.PackSize;
import com.createengines.content.pack.PackedDesign;
import com.createengines.content.pack.PackedEngine;
import com.createengines.content.pack.PackedEngineBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.WearKeeper;
import com.createengines.registry.CEPackBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Benchtop designer, stage 1 (docs/ROADMAP-3.0.md): wear and the goggles' figures inside a pack. Parts wear in a pack as they do
 * in the world, the wear is kept when the pack is saved and started again, and with the mode off nothing moves. The engine's
 * figures reach a client through the packed block's own sync.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PackWearGameTests {

	// Tests in one batch run at the same time, and the wear mode is a global: each batch holds tests that want one setting
	private static final String WEAR = "pack-wear-on";
	private static final String OFF = "pack-wear-off";
	private static final String SWITCH = "pack-wear-switch";
	private static final int TICKS = 1200;
	private static final BlockPos PACK = new BlockPos(12, 2, 2);

	@AfterBatch(batch = WEAR)
	public static void restoreTheModeAfterWear(ServerLevel level) {
		GameTestConfig.wearMode(false);
		GameTestConfig.wearRate(1);
	}

	@AfterBatch(batch = OFF)
	public static void restoreTheRateAfterOff(ServerLevel level) {
		GameTestConfig.wearRate(1);
	}

	@AfterBatch(batch = SWITCH)
	public static void restoreTheModeAfterSwitch(ServerLevel level) {
		GameTestConfig.wearMode(false);
	}

	private static float worn(PackedEngine pack) {
		return WearKeeper.total(pack.level(), pack.crank()
			.controller()
			.layout());
	}

	private static PackedEngine run(GameTestHelper helper, PackedDesign design) {
		PackedEngine pack = PackedEngine.start(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), design, PackSize.HALF);
		helper.assertTrue(pack != null, "The design should start");
		for (int i = 0; i < TICKS; i++)
			pack.tick();
		return pack;
	}

	@GameTest(template = "empty", batch = WEAR, timeoutTicks = 900)
	public static void partsWearInsideAPackAndTheWearIsKept(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		GameTestConfig.wearRate(10);
		PackedDesign design = PackedEngineGameTests.design(helper);
		PackedEngine pack = run(helper, design);
		float after = worn(pack);
		helper.assertTrue(after > 0, "The parts of a pack wear in wear mode: " + after);

		// What it has run is what is saved: a pack started from it carries the wear on, not new parts
		PackedEngine again = PackedEngine.start(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), pack.snapshot(), PackSize.HALF);
		helper.assertTrue(again != null, "The saved design starts again");
		helper.assertTrue(worn(again) == after, "The wear comes back with the design: " + worn(again) + " against " + after);
		helper.succeed();
	}

	@GameTest(template = "empty", batch = OFF, timeoutTicks = 900)
	public static void withTheModeOffNothingWearsInAPack(GameTestHelper helper) {
		GameTestConfig.wearMode(false);
		GameTestConfig.wearRate(10);
		PackedEngine pack = run(helper, PackedEngineGameTests.design(helper));
		helper.assertTrue(worn(pack) == 0, "Nothing wears with the mode off: " + worn(pack));
		helper.succeed();
	}

	/** An engine's wear mode is read when it is built, and a design level is in no topology index to be rebuilt: the pack does it. */
	@GameTest(template = "empty_large", batch = SWITCH, timeoutTicks = 400)
	public static void aPackCarriesOnWhenTheWearModeIsSwitched(GameTestHelper helper) {
		GameTestConfig.wearMode(false);
		helper.setBlock(PACK, CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.EAST)
			.setValue(ProperWaterloggedBlock.WATERLOGGED, false));
		PackedEngineBlockEntity pack = (PackedEngineBlockEntity) helper.getBlockEntity(PACK);
		pack.pack(PackedEngineGameTests.design(helper), PackSize.HALF);
		BlockPos starter = PackRigs.starter(helper, pack, TestEngine.MOTOR_RPM);
		// Left to run by itself before the switch: what carries on is the engine, not its starter
		helper.runAfterDelay(150, () -> PackRigs.clear(helper, starter));
		helper.runAfterDelay(170, () -> {
			PackedEngine before = pack.engine();
			helper.assertTrue(before != null && before.summary() != null, "The pack runs before the switch");
			GameTestConfig.wearMode(true);
			helper.runAfterDelay(60, () -> {
				PackedEngine after = pack.engine();
				helper.assertTrue(after != null && after != before, "The pack starts its engine again once the mode has changed");
				helper.assertTrue(after.summary() != null && after.summary()
					.state() == EngineState.RUNNING, "and it runs: " + after.summary());
				helper.succeed();
			});
		});
	}

	@GameTest(template = "empty_large", batch = OFF, timeoutTicks = 400)
	public static void aPackSendsItsEngineFiguresToTheClient(GameTestHelper helper) {
		GameTestConfig.wearMode(false);
		helper.setBlock(PACK, CEPackBlocks.PACKED_ENGINE.getDefaultState()
			.setValue(DirectionalKineticBlock.FACING, Direction.EAST)
			.setValue(ProperWaterloggedBlock.WATERLOGGED, false));
		PackedEngineBlockEntity pack = (PackedEngineBlockEntity) helper.getBlockEntity(PACK);
		helper.assertTrue(pack.summary() == null, "A pack with no engine has no figures to send");
		pack.pack(PackedEngineGameTests.design(helper), PackSize.QUARTER);
		helper.runAfterDelay(120, () -> {
			EngineSummary figures = pack.summary();
			helper.assertTrue(figures != null, "A running pack keeps what its engine reports: engine " + pack.engine() + ", refused " + pack.refused()
				+ ", inside " + (pack.engine() == null ? null : pack.engine()
					.summary()));
			CompoundTag packet = pack.getUpdateTag(helper.getLevel()
				.registryAccess());
			helper.assertTrue(packet.contains("Summary"), "The update sent to a client holds the figures");
			helper.assertTrue(!packet.contains("Design"), "and not the whole design, which a client has no use for");
			PackedEngineBlockEntity client = (PackedEngineBlockEntity) pack.getType()
				.create(helper.absolutePos(PACK), pack.getBlockState());
			client.handleUpdateTag(packet, helper.getLevel()
				.registryAccess());
			EngineSummary received = client.summary();
			helper.assertTrue(received != null && !received.differsFrom(figures), "The client reads the same figures: " + received);
			helper.assertTrue(client.size() == PackSize.QUARTER, "and the size: " + client.size());
			helper.succeed();
		});
	}
}
