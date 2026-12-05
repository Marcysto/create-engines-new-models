package com.createengines.content;

/**
 * The slow unevenness of a real engine: no two seconds of it are alike, because the mixture, the heat and the load drift,
 * and for a moment each cylinder pulls harder or softer than its neighbours. Without it a smooth multi-cylinder engine
 * held at one speed was a level, unchanging note. This is a gain for each firing that swells and ebbs over a few tenths of
 * a second (two such drifts, a slow and a quicker), and nothing like the firing-to-firing scatter ({@link EngineNoteSynth}
 * jitter), which at speed is heard as roughness. Pure Java; the sound thread alone uses it.
 */
final class NoteWander {

	/** Seconds over which the slow and the quick drift forget where they were. */
	private static final double SLOW_SECONDS = 0.45;
	private static final double QUICK_SECONDS = 0.1;
	/** How much of the whole each is. */
	private static final float SLOW_SHARE = 0.75f;
	/** A white value, -1 to 1, has this standard deviation; the drifts are made unit strength with it. */
	private static final float UNIT = (float) Math.sqrt(3);
	/** The firings a second at which the drift is down to a fifth: much faster, it is too fine to hear as a drift. */
	private static final float FADES_AT = 450;
	/**
	 * Firings a second under which each firing is heard by itself, and already scatters in strength ({@link EngineNoteSynth}),
	 * and from which the drift is whole; below, it keeps this share.
	 */
	private static final float ALONE_BELOW = 8;
	private static final float TOGETHER_FROM = 30;
	private static final float ALONE_KEEPS = 0.1f;
	/** The most a firing is turned up or down. */
	private static final float MOST = 0.4f;

	private float slow;
	private float quick;
	private int random;

	NoteWander(int seed) {
		random = seed * 0x9E3779B1 | 1;
	}

	/**
	 * The strength of the next firing, about 1.
	 *
	 * @param firingsASecond how often firings come, which sets how far the drift moves between two
	 * @param depth          how far it strays, as a share of a firing's strength
	 */
	float next(float firingsASecond, float depth) {
		double apart = 1 / Math.max(1f, firingsASecond);
		float keepSlow = (float) Math.exp(-apart / SLOW_SECONDS);
		float keepQuick = (float) Math.exp(-apart / QUICK_SECONDS);
		slow = keepSlow * slow + (float) Math.sqrt(1 - keepSlow * keepSlow) * draw();
		quick = keepQuick * quick + (float) Math.sqrt(1 - keepQuick * keepQuick) * draw();
		float rate = firingsASecond / FADES_AT;
		float fade = 1 / (1 + 4 * rate * rate);
		float together = Math.clamp((firingsASecond - ALONE_BELOW) / (TOGETHER_FROM - ALONE_BELOW), 0f, 1f);
		fade *= ALONE_KEEPS + (1 - ALONE_KEEPS) * together;
		float swing = (SLOW_SHARE * slow + (1 - SLOW_SHARE) * quick) * depth * fade;
		return 1 + Math.clamp(swing, -MOST, MOST);
	}

	private float draw() {
		random ^= random << 13;
		random ^= random >>> 17;
		random ^= random << 5;
		return random / (float) Integer.MAX_VALUE * UNIT;
	}

	void clear() {
		slow = quick = 0;
	}
}
