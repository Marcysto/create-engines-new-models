package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.content.rotor.RotorHousingBlockEntity;
import com.createengines.engine.EngineSummary;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Plant oil in a cylinder head: it oils as well as fuels, and as oil it burns off, so the engine stays on fresh oil. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PlantOilGameTests {

	@GameTest(template = "empty", timeoutTicks = 600)
	public static void plantOilInAHeadKeepsTheOilFreshWithNoSump(GameTestHelper helper) {
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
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

	@GameTest(template = "empty")
	public static void plantOilPipedIntoAHeadReachesBothTanks(GameTestHelper helper) {
		BlockPos at = new BlockPos(1, 1, 1);
		helper.setBlock(at, CEBlocks.CYLINDER_HEAD.getDefaultState());
		CylinderHeadBlockEntity head = helper.getBlockEntity(at);
		assertShared(helper, head.fluidCapability(), head.tank(), head.oilTank());
		helper.setBlock(at, CEBlocks.ROTOR_HOUSING.getDefaultState());
		RotorHousingBlockEntity housing = helper.getBlockEntity(at);
		assertShared(helper, housing.fluidCapability(), housing.tank(), housing.oilTank());
		helper.succeed();
	}

	/** Plant oil is fuel and oil at once: neither tank may wait for the other to fill. */
	private static void assertShared(GameTestHelper helper, IFluidHandler pipe, FluidTank fuel, FluidTank oil) {
		FluidStack drip = new FluidStack(CEFluids.PLANT_OIL.get()
			.getSource(), 1);
		// A thin feed the engine burns as fast as it comes still keeps the oil tank wet
		for (int i = 0; i < 20; i++) {
			pipe.fill(drip.copy(), FluidAction.EXECUTE);
			fuel.drain(1, FluidAction.EXECUTE);
			if (i % 5 == 4)
				oil.drain(1, FluidAction.EXECUTE);
			pipe.fill(drip.copy(), FluidAction.EXECUTE);
			helper.assertTrue(!oil.isEmpty() || !fuel.isEmpty(), "Something arrived");
		}
		helper.assertTrue(!oil.isEmpty(), "The oil tank never dried out: " + oil.getFluidAmount());
		// A dry fuel tank beside a part-full oil tank is filled first
		fuel.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
		oil.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
		FluidStack some = drip.copy();
		some.setAmount(100);
		oil.fill(some.copy(), FluidAction.EXECUTE);
		helper.assertTrue(pipe.fill(some.copy(), FluidAction.SIMULATE) == 100, "All of it fits");
		helper.assertTrue(fuel.isEmpty(), "and simulating moves none");
		helper.assertTrue(pipe.fill(some.copy(), FluidAction.EXECUTE) == 100 && fuel.getFluidAmount() == 100,
			"The empty fuel tank takes it: " + fuel.getFluidAmount());
		// Overfilled, it takes exactly what the two have room for
		some.setAmount(fuel.getCapacity() * 3);
		int room = fuel.getSpace() + oil.getSpace();
		helper.assertTrue(pipe.fill(some, FluidAction.EXECUTE) == room, "Both fill up");
		helper.assertTrue(fuel.getSpace() == 0 && oil.getSpace() == 0, "to the top");
	}
}
