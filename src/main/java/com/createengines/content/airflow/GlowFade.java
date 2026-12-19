package com.createengines.content.airflow;

/** How a hot exhaust pipe's glow comes up: from nothing to full, easing in and out. Only a look. */
public final class GlowFade {

	/** Ticks the glow takes to come up. */
	public static final float TICKS = 60;

	private GlowFade() {
	}

	/** The glow's opacity, 0 to 1, {@code age} ticks after the pipe turned hot. */
	public static float opacity(float age) {
		float t = Math.clamp(age / TICKS, 0, 1);
		return t * t * (3 - 2 * t);
	}
}
