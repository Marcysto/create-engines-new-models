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

	/**
	 * The glow's opacity {@code age} ticks after the pipe turned hot or cool, when it stood at {@code from}: easing to full
	 * if {@code hot}, to nothing if not, over the part of {@link #TICKS} that distance takes, so a change of mind mid-fade
	 * does not jump.
	 */
	public static float opacity(float from, boolean hot, float age) {
		float target = hot ? 1 : 0;
		float span = Math.abs(target - from);
		if (span <= 0)
			return target;
		float t = Math.clamp(age / (TICKS * span), 0, 1);
		float eased = t * t * (3 - 2 * t);
		return from + (target - from) * eased;
	}
}
