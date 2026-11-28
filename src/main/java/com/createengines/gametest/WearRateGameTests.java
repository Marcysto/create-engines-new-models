package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.engine.sim.Tuning;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** {@code balance.wearRate} on a running engine. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class WearRateGameTests {

	// The rate is one setting for the whole server, so this runs alone in its own batch
	private static final String RATE = "wear-rate";

	@AfterBatch(batch = RATE)
	public static void restore(ServerLevel level) {
		Tuning.wearRate = 1;
		GameTestConfig.wearMode(false);
	}

	@GameTest(template = "empty", timeoutTicks = 500, batch = RATE)
	public static void aWearRateOfZeroStopsARunningEngineWearing(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		Tuning.wearRate = 0;
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.runAtTickTime(300, () -> {
			CylinderBlockEntity cylinder = helper.getBlockEntity(TestEngine.CYLINDER);
			helper.assertTrue(cylinder.pistonWear() == 0 && cylinder.rodWear() == 0, "Nothing wears at a rate of 0: " + cylinder.pistonWear());
			Tuning.wearRate = 1;
		});
		helper.runAtTickTime(450, () -> {
			CylinderBlockEntity cylinder = helper.getBlockEntity(TestEngine.CYLINDER);
			helper.assertTrue(cylinder.pistonWear() > 0, "and it wears once the rate is back: " + cylinder.pistonWear());
			helper.succeed();
		});
	}
}
