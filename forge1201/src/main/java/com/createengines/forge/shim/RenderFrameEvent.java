package com.createengines.forge.shim;

import net.minecraftforge.eventbus.api.Event;

/** NeoForge's frame events; {@link ShimEvents} posts them from Forge's render tick. */
public abstract class RenderFrameEvent extends Event {

	private float partialTick;

	public float getPartialTick() {
		return partialTick;
	}

	public static class Pre extends RenderFrameEvent {
		public Pre() {
		}

		Pre(float partialTick) {
			((RenderFrameEvent) this).partialTick = partialTick;
		}
	}

	/** After the frame is drawn: Forge's render tick END, which comes after the game renderer, as NeoForge's Post does. */
	public static class Post extends RenderFrameEvent {
		public Post() {
		}

		Post(float partialTick) {
			((RenderFrameEvent) this).partialTick = partialTick;
		}
	}
}
