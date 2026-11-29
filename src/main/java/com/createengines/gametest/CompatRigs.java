package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.content.head.CylinderHeadBlockEntity;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.FuelSpec;
import com.createengines.registry.CEDataMaps;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/** What the compatibility checks ask more than one mod. */
final class CompatRigs {

	private CompatRigs() {
	}

	/** The fluid another mod registers under {@code id}: its absence is a broken check, not a gap. */
	static Fluid fluid(GameTestHelper helper, String id) {
		Fluid fluid = BuiltInRegistries.FLUID.getOptional(ResourceLocation.parse(id))
			.orElse(null);
		helper.assertTrue(fluid != null, "there is no fluid " + id);
		return fluid;
	}

	/** Which of these fluids, still and flowing, does not burn as {@code expected}; null when they all do. */
	static String burnsAs(GameTestHelper helper, FuelSpec expected, String namespace, String... names) {
		List<String> wrong = new ArrayList<>();
		for (String name : names)
			for (String id : List.of(namespace + ":" + name, namespace + ":flowing_" + name)) {
				FuelSpec actual = CEDataMaps.fuel(fluid(helper, id));
				if (actual != expected)
					wrong.add(id + (actual == null ? " does not burn" : " burns as another fuel"));
			}
		return wrong.isEmpty() ? null : String.join(", ", wrong);
	}

	/** Builds the test engine, diesel or spark, runs it on {@code fuel} and reports whether it carries on alone. */
	static void runsOn(GameTestHelper helper, String check, String fuelId, boolean spark) {
		if (spark)
			TestEngine.buildSpark(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		else
			TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), false);
		Fluid fuel = fluid(helper, fuelId);
		CylinderHeadBlockEntity head = helper.getBlockEntity(TestEngine.HEAD);
		head.tank()
			.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
		int filled = head.tank()
			.fill(new FluidStack(fuel, 250), FluidAction.EXECUTE);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(700, () -> {
			CrankshaftBlockEntity crank = helper.getBlockEntity(TestEngine.PRIMARY);
			EngineSummary summary = crank.summary();
			String problem = null;
			if (filled != 250)
				problem = "the cylinder head does not take " + fuelId;
			else if (summary == null || summary.state() != EngineState.RUNNING)
				problem = "an engine does not run on " + fuelId + " (" + (summary == null ? "no engine" : summary.state()) + ")";
			else if (head.tank()
				.getFluidAmount() >= 250)
				problem = "the engine ran without burning any " + fuelId;
			CompatChecks.settle(helper, check, problem);
		});
	}

	/**
	 * The recipes of {@code namespace} that would also trigger on exactly what one of this mod's recipes takes, in the same
	 * kind of machine; null when there are none. A machine then picks one of the two and the other cannot be made.
	 */
	static String recipeClashes(ServerLevel level, String namespace) {
		var recipes = level.getRecipeManager()
			.getRecipes();
		List<String> clashes = new ArrayList<>();
		for (RecipeHolder<?> ours : recipes) {
			if (!ours.id()
				.getNamespace()
				.equals(CreateEngines.MOD_ID))
				continue;
			for (RecipeHolder<?> theirs : recipes) {
				if (!theirs.id()
					.getNamespace()
					.equals(namespace) || theirs.value()
						.getType() != ours.value()
							.getType())
					continue;
				if (clash(level, ours, theirs))
					clashes.add(theirs.id() + " takes what " + ours.id() + " takes");
			}
		}
		return clashes.isEmpty() ? null : String.join(", ", clashes);
	}

	private static boolean clash(ServerLevel level, RecipeHolder<?> ours, RecipeHolder<?> theirs) {
		if (ours.value() instanceof CraftingRecipe crafting && theirs.value() instanceof CraftingRecipe other) {
			List<ItemStack> grid = new ArrayList<>();
			for (Ingredient ingredient : crafting.getIngredients())
				grid.add(first(ingredient));
			int width = crafting instanceof ShapedRecipe shaped ? shaped.getWidth() : Math.min(3, grid.size());
			if (grid.isEmpty() || width == 0)
				return false;
			while (grid.size() % width != 0)
				grid.add(ItemStack.EMPTY);
			int height = grid.size() / width;
			return height <= 3 && other.matches(CraftingInput.of(width, height, grid), level);
		}
		if (ours.value() instanceof ProcessingRecipe<?, ?> processing && theirs.value() instanceof ProcessingRecipe<?, ?> other) {
			if (processing.getRequiredHeat() != other.getRequiredHeat()
				|| processing.getIngredients()
					.size() != other.getIngredients()
						.size()
				|| processing.getFluidIngredients()
					.size() != other.getFluidIngredients()
						.size())
				return false;
			List<Ingredient> items = new ArrayList<>(other.getIngredients());
			for (Ingredient wanted : processing.getIngredients()) {
				ItemStack stack = first(wanted);
				if (!items.removeIf(ingredient -> ingredient.test(stack)))
					return false;
			}
			List<SizedFluidIngredient> fluids = new ArrayList<>(other.getFluidIngredients());
			for (SizedFluidIngredient wanted : processing.getFluidIngredients()) {
				FluidStack[] stacks = wanted.getFluids();
				if (stacks.length == 0 || !fluids.removeIf(ingredient -> ingredient.ingredient()
					.test(stacks[0])))
					return false;
			}
			return !processing.getIngredients()
				.isEmpty() || !processing.getFluidIngredients()
					.isEmpty();
		}
		return false;
	}

	private static ItemStack first(Ingredient ingredient) {
		ItemStack[] items = ingredient.getItems();
		return items.length == 0 ? ItemStack.EMPTY : items[0];
	}
}
