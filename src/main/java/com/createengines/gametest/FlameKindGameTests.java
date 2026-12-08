package com.createengines.gametest;

import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.effects.FlameKind;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.InjectorHint;
import com.createengines.engine.sim.CycleResult;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The look of a fuel's fire reaches the client with the cylinder's status, in the high byte of the result, so no status costs a byte more to send. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class FlameKindGameTests {

	@GameTest(template = "empty")
	public static void everyFlameKindSurvivesTheStatusSyncAndTheUsualOneWritesNoKey(GameTestHelper helper) {
		helper.assertTrue(status(FlameKind.GASOLINE).write().getInt("Result") == CycleResult.FIRED.ordinal(),
			"The usual flame changes the result as it was written");
		for (FlameKind kind : FlameKind.values())
			helper.assertTrue(status(kind).write().getAllKeys().equals(status(FlameKind.GASOLINE).write().getAllKeys()),
				"The flame " + kind + " adds a key to the status, and bytes to every packet");
		for (FlameKind kind : FlameKind.values()) {
			CylinderStatus read = CylinderStatus.read(status(kind).write());
			helper.assertTrue(read != null && read.flame() == kind, "The flame " + kind + " did not survive the sync");
			helper.assertTrue(read.result() == CycleResult.FIRED, "The flame " + kind + " spoiled the cycle result");
		}
		helper.assertTrue(status(FlameKind.METHANOL).differsFrom(status(FlameKind.ETHANOL)), "A change of flame is not sent to the client");
		helper.assertTrue(!status(FlameKind.METHANOL).differsFrom(status(FlameKind.METHANOL)), "An unchanged status is sent again");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void aStatusWithNothingSaidAboutTheFlameIsTheUsualOrange(GameTestHelper helper) {
		CylinderStatus plain = new CylinderStatus(BlockPos.ZERO, 0, CycleResult.FIRED, false, 0, 0, 1, 1, null, List.of(), true, 0.7f, true,
			0, 0, List.of(), 0, false, 0, InjectorHint.NONE);
		helper.assertTrue(plain.flame() == FlameKind.GASOLINE, "A status that says nothing is not the usual flame");
		helper.assertTrue(CylinderStatus.read(plain.write()).flame() == FlameKind.GASOLINE, "An old status does not read as the usual flame");
		helper.succeed();
	}

	private static CylinderStatus status(FlameKind kind) {
		return new CylinderStatus(BlockPos.ZERO, 0, CycleResult.FIRED, false, 0, 0, 1, 1, null, List.of(), true, 0.7f, true, 0,
			0, List.of(), 0, false, 0, InjectorHint.NONE, kind);
	}
}
