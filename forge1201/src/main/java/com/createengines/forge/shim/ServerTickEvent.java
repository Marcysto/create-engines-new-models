package com.createengines.forge.shim;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.eventbus.api.Event;

/** NeoForge's split tick events; {@link ShimEvents} posts them from Forge's one event with two phases. */
public abstract class ServerTickEvent extends Event {

	private MinecraftServer server;

	public MinecraftServer getServer() {
		return server;
	}

	public static class Post extends ServerTickEvent {
		public Post() {
		}

		Post(MinecraftServer server) {
			((ServerTickEvent) this).server = server;
		}
	}
}
