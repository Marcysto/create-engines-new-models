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

	/** How far the frost front is spread over a surface's height: the higher, the longer the creep up it. */
	public static final float SPREAD = 0.6f;

	/**
	 * How opaque the frost is at {@code frac} (0 low edge, 1 high edge) of a surface's height. The front climbs from the bottom as
	 * the level rises, with a soft edge, so frost visibly grows up the tank and melts back down instead of fading all at once.
	 * Never non-finite and never outside 0..1.
	 */
	public static float creep(float level, float frac) {
		float l = Float.isFinite(level) ? Math.max(0, Math.min(1, level)) : 0;
		float f = Float.isFinite(frac) ? Math.max(0, Math.min(1, frac)) : 0;
		return alpha(l * (1 + SPREAD) - f * SPREAD);
	}

	/** Blocks of a tank always frosted at full strength, however little liquid it holds: none, so a drop of liquid frosts only a little. */
	public static final float MIN_PLATEAU = 0f;
	/** Blocks over which the frost fades out above the plateau. */
	public static final float FADE_BLOCKS = 1f;

	/** Where the full-strength frost ends, as 0..1 of a tank {@code height} blocks tall holding {@code fill} of liquid. */
	public static float plateau(float fill, float height) {
		float h = Float.isFinite(height) && height >= 1 ? height : 1;
		float f = Float.isFinite(fill) ? Math.max(0, Math.min(1, fill)) : 0;
		return Math.min(1, Math.max(f, MIN_PLATEAU / h));
	}

	/** The fade length above the plateau as 0..1 of a tank {@code height} blocks tall. */
	public static float fade(float height) {
		float h = Float.isFinite(height) && height >= 1 ? height : 1;
		return Math.min(1, FADE_BLOCKS / h);
	}

	/**
	 * How much of the frost shows at {@code frac} of a tank's height given the liquid at {@code fill} (both 0..1): all of it at
	 * and below the liquid, easing to none over {@code band} above it, so the frost is a gradient and not a hard edge. A negative
	 * {@code fill} means no liquid line (a pipe) and shows everything. Never non-finite and never outside 0..1.
	 */
	public static float reach(float frac, float fill, float band) {
		if (!(fill >= 0) || !Float.isFinite(frac) || !Float.isFinite(fill))
			return 1;
		float width = Float.isFinite(band) && band > 0.001f ? band : 0.001f;
		float t = Math.max(0, Math.min(1, (frac - fill) / width));
		return 1 - t * t * (3 - 2 * t);
	}

	/** A slow twinkle from 0 to 1 at game time {@code now}; {@code phase} keeps neighbouring blocks out of step. */
	public static float glint(float now, float phase) {
		if (!Float.isFinite(now) || !Float.isFinite(phase))
			return 0;
		float angle = now * 0.09f + phase;
		if (!Float.isFinite(angle))
			return 0;
		float s = 0.5f + 0.5f * (float) Math.sin(angle);
		return s * s;
	}

	/** How opaque the frost is drawn: a smooth ease, so it creeps in rather than ramps. */
	public static float alpha(float level) {
		float t = Float.isFinite(level) ? Math.max(0, Math.min(1, level)) : 0;
		return t * t * (3 - 2 * t);
	}
}
