package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.fuel.FuelLiquidBlock;
import com.createengines.registry.CEDataMaps;
import com.createengines.registry.CEFluids;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.block.Blocks;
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
	public static void nitrousBoilsOffHoweverItIsPlaced(GameTestHelper helper) {
		var pos = new net.minecraft.core.BlockPos(0, 1, 0);
		var source = CEFluids.NITROUS_OXIDE.get()
			.getSource();
		// What an open pipe and a Hose Pulley do: set the fluid's own block, as a source or running
		helper.setBlock(pos, source.defaultFluidState()
			.createLegacyBlock());
		helper.assertBlockPresent(Blocks.AIR, pos);
		helper.setBlock(pos, CEFluids.NITROUS_OXIDE.get()
			.getFlowing(4, false)
			.createLegacyBlock());
		helper.assertBlockPresent(Blocks.AIR, pos);

		// One saved in a world from before: written past onPlace, it goes at its next random tick
		var level = helper.getLevel();
		var at = helper.absolutePos(pos);
		var state = source.defaultFluidState()
			.createLegacyBlock();
		var chunk = level.getChunkAt(at);
		chunk.getSection(chunk.getSectionIndex(at.getY()))
			.setBlockState(at.getX() & 15, at.getY() & 15, at.getZ() & 15, state);
		helper.assertBlockPresent(state.getBlock(), pos);
		state.randomTick(level, at, level.random);
		helper.assertBlockPresent(Blocks.AIR, pos);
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
