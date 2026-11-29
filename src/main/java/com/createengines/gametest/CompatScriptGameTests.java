package com.createengines.gametest;

import java.util.LinkedHashMap;
import java.util.Map;

import com.createengines.CreateEngines;
import com.createengines.engine.sim.FuelSpec;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The mods that let a player script around an engine: the compatibility checks {@code computercraft.*} (a real computer
 * runs a real program) and {@code kubejs.*} (a real server script, src/smoke/kubejs, which build.gradle puts in the run's
 * game folder). Each passes at once in a run without its mod.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompatScriptGameTests {

	/** A computer beside a running engine, a charged battery, a filled sump and a transmission reads each of them. */
	@GameTest(template = "empty", timeoutTicks = 3000)
	public static void compatCheckComputerReadsEngines(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, "computercraft"))
			CompatComputer.run(helper);
	}

	/** The server script marks on a scoreboard what it was told and what it could ask. */
	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckScriptHearsEngines(GameTestHelper helper) {
		if (CompatChecks.absent(helper, "kubejs"))
			return;
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(700, () -> {
			BlockPos at = helper.absolutePos(TestEngine.PRIMARY);
			String here = at.getX() + "_" + at.getY() + "_" + at.getZ();
			// The script itself has to have run for any of this to mean anything
			helper.assertTrue(score(helper, "loaded") == 1, "the run's server script loaded (src/smoke/kubejs)");
			Map<String, String> results = new LinkedHashMap<>();
			results.put("kubejs.events", score(helper, "running_" + here) == 1 ? null
				: "a script is not told that an engine started running");
			results.put("kubejs.engine-at", score(helper, "view_" + here) == 1 ? null
				: "CreateEngines.engineAt does not give a script the running engine");
			results.put("kubejs.recipe-custom", recipe(helper, "ce_compat_custom") ? null
				: "event.custom cannot add a refining recipe");
			results.put("kubejs.recipe-builder", recipe(helper, "ce_compat_built") ? null
				: "event.recipes.create_engines.refining does not exist, so a refining recipe is hand-written JSON");
			CompatChecks.settleAll(helper, results);
		});
	}

	private static boolean recipe(GameTestHelper helper, String name) {
		return helper.getLevel()
			.getRecipeManager()
			.byKey(ResourceLocation.fromNamespaceAndPath("kubejs", name))
			.isPresent();
	}

	private static int score(GameTestHelper helper, String name) {
		var scoreboard = helper.getLevel()
			.getScoreboard();
		Objective objective = scoreboard.getObjective("ce_compat");
		if (objective == null)
			return 0;
		ReadOnlyScoreInfo info = scoreboard.getPlayerScoreInfo(ScoreHolder.forNameOnly(name), objective);
		return info == null ? 0 : info.value();
	}

	// Referenced so a changed fuel list is noticed here too
	@SuppressWarnings("unused")
	private static final FuelSpec SCRIPT_FUEL = FuelSpec.DIESEL;
}
