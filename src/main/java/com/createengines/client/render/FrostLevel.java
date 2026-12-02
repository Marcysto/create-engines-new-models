package com.createengines.client.render;

/**
 * How much frost a cold tank wears, from 0 (bare) to 1 (full). It builds up over a few seconds while the tank holds liquid
 * nitrous oxide and melts back the same way when it is emptied. A pure function of the last level, whether the tank is cold and
 * the time passed: nothing is saved, so a world without the mod loses nothing. Never non-finite and never outside 0..1.
 */
public final class FrostLevel {

	/** Ticks from bare to full frost (three seconds). */
	public static final float BUILD_TICKS = 60;
	/** Ticks from full frost to bare. Slower than building up: rime lingers. */
	public static final float MELT_TICKS = 100;

	private FrostLevel() {
	}

	public static float step(float level, boolean cold, float ticks) {
		float start = Float.isFinite(level) ? Math.max(0, Math.min(1, level)) : 0;
		if (!Float.isFinite(ticks) || ticks <= 0)
			return start;
		float next = cold ? start + ticks / BUILD_TICKS : start - ticks / MELT_TICKS;
		return Math.max(0, Math.min(1, next));
	}

	/** How opaque the frost is drawn: a smooth ease, so it creeps in rather than ramps. */
	public static float alpha(float level) {
		float t = Float.isFinite(level) ? Math.max(0, Math.min(1, level)) : 0;
		return t * t * (3 - 2 * t);
	}
}
