package com.createengines.forge.shim;

import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Event;

/** NeoForge's split tick events; {@link ShimEvents} posts them from Forge's one event with two phases. */
public abstract class LevelTickEvent extends Event {

	private Level level;

	public Level getLevel() {
		return level;
	}

	public static class Post extends LevelTickEvent {
		public Post() {
		}

		Post(Level level) {
			((LevelTickEvent) this).level = level;
		}
	}
}
