package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.fuel.FuelLiquidBlock;
import com.createengines.registry.CEDataMaps;
import com.createengines.registry.CEFluids;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.BucketItem;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Liquid nitrous oxide is a fluid that carries oxygen and nothing more: no engine burns, oils or cools with it. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class NitrousFluidGameTests {

	@GameTest(template = "empty")
	public static void nitrousIsNoFuelOilOrCoolant(GameTestHelper helper) {
		FluidStack nitrous = new FluidStack(CEFluids.NITROUS_OXIDE.get()
			.getSource(), 1000);
		helper.assertTrue(CEDataMaps.fuel(nitrous.getFluid()) == null, "No engine burns liquid nitrous oxide");
		helper.assertTrue(!CEFluids.isLubricant(nitrous), "It does not oil an engine");
		helper.assertTrue(!CEFluids.isCoolant(nitrous), "It does not cool an engine");
		helper.assertTrue(!CEFluids.isEngineOil(nitrous) && !CEFluids.isUsedOil(nitrous), "It is not engine oil, new or used");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void nitrousBoilsOffWhenPouredInTheOpen(GameTestHelper helper) {
		var stack = new FluidStack(CEFluids.NITROUS_OXIDE.get()
			.getSource(), 1000);
		helper.assertTrue(stack.getFluidType()
			.isVaporizedOnPlacement(helper.getLevel(), helper.absolutePos(net.minecraft.core.BlockPos.ZERO), stack),
			"A bucket of liquid nitrous oxide boils off in the open, in any dimension");
		var water = new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000);
		helper.assertTrue(!water.getFluidType()
			.isVaporizedOnPlacement(helper.getLevel(), helper.absolutePos(net.minecraft.core.BlockPos.ZERO), water),
			"Water still pours normally in the overworld");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void nitrousSpillsInertWithABucket(GameTestHelper helper) {
		helper.assertTrue(!(CEFluids.NITROUS_OXIDE.get()
			.getSource()
			.defaultFluidState()
			.createLegacyBlock()
			.getBlock() instanceof FuelLiquidBlock), "A spill of it is no fire hazard: its block is not a fuel block");
		var bucket = CEFluids.NITROUS_OXIDE.getBucket()
			.orElse(null);
		helper.assertTrue(bucket instanceof BucketItem, "It has a bucket");
		helper.assertTrue(((BucketItem) bucket).content == CEFluids.NITROUS_OXIDE.get()
			.getSource(), "and the bucket holds nitrous oxide");
		helper.succeed();
	}
}
