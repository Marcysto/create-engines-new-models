package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.content.refinery.ColumnPortBlockEntity;
import com.createengines.engine.sim.Heat;
import com.createengines.registry.CEBlocks;
import com.createengines.registry.CEFluids;
import com.createengines.registry.CERecipes;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A refining column over Create: Low-Heated's Basic Burner. Without that mod loaded (the normal GameTest run) the test only
 * passes over; with {@code create_engines.requireLowHeated} set a missing mod is a failure.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class LowHeatedCompatGameTests {

	private static final boolean REQUIRED = Boolean.getBoolean("create_engines.requireLowHeated");

	/** Low heat is something a base is, never something a route asks for. */
	@GameTest(template = "empty")
	public static void aRouteCannotAskForLowHeat(GameTestHelper helper) {
		var ops = helper.getLevel()
			.registryAccess()
			.createSerializationContext(JsonOps.INSTANCE);
		for (String heat : new String[] {"low", "heated"}) {
			var json = JsonParser.parseString("{\"feed\":{\"fluid\":\"minecraft:water\",\"amount\":1000},"
				+ "\"product\":{\"id\":\"minecraft:lava\",\"amount\":10},\"heat\":\"" + heat + "\"}");
			boolean read = CERecipes.REFINING_SERIALIZER.get()
				.codec()
				.codec()
				.parse(ops, json)
				.isSuccess();
			helper.assertTrue(read == heat.equals("heated"), "a route asking for " + heat + " read as " + read);
		}
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 400)
	public static void aBasicBurnerRunsAHeatedRouteOnLowHeat(GameTestHelper helper) {
		if (!ModList.get()
			.isLoaded("createlowheated")) {
			helper.assertTrue(!REQUIRED, "The run requires Create: Low-Heated but it is not loaded");
			helper.succeed();
			return;
		}
		Block burner = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("createlowheated:basic_burner"));
		BlockPos below = new BlockPos(1, 1, 1);
		BlockPos reboiler = below.above();
		BlockPos condenser = reboiler.above(3);
		helper.setBlock(below, with(helper, with(helper, with(helper, burner.defaultBlockState(), "low", "low"), "lit", "true"),
			"fueled", "true"));
		helper.setBlock(reboiler, CEBlocks.REBOILER.getDefaultState());
		helper.setBlock(reboiler.above(), CEBlocks.COLUMN_SECTION.getDefaultState());
		helper.setBlock(reboiler.above(2), CEBlocks.COLUMN_SECTION.getDefaultState());
		helper.setBlock(condenser, CEBlocks.CONDENSER.getDefaultState());
		var fuel = helper.getLevel()
			.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(below), Direction.UP);
		helper.assertTrue(fuel != null && fuel.insertItem(0, new ItemStack(Items.COAL, 16), false)
			.isEmpty(), "the Basic Burner should take coal");
		helper.runAfterDelay(15, () -> {
			helper.getLevel()
				.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(reboiler), Direction.UP)
				.fill(new FluidStack((Fluid) CEFluids.PLANT_OIL.getSource(), 500), IFluidHandler.FluidAction.EXECUTE);
			helper.getLevel()
				.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(reboiler), Direction.UP)
				.insertItem(0, new ItemStack(Items.COAL, 4), false);
		});
		helper.succeedWhen(() -> {
			ColumnPortBlockEntity port = (ColumnPortBlockEntity) helper.getBlockEntity(reboiler);
			helper.assertTrue(port.heat() == Heat.LOW, "the base should read as low heat, reads " + port.heat() + " over "
				+ helper.getBlockState(below));
			FluidStack made = port.productTank()
				.getFluid();
			helper.assertTrue(made.getFluid() == CEFluids.DIESEL.getSource() && made.getAmount() >= 5,
				"the column should be making diesel, holds " + made);
		});
	}

	/** The state with the property of this name set from its name; this mod does not compile against the add-on. */
	private static BlockState with(GameTestHelper helper, BlockState state, String name, String value) {
		Property<?> property = state.getBlock()
			.getStateDefinition()
			.getProperty(name);
		helper.assertTrue(property != null, "no block state property " + name + " on " + state);
		return set(state, property, value);
	}

	private static <T extends Comparable<T>> BlockState set(BlockState state, Property<T> property, String value) {
		return state.setValue(property, property.getValue(value)
			.orElseThrow(() -> new IllegalStateException(value + " is not a value of " + property.getName())));
	}
}
