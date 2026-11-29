package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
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

	@GameTest(template = "empty", timeoutTicks = 500, batch = RATE)
	public static void aPartWornByHandIsNotCountedAsWearFromRunning(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		Tuning.wearRate = 1;
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.runAtTickTime(300, () -> {
			CylinderBlockEntity cylinder = helper.getBlockEntity(TestEngine.CYLINDER);
			cylinder.addWear(0.4, 0.4);
		});
		// Two whole wearing steps after it, none of which may count that jump
		for (int tick = 301; tick <= 345; tick++)
			helper.runAtTickTime(tick, () -> {
				CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
				float added = crank.controller()
					.wearAdded();
				helper.assertTrue(added < 0.01f, "Only running counts: " + added);
			});
		helper.runAtTickTime(450, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			helper.assertTrue(crank.controller()
				.wearAdded() > 0, "and a running engine adds some");
			helper.succeed();
		});
	}
}
