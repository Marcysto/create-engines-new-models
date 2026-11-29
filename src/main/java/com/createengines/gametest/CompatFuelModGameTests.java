package com.createengines.gametest;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.content.fuel.FuelLiquidBlock;
import com.createengines.engine.sim.FuelSpec;
import com.createengines.registry.CEDataMaps;
import com.createengines.registry.CEFluids;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The mods that make fuels and oils: the compatibility checks {@code createdieselgenerators.*}, {@code tfmg.*},
 * {@code petrochem.*}, {@code createaddition.*} (its fluids) and {@code factory.*}. Each passes at once in a run without
 * its mod. TFMG's fuel tags and Petrochem's fuels, oils and engine recipes are checked by their own older classes.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompatFuelModGameTests {

	private static final String CDG = "createdieselgenerators";
	private static final String TFMG = "tfmg";
	private static final String PETROCHEM = "petrochem";
	private static final String CCA = "createaddition";
	private static final String FACTORY = "create_ultimate_factory";

	/** Which of these of our fuels is missing from the common tag the other mod's engines burn; null when none is. */
	private static String inTags(Fluid[] ours, TagKey<Fluid>[] tags) {
		List<String> missing = new ArrayList<>();
		for (int i = 0; i < ours.length; i++)
			if (!ours[i].builtInRegistryHolder()
				.is(tags[i]))
				missing.add(ours[i].getFluidType()
					.getDescriptionId() + " is not in " + tags[i].location());
		return missing.isEmpty() ? null : String.join(", ", missing);
	}

	@SuppressWarnings("unchecked")
	private static TagKey<Fluid>[] tags(TagKey<Fluid>... tags) {
		return tags;
	}

	private static String lubricates(GameTestHelper helper, String id) {
		return CEFluids.lubricity(new FluidStack(CompatRigs.fluid(helper, id), 1000)) > 0 ? null : id + " does not oil an engine";
	}

	private static void clashes(GameTestHelper helper, String mod, String check) {
		CompatChecks.check(helper, check, () -> CompatRigs.recipeClashes(helper.getLevel(), mod));
	}

	/** The recipe checks below mean nothing unless the finder finds a clash: every recipe clashes with itself. */
	@GameTest(template = "empty")
	public static void theRecipeClashFinderFindsARecipeAgainstItself(GameTestHelper helper) {
		String found = CompatRigs.recipeClashes(helper.getLevel(), CreateEngines.MOD_ID);
		helper.assertTrue(found != null, "no recipe was found to take what it takes itself");
		for (var recipe : helper.getLevel()
			.getRecipeManager()
			.getRecipes())
			if (recipe.id()
				.getNamespace()
				.equals(CreateEngines.MOD_ID) && (recipe.value() instanceof net.minecraft.world.item.crafting.ShapedRecipe
					|| recipe.value() instanceof com.simibubi.create.content.processing.recipe.ProcessingRecipe<?, ?>))
				helper.assertTrue(found.contains(recipe.id() + " takes what " + recipe.id() + " takes"),
					"the finder misses " + recipe.id() + " against itself");
		helper.succeed();
	}

	// Create: Diesel Generators

	@GameTest(template = "empty")
	public static void compatCheckDieselGeneratorsFuels(GameTestHelper helper) {
		if (CompatChecks.absent(helper, CDG))
			return;
		CompatChecks.check(helper, "createdieselgenerators.fuels", () -> {
			List<String> wrong = new ArrayList<>();
			for (String problem : new String[] {CompatRigs.burnsAs(helper, FuelSpec.DIESEL, CDG, "diesel"),
				CompatRigs.burnsAs(helper, FuelSpec.BIODIESEL, CDG, "biodiesel"),
				CompatRigs.burnsAs(helper, FuelSpec.GASOLINE, CDG, "gasoline"),
				CompatRigs.burnsAs(helper, FuelSpec.ETHANOL, CDG, "ethanol"),
				CompatRigs.burnsAs(helper, FuelSpec.PLANT_OIL, CDG, "plant_oil")})
				if (problem != null)
					wrong.add(problem);
			return wrong.isEmpty() ? null : String.join(", ", wrong);
		});
	}

	@GameTest(template = "empty")
	public static void compatCheckDieselGeneratorsTakeOurFuels(GameTestHelper helper) {
		if (CompatChecks.absent(helper, CDG))
			return;
		CompatChecks.check(helper, "createdieselgenerators.takes-ours", () -> inTags(
			new Fluid[] {CEFluids.DIESEL.get()
				.getSource(), CEFluids.GASOLINE.get()
					.getSource(), CEFluids.ETHANOL.get()
						.getSource(), CEFluids.PLANT_OIL.get()
							.getSource()},
			tags(CEDataMaps.DIESEL, CEDataMaps.GASOLINE, CEDataMaps.ETHANOL, CEDataMaps.PLANT_OIL)));
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckDieselGeneratorsRunsDiesel(GameTestHelper helper) {
		if (CompatChecks.absent(helper, CDG))
			return;
		CompatRigs.runsOn(helper, "createdieselgenerators.runs-diesel", CDG + ":diesel", false);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckDieselGeneratorsRunsGasoline(GameTestHelper helper) {
		if (CompatChecks.absent(helper, CDG))
			return;
		CompatRigs.runsOn(helper, "createdieselgenerators.runs-gasoline", CDG + ":gasoline", true);
	}

	@GameTest(template = "empty")
	public static void compatCheckDieselGeneratorsRecipes(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, CDG))
			clashes(helper, CDG, "createdieselgenerators.recipes");
	}

	// Create: The Factory Must Grow

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckTfmgRunsDiesel(GameTestHelper helper) {
		if (CompatChecks.absent(helper, TFMG))
			return;
		CompatRigs.runsOn(helper, "tfmg.runs-diesel", "tfmg:diesel", false);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckTfmgRunsGasoline(GameTestHelper helper) {
		if (CompatChecks.absent(helper, TFMG))
			return;
		CompatRigs.runsOn(helper, "tfmg.runs-gasoline", "tfmg:gasoline", true);
	}

	@GameTest(template = "empty")
	public static void compatCheckTfmgTakesOurFuels(GameTestHelper helper) {
		if (CompatChecks.absent(helper, TFMG))
			return;
		CompatChecks.check(helper, "tfmg.takes-ours", () -> inTags(new Fluid[] {CEFluids.DIESEL.get()
			.getSource(), CEFluids.GASOLINE.get()
				.getSource(), CEFluids.KEROSENE.get()
					.getSource()},
			tags(CEDataMaps.DIESEL, CEDataMaps.GASOLINE, CEDataMaps.KEROSENE)));
	}

	@GameTest(template = "empty")
	public static void compatCheckTfmgLubricant(GameTestHelper helper) {
		if (CompatChecks.absent(helper, TFMG))
			return;
		CompatChecks.check(helper, "tfmg.lubricant", () -> lubricates(helper, "tfmg:lubrication_oil"));
	}

	@GameTest(template = "empty")
	public static void compatCheckTfmgCoolant(GameTestHelper helper) {
		if (CompatChecks.absent(helper, TFMG))
			return;
		CompatChecks.check(helper, "tfmg.coolant",
			() -> CEFluids.isCoolant(new FluidStack(CompatRigs.fluid(helper, "tfmg:cooling_fluid"), 1000)) ? null
				: "tfmg:cooling_fluid does not cool an engine");
	}

	@GameTest(template = "empty")
	public static void compatCheckTfmgRecipes(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, TFMG))
			clashes(helper, TFMG, "tfmg.recipes");
	}

	// Create: Petrochem

	/** Petrochem counts sulfuric acid as lava. Spilt beside our fuel it must not set the pool alight. */
	@GameTest(template = "empty")
	public static void compatCheckPetrochemAcid(GameTestHelper helper) {
		if (CompatChecks.absent(helper, PETROCHEM))
			return;
		Fluid acid = CompatRigs.fluid(helper, "petrochem:sulfuric_acid");
		CompatChecks.check(helper, "petrochem.acid", () -> FuelLiquidBlock.isIgnitionSource(acid.defaultFluidState()
			.createLegacyBlock()) ? "spilt sulfuric acid lights spilt fuel" : null);
	}

	@GameTest(template = "empty")
	public static void compatCheckPetrochemRecipes(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, PETROCHEM))
			clashes(helper, PETROCHEM, "petrochem.recipes");
	}

	// Create Crafts & Additions

	@GameTest(template = "empty")
	public static void compatCheckAdditionsSeedOil(GameTestHelper helper) {
		if (CompatChecks.absent(helper, CCA))
			return;
		CompatChecks.check(helper, "createaddition.seed-oil",
			() -> CompatRigs.burnsAs(helper, FuelSpec.PLANT_OIL, CCA, "seed_oil"));
	}

	@GameTest(template = "empty")
	public static void compatCheckAdditionsBioethanol(GameTestHelper helper) {
		if (CompatChecks.absent(helper, CCA))
			return;
		CompatChecks.check(helper, "createaddition.bioethanol",
			() -> CompatRigs.burnsAs(helper, FuelSpec.ETHANOL, CCA, "bioethanol"));
	}

	@GameTest(template = "empty")
	public static void compatCheckAdditionsSeedOilLubricates(GameTestHelper helper) {
		if (CompatChecks.absent(helper, CCA))
			return;
		CompatChecks.check(helper, "createaddition.seed-oil-lubricates", () -> lubricates(helper, "createaddition:seed_oil"));
	}

	@GameTest(template = "empty")
	public static void compatCheckAdditionsBurnsOurFuels(GameTestHelper helper) {
		if (CompatChecks.absent(helper, CCA))
			return;
		CompatChecks.check(helper, "createaddition.takes-ours", () -> inTags(new Fluid[] {CEFluids.DIESEL.get()
			.getSource(), CEFluids.GASOLINE.get()
				.getSource(), CEFluids.ETHANOL.get()
					.getSource(), CEFluids.PLANT_OIL.get()
						.getSource()},
			tags(CEDataMaps.DIESEL, CEDataMaps.GASOLINE, CEDataMaps.ETHANOL, CEDataMaps.PLANT_OIL)));
	}

	@GameTest(template = "empty")
	public static void compatCheckAdditionsRecipes(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, CCA))
			clashes(helper, CCA, "createaddition.recipes");
	}

	// Create Ultimate Factory

	@GameTest(template = "empty")
	public static void compatCheckUltimateFactoryRecipes(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, FACTORY))
			clashes(helper, FACTORY, "create_ultimate_factory.recipes");
	}
}
