package com.createengines.gametest;

import com.createengines.CreateEngines;
import com.createengines.registry.CEDataMaps;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * This mod's engines on the other mods' fuels, one running engine for each fuel their check list says burns, beyond the
 * diesel and gasoline {@link CompatFuelModGameTests} runs; and their raw oil kept out of the tank's fuels.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompatForeignFuelGameTests {

	private static final String CDG = "createdieselgenerators";
	private static final String TFMG = "tfmg";
	private static final String PETROCHEM = "petrochem";
	private static final String CCA = "createaddition";

	private CompatForeignFuelGameTests() {
	}

	private static void runs(GameTestHelper helper, String mod, String check, String fuel, boolean spark) {
		if (!CompatChecks.absent(helper, mod))
			CompatRigs.runsOn(helper, check, mod + ":" + fuel, spark);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckDieselGeneratorsRunsBiodiesel(GameTestHelper helper) {
		runs(helper, CDG, "createdieselgenerators.runs-biodiesel", "biodiesel", false);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckDieselGeneratorsRunsEthanol(GameTestHelper helper) {
		runs(helper, CDG, "createdieselgenerators.runs-ethanol", "ethanol", true);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckDieselGeneratorsRunsPlantOil(GameTestHelper helper) {
		runs(helper, CDG, "createdieselgenerators.runs-plant-oil", "plant_oil", false);
	}

	@GameTest(template = "empty")
	public static void compatCheckDieselGeneratorsCrude(GameTestHelper helper) {
		if (CompatChecks.absent(helper, CDG))
			return;
		CompatChecks.check(helper, "createdieselgenerators.crude",
			() -> CEDataMaps.fuel(CompatRigs.fluid(helper, CDG + ":crude_oil")) == null ? null
				: "its crude oil burns as a fuel");
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckTfmgRunsKerosene(GameTestHelper helper) {
		runs(helper, TFMG, "tfmg.runs-kerosene", "kerosene", true);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckTfmgRunsNaphtha(GameTestHelper helper) {
		runs(helper, TFMG, "tfmg.runs-naphtha", "naphtha", true);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckPetrochemRunsKerosene(GameTestHelper helper) {
		runs(helper, PETROCHEM, "petrochem.runs-kerosene", "kerosene", true);
	}

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckAdditionsRunsSeedOil(GameTestHelper helper) {
		runs(helper, CCA, "createaddition.runs-seed-oil", "seed_oil", false);
	}
}
