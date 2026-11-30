package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.engine.EngineSummary;
import com.createengines.registry.CEFluids;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Plant oil in a cylinder head's oil tank: it burns off as it is used, so the engine stays on fresh oil. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PlantOilGameTests {

	@GameTest(template = "empty", timeoutTicks = 600)
	public static void plantOilInAHeadKeepsTheOilFreshWithNoSump(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(net.minecraft.core.BlockPos.ZERO), true);
		CylinderHeadBlockEntity head = helper.getBlockEntity(TestEngine.HEAD);
		head.oilTank()
			.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
		head.oilTank()
			.fill(new FluidStack(CEFluids.PLANT_OIL.get()
				.getSource(), head.oilTank()
					.getCapacity()),
				FluidAction.EXECUTE);
		helper.runAtTickTime(500, () -> {
			EngineSummary summary = ((CrankshaftBlockEntity) helper.getBlockEntity(TestEngine.PRIMARY)).summary();
			helper.assertTrue(summary != null && summary.lubrication() > 0, "The engine is oiled: " + summary);
			helper.assertTrue(summary.condition() > 0.999f, "and its oil is new: " + summary.condition());
			helper.succeed();
		});
	}
}
