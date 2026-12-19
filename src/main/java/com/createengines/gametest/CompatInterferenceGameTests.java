package com.createengines.gametest;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.createengines.CreateEngines;
import com.createengines.registry.CEDataMaps;
import com.createengines.registry.CEFluids;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Whether another mod gets in this mod's way: both sets of recipes load, and (for Create Ultimate Factory, which only adds
 * recipes) it makes nothing of this mod's and changes nothing about what an engine takes.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompatInterferenceGameTests {

	private static final String FACTORY = "create_ultimate_factory";

	private CompatInterferenceGameTests() {
	}

	/**
	 * The recipes in {@code mod}'s own files that the game does not have; null when it has them all. A recipe with a load
	 * condition may be left out on purpose, so those are not asked for.
	 */
	private static String unloaded(GameTestHelper helper, String mod) {
		Path data = ModList.get()
			.getModFileById(mod)
			.getFile()
			.findResource("data");
		var recipes = helper.getLevel()
			.getRecipeManager();
		List<String> missing = new ArrayList<>();
		int asked = 0;
		try (Stream<Path> files = Files.walk(data)) {
			for (Path file : files.filter(path -> path.toString()
				.endsWith(".json"))
				.toList()) {
				Path inside = data.relativize(file);
				if (inside.getNameCount() < 3 || !inside.getName(1)
					.toString()
					.equals("recipe"))
					continue;
				JsonObject json;
				try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
					json = JsonParser.parseReader(reader)
						.getAsJsonObject();
				}
				if (json.has("neoforge:conditions"))
					continue;
				String path = inside.subpath(2, inside.getNameCount())
					.toString()
					.replace('\\', '/');
				ResourceLocation id = ResourceLocation.fromNamespaceAndPath(inside.getName(0)
					.toString(), path.substring(0, path.length() - ".json".length()));
				asked++;
				if (recipes.byKey(id)
					.isEmpty())
					missing.add(id.toString());
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		helper.assertTrue(asked > 0, "no recipe was found in the files of " + mod);
		return missing.isEmpty() ? null : missing.size() + " of " + asked + " did not load: " + String.join(", ", missing);
	}

	/** The recipes of {@code mod} that make an item or a fluid of this mod's; null when none does. */
	private static String makesOurs(ServerLevel level, String mod) {
		List<String> found = new ArrayList<>();
		for (RecipeHolder<?> recipe : level.getRecipeManager()
			.getRecipes()) {
			if (!recipe.id()
				.getNamespace()
				.equals(mod))
				continue;
			List<ItemStack> items = new ArrayList<>();
			items.add(recipe.value()
				.getResultItem(level.registryAccess()));
			boolean ours = false;
			if (recipe.value() instanceof ProcessingRecipe<?, ?> processing) {
				processing.getRollableResults()
					.forEach(output -> items.add(output.getStack()));
				for (FluidStack fluid : processing.getFluidResults())
					ours |= isOurs(BuiltInRegistries.FLUID.getKey(fluid.getFluid()));
			}
			for (ItemStack stack : items)
				ours |= !stack.isEmpty() && isOurs(BuiltInRegistries.ITEM.getKey(stack.getItem()));
			if (ours)
				found.add(recipe.id()
					.toString());
		}
		return found.isEmpty() ? null : "these make this mod's things: " + String.join(", ", found);
	}

	private static boolean isOurs(ResourceLocation id) {
		return id.getNamespace()
			.equals(CreateEngines.MOD_ID);
	}

	/** The fluids of {@code mod} an engine would take as fuel, oil or coolant; null when there are none. */
	private static String takenByEngines(String mod) {
		List<String> taken = new ArrayList<>();
		for (Fluid fluid : BuiltInRegistries.FLUID) {
			ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid);
			if (!id.getNamespace()
				.equals(mod))
				continue;
			FluidStack stack = new FluidStack(fluid, 1000);
			if (CEDataMaps.fuel(fluid) != null || CEFluids.lubricity(stack) > 0 || CEFluids.isCoolant(stack))
				taken.add(id.toString());
		}
		return taken.isEmpty() ? null : "engines take " + String.join(", ", taken);
	}

	/** The finders above mean something only if they find this mod's recipes, products and fluids. */
	@GameTest(template = "empty")
	public static void theInterferenceFindersSeeThisModsOwnThings(GameTestHelper helper) {
		String missing = unloaded(helper, CreateEngines.MOD_ID);
		helper.assertTrue(missing == null, "this mod's recipes: " + missing);
		helper.assertTrue(makesOurs(helper.getLevel(), CreateEngines.MOD_ID) != null, "no recipe of this mod makes its things");
		helper.assertTrue(takenByEngines(CreateEngines.MOD_ID) != null, "an engine takes none of this mod's fluids");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void compatCheckPowerGridRecipes(GameTestHelper helper) {
		if (CompatChecks.absent(helper, "powergrid"))
			return;
		var results = new java.util.LinkedHashMap<String, String>();
		results.put("powergrid.our-recipes", unloaded(helper, CreateEngines.MOD_ID));
		results.put("powergrid.its-recipes", unloaded(helper, "powergrid"));
		results.put("powergrid.makes-ours", makesOurs(helper.getLevel(), "powergrid"));
		CompatChecks.settleAll(helper, results);
	}

	@GameTest(template = "empty")
	public static void compatCheckElectroEnergeticsRecipes(GameTestHelper helper) {
		if (CompatChecks.absent(helper, "electroenergetics"))
			return;
		var results = new java.util.LinkedHashMap<String, String>();
		results.put("electroenergetics.our-recipes", unloaded(helper, CreateEngines.MOD_ID));
		results.put("electroenergetics.its-recipes", unloaded(helper, "electroenergetics"));
		results.put("electroenergetics.makes-ours", makesOurs(helper.getLevel(), "electroenergetics"));
		CompatChecks.settleAll(helper, results);
	}

	@GameTest(template = "empty")
	public static void compatCheckAtmosphericsRecipes(GameTestHelper helper) {
		if (CompatChecks.absent(helper, "aeronauticswinds"))
			return;
		var results = new java.util.LinkedHashMap<String, String>();
		results.put("atmospherics.our-recipes", unloaded(helper, CreateEngines.MOD_ID));
		results.put("atmospherics.its-recipes", unloaded(helper, "aeronauticswinds"));
		results.put("atmospherics.makes-ours", makesOurs(helper.getLevel(), "aeronauticswinds"));
		CompatChecks.settleAll(helper, results);
	}

	@GameTest(template = "empty")
	public static void compatCheckDeepSeasRecipes(GameTestHelper helper) {
		if (CompatChecks.absent(helper, "create_submarine"))
			return;
		var results = new java.util.LinkedHashMap<String, String>();
		results.put("deepseas.our-recipes", unloaded(helper, CreateEngines.MOD_ID));
		results.put("deepseas.its-recipes", unloaded(helper, "create_submarine"));
		results.put("deepseas.makes-ours", makesOurs(helper.getLevel(), "create_submarine"));
		CompatChecks.settleAll(helper, results);
	}

	@GameTest(template = "empty")
	public static void compatCheckLowHeatedRecipes(GameTestHelper helper) {
		if (LowHeatedCompatGameTests.absent(helper))
			return;
		var results = new java.util.LinkedHashMap<String, String>();
		results.put("lowheated.our-recipes", unloaded(helper, CreateEngines.MOD_ID));
		results.put("lowheated.its-recipes", unloaded(helper, LowHeatedCompatGameTests.MOD));
		results.put("lowheated.makes-ours", makesOurs(helper.getLevel(), LowHeatedCompatGameTests.MOD));
		CompatChecks.settleAll(helper, results);
	}

	@GameTest(template = "empty")
	public static void compatCheckColdSweatRecipes(GameTestHelper helper) {
		if (ColdSweatCompatGameTests.absent(helper))
			return;
		var results = new java.util.LinkedHashMap<String, String>();
		results.put("create_cold_sweat.our-recipes", unloaded(helper, CreateEngines.MOD_ID));
		String theirs = unloaded(helper, ColdSweatCompatGameTests.MOD_WITH_RECIPES);
		results.put("create_cold_sweat.its-recipes", theirs);
		String bridge = makesOurs(helper.getLevel(), ColdSweatCompatGameTests.MOD);
		results.put("create_cold_sweat.makes-ours",
			bridge != null ? bridge : makesOurs(helper.getLevel(), ColdSweatCompatGameTests.BASE_MOD));
		CompatChecks.settleAll(helper, results);
	}

	@GameTest(template = "empty")
	public static void compatCheckDieselGeneratorsOurRecipes(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, "createdieselgenerators"))
			CompatChecks.check(helper, "createdieselgenerators.our-recipes",
				() -> unloaded(helper, CreateEngines.MOD_ID));
	}

	@GameTest(template = "empty")
	public static void compatCheckUltimateFactoryOurRecipes(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, FACTORY))
			CompatChecks.check(helper, "create_ultimate_factory.our-recipes",
				() -> unloaded(helper, CreateEngines.MOD_ID));
	}

	@GameTest(template = "empty")
	public static void compatCheckUltimateFactoryItsRecipes(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, FACTORY))
			CompatChecks.check(helper, "create_ultimate_factory.its-recipes", () -> unloaded(helper, FACTORY));
	}

	@GameTest(template = "empty")
	public static void compatCheckUltimateFactoryMakesOurs(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, FACTORY))
			CompatChecks.check(helper, "create_ultimate_factory.makes-ours",
				() -> makesOurs(helper.getLevel(), FACTORY));
	}

	@GameTest(template = "empty")
	public static void compatCheckUltimateFactoryFuelTags(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, FACTORY))
			CompatChecks.check(helper, "create_ultimate_factory.fuel-tags", () -> takenByEngines(FACTORY));
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckUltimateFactoryRuns(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, FACTORY))
			CompatRigs.runsOn(helper, "create_ultimate_factory.runs", "create_engines:gasoline", true);
	}
}
