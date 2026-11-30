package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.content.radiator.RadiatorBlockEntity;
import com.createengines.content.sump.SumpBlockEntity;
import com.createengines.engine.SumpCoolantSupply;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** What the {@code tfmg.lubricant} and {@code tfmg.coolant} checks ask: each fluid in the blocks that take it. */
final class TfmgFluidRigs {

	private static final BlockPos SUMP = new BlockPos(1, 2, 1);
	private static final BlockPos RADIATOR = new BlockPos(5, 2, 1);

	private TfmgFluidRigs() {
	}

	private static FluidStack stack(GameTestHelper helper, String id, int amount) {
		return new FluidStack(CompatRigs.fluid(helper, id), amount);
	}

	private static SumpBlockEntity sump(GameTestHelper helper) {
		helper.setBlock(SUMP, CEBlocks.SUMP.getDefaultState());
		return helper.getBlockEntity(SUMP);
	}

	/** Its lubrication oil, still and flowing, is full-strength oil that a pan takes and an exchange burns off. */
	static String oils(GameTestHelper helper) {
		List<String> wrong = new ArrayList<>();
		for (String id : new String[] {"tfmg:lubrication_oil", "tfmg:flowing_lubrication_oil"})
			if (CEFluids.lubricity(stack(helper, id, 1000)) != 1)
				wrong.add(id + " does not oil as well as engine oil");
		SumpBlockEntity sump = sump(helper);
		int filled = sump.fluidCapability()
			.fill(stack(helper, "tfmg:lubrication_oil", 800), FluidAction.EXECUTE);
		if (filled != 800 || sump.tank()
			.getFluidAmount() != 800)
			wrong.add("the oil tank took " + filled + " mB of 800");
		sump.exchange.setValue(SumpBlockEntity.EXCHANGE_RATES.length - 1);
		double swapped = sump.exchange(10);
		if (swapped <= 0 || !sump.usedTank()
			.isEmpty())
			wrong.add("an exchange should burn it off: swapped " + swapped + ", used oil " + sump.usedTank()
				.getFluidAmount());
		return wrong.isEmpty() ? null : String.join(", ", wrong);
	}

	/** Its cooling fluid, still and flowing, is a proper coolant in a pan and in a Radiator. */
	static String cools(GameTestHelper helper) {
		List<String> wrong = new ArrayList<>();
		for (String id : new String[] {"tfmg:cooling_fluid", "tfmg:flowing_cooling_fluid"})
			if (CEFluids.coolingQuality(stack(helper, id, 1000)) != 1)
				wrong.add(id + " does not cool as well as Engine Coolant");
		SumpBlockEntity sump = sump(helper);
		sump.fluidCapability()
			.fill(stack(helper, "tfmg:cooling_fluid", 200), FluidAction.EXECUTE);
		SumpCoolantSupply supply = new SumpCoolantSupply(helper.getLevel(), List.of(helper.absolutePos(SUMP)));
		double quality = supply.quality();
		double drawn = supply.draw(50);
		if (quality != 1 || drawn != 50 || sump.coolantTank()
			.getFluidAmount() != 150)
			wrong.add("the pan: quality " + quality + ", drew " + drawn + ", left " + sump.coolantTank()
				.getFluidAmount());
		helper.setBlock(RADIATOR, CEBlocks.RADIATOR.getDefaultState());
		RadiatorBlockEntity radiator = helper.getBlockEntity(RADIATOR);
		int filled = radiator.fluidCapability()
			.fill(stack(helper, "tfmg:cooling_fluid", 500), FluidAction.EXECUTE);
		if (filled != 500 || radiator.quality() != 1)
			wrong.add("the Radiator took " + filled + " mB of 500 at quality " + radiator.quality());
		return wrong.isEmpty() ? null : String.join(", ", wrong);
	}
}
