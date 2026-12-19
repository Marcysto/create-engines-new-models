package com.createengines.forge.porttest;

import java.util.Set;

import com.electronwill.nightconfig.core.file.FileWatcher;
import com.mojang.logging.LogUtils;

import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;

/**
 * Turns off Forge's config file watcher for the mod's config on the GameTest server, as the main build's runs do with
 * {@code disableConfigWatcher} (see {@code HarnessGameTests} there). Forge 1.20.1 has no such switch: it reads a saved
 * config back on another thread about half a second later and copies every setting again, so a setting a test had just
 * flipped could be put back under it (a battery test with the cold switched off found it on). Only the GameTest server is
 * touched; a game run any other way keeps the watcher.
 */
@Mod.EventBusSubscriber(modid = "create_engines", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GameTestConfigWatch {

	private GameTestConfigWatch() {
	}

	@SubscribeEvent
	public static void stopWatching(ServerStartedEvent event) {
		if (!Boolean.getBoolean("forge.gameTestServer"))
			return;
		int stopped = 0;
		for (Set<ModConfig> configs : ConfigTracker.INSTANCE.configSets()
			.values())
			for (ModConfig config : configs)
				if ("create_engines".equals(config.getModId()) && config.getConfigData() != null) {
					FileWatcher.defaultInstance()
						.removeWatch(config.getFullPath());
					stopped++;
				}
		if (stopped == 0)
			throw new IllegalStateException("GameTestConfigWatch: no create_engines config loaded to stop watching");
		LogUtils.getLogger()
			.info("PORT: config file watcher off for {} create_engines config(s) on the GameTest server", stopped);
	}
}
