package com.createengines.client.render;

import com.mojang.blaze3d.vertex.PoseStack;

/**
 * A pose stack to hand to a renderer that may fail, another mod's above all. One that throws leaves behind whatever it had pushed,
 * and on the frame's own stack that moves everything drawn after it, and in the world crashes the game at the frame's end.
 */
public final class SparePose {

	private SparePose() {
	}

	/** A new stack that stands where {@code ms} stands now. */
	public static PoseStack of(PoseStack ms) {
		PoseStack copy = new PoseStack();
		copy.last()
			.pose()
			.set(ms.last()
				.pose());
		copy.last()
			.normal()
			.set(ms.last()
				.normal());
		return copy;
	}
}
