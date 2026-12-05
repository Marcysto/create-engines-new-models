package com.createengines.gametest;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.InjectorHint;
import com.createengines.engine.sim.CycleResult;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The goggle hint for an injector at its limit reaches the client, and a status with no hint is sent as it always was. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class InjectorHintGameTests {

	@GameTest(template = "empty")
	public static void anInjectorHintSurvivesTheStatusSyncAndNoHintWritesNoKey(GameTestHelper helper) {
		CylinderStatus plain = status(InjectorHint.NONE);
		helper.assertTrue(!plain.write()
			.contains("InjectorHint"), "A status with nothing to say writes a hint key");
		for (InjectorHint hint : InjectorHint.values()) {
			CylinderStatus read = CylinderStatus.read(status(hint).write());
			helper.assertTrue(read != null && read.injectorHint() == hint, "The hint " + hint + " did not survive the sync");
		}
		helper.assertTrue(status(InjectorHint.ASSIST).differsFrom(plain), "A new hint is not sent to the client");
		helper.assertTrue(!status(InjectorHint.NONE).differsFrom(plain), "An unchanged status is sent again");
		helper.succeed();
	}

	private static CylinderStatus status(InjectorHint hint) {
		return new CylinderStatus(BlockPos.ZERO, 0, CycleResult.FIRED, false, 0, 0, 1, 1, null, List.of(), true, 0.7f, true, 0,
			0, List.of(), 0, false, 0, hint);
	}
}
