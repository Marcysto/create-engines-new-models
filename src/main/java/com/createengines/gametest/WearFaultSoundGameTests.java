package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.FaultBeat;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;

/** What the client is told of the wear mode's faults, so that the engine's note can sound them where they belong. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class WearFaultSoundGameTests {

	private static final String BATCH = "wear-fault-sounds";

	@AfterBatch(batch = BATCH)
	public static void restore(ServerLevel level) {
		GameTestConfig.wearMode(false);
	}

	private static EngineSummary summary(GameTestHelper helper) {
		CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
		EngineSummary summary = crank.summary();
		if (summary == null)
			helper.fail("the crankshaft has no engine", TestEngine.PRIMARY);
		return summary;
	}

	private static long count(EngineSummary summary, FaultBeat.Kind kind) {
		return Arrays.stream(summary.sound().faults()).filter(beat -> FaultBeat.kind(beat) == kind).count();
	}

	@GameTest(template = "empty", timeoutTicks = 500, batch = BATCH)
	public static void aWornRodAndThenABlownGasketAreHeardWhereTheirCylinderFires(GameTestHelper helper) {
		GameTestConfig.wearMode(true);
		TestEngine.build(helper.getLevel(), helper.absolutePos(net.minecraft.core.BlockPos.ZERO), true);
		float[] firesAt = new float[1];
		helper.runAtTickTime(100, () -> {
			helper.assertTrue(summary(helper).sound().faults().length == 0, "A new engine has nothing to be heard: "
				+ Arrays.toString(summary(helper).sound().faults()));
			firesAt[0] = summary(helper).firingAngles()[0];
			CylinderBlockEntity cylinder = helper.getBlockEntity(TestEngine.CYLINDER);
			cylinder.addWear(0, 0.45);
		});
		helper.runAtTickTime(140, () -> {
			EngineSummary summary = summary(helper);
			helper.assertTrue(count(summary, FaultBeat.Kind.ROD) == 2, "A worn rod knocks twice in the cycle: "
				+ Arrays.toString(summary.sound().faults()));
			CompoundTag tag = summary.write();
			EngineSummary synced = EngineSummary.read(tag);
			helper.assertTrue(Arrays.equals(synced.sound().faults(), summary.sound().faults()), "The faults are synced");
			CylinderHeadBlockEntity head = helper.getBlockEntity(TestEngine.HEAD);
			head.blow();
		});
		helper.runAtTickTime(300, () -> {
			int[] faults = summary(helper).sound().faults();
			helper.assertTrue(faults.length == 1 && FaultBeat.kind(faults[0]) == FaultBeat.Kind.GASKET,
				"A blown cylinder chuffs and nothing else: " + Arrays.toString(faults));
			helper.assertTrue(Math.abs(FaultBeat.angle(faults[0]) - firesAt[0]) < 0.11f,
				"where it used to fire, " + firesAt[0] + ", not " + FaultBeat.angle(faults[0]));
			GameTestConfig.wearMode(false);
			helper.succeed();
		});
	}
}
