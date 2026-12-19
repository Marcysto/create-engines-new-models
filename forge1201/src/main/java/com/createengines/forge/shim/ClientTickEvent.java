package com.createengines.forge.shim;

import net.minecraftforge.eventbus.api.Event;

/** NeoForge's split client tick; {@link ShimEvents} posts it from Forge's one event with two phases. */
public abstract class ClientTickEvent extends Event {

	public static class Pre extends ClientTickEvent {
	}

	public static class Post extends ClientTickEvent {
	}
}
