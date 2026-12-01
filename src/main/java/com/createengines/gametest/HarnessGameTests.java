package com.createengines.gametest;

import java.util.Arrays;

import com.createengines.CreateEngines;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The ground every other GameTest stands on: its blocks tick from its first tick, and only a test changes a setting. */
@GameTestHolder(CreateEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class HarnessGameTests {

	/**
	 * With NeoForge's file watcher on, a save is read back about half a second later, inside whichever test is running by
	 * then, and can undo that test's settings. The GameTest runs turn it off (gradle/compat-rows.gradle).
	 */
	@GameTest(template = "empty")
	public static void noConfigFileIsReadBackBehindATest(GameTestHelper helper) {
		helper.assertTrue(FMLConfig.getBoolConfigValue(FMLConfig.ConfigValue.DISABLE_CONFIG_WATCHER),
			"the config file watcher is on: disableConfigWatcher in the run's config/fml.toml");
		helper.succeed();
	}

	/** The chunks are often ready in time by luck, so the hold itself is looked for too. */
	@GameTest(template = "empty")
	public static void theGameTestStartIsHeldBack(GameTestHelper helper) {
		helper.assertTrue(Arrays.stream(GameTestInfo.class.getDeclaredMethods())
			.anyMatch(method -> method.getName()
				.contains("createengines$waitForBlockEntities")),
			"GameTestStartMixin did not apply");
		helper.succeed();
	}

	/** Checked as the test begins, in the widest template's far corners: see {@code GameTestStartMixin}. */
	@GameTest(template = "empty_large")
	public static void aTestBeginsOnlyOnceItsChunksTickBlockEntities(GameTestHelper helper) {
		for (BlockPos corner : new BlockPos[] {new BlockPos(0, 1, 0), new BlockPos(47, 1, 0), new BlockPos(0, 1, 47),
			new BlockPos(47, 1, 47)}) {
			BlockPos pos = helper.absolutePos(corner);
			helper.assertTrue(helper.getLevel()
				.shouldTickBlocksAt(pos)
				&& helper.getLevel()
					.areEntitiesLoaded(ChunkPos.asLong(pos)),
				"began before the chunk at " + corner.toShortString() + " ticked block entities");
		}
		helper.assertTrue(helper.getTick() == 0, "the wait is none of the test's ticks: " + helper.getTick());
		helper.succeed();
	}
}
