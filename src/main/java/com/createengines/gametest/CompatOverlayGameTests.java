package com.createengines.gametest;

import com.createengines.CreateEngines;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The mods that show an engine to a player or hold what the player wears: the compatibility checks {@code jade.*} and
 * {@code curios.*}, the server's side of each. Each passes at once in a run without its mod. What is drawn on screen is
 * the client audit's part.
 */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompatOverlayGameTests {

	@GameTest(template = "empty", timeoutTicks = 900)
	public static void compatCheckOverlayShowsEngines(GameTestHelper helper) {
		if (CompatChecks.absent(helper, "jade"))
			return;
		TestEngine.build(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), true);
		helper.runAtTickTime(300, () -> helper.setBlock(TestEngine.STARTER_POWER, Blocks.AIR));
		helper.runAtTickTime(700, () -> CompatJade.judge(helper));
	}

	@GameTest(template = "empty")
	public static void compatCheckWornInCurios(GameTestHelper helper) {
		if (!CompatChecks.absent(helper, "curios"))
			CompatCurios.judge(helper);
	}
}
