package com.createengines.content.vaporiser;

/**
 * How much cold vapour a Nitrous Vaporiser sheds, like dry ice: a steady wisp while it holds liquid, more as it fills, and a
 * heavy pour while it is spraying. Pure arithmetic, so it is tested without a game. Never negative, never non-finite.
 */
public final class VaporiserVapour {

	/** Particles a tick from an almost empty drum, and the extra a full one adds. */
	public static final float BASE = 0.12f, FULL_EXTRA = 0.25f;
	/** How many times heavier the pour is while it is switched on and spraying. */
	public static final float SPRAY_FACTOR = 2.5f;

	private VaporiserVapour() {
	}

	/** Expected particles per tick for a drum filled to {@code fill} (0..1); nothing at all while it is empty. */
	public static float perTick(float fill, boolean spraying) {
		if (!Float.isFinite(fill) || fill <= 0)
			return 0;
		float rate = BASE + FULL_EXTRA * Math.min(1, fill);
		return spraying ? rate * SPRAY_FACTOR : rate;
	}

	/** How many to spawn this tick: the whole part of the rate, plus one more with the chance of its fraction ({@code roll} 0..1). */
	public static int count(float rate, float roll) {
		if (!Float.isFinite(rate) || rate <= 0)
			return 0;
		int whole = (int) rate;
		return whole + (roll < rate - whole ? 1 : 0);
	}
}
