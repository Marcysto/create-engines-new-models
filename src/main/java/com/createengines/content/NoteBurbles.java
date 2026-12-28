package com.createengines.content;

/**
 * When an engine burbles on the overrun. Lift off after working hard at speed and what fuel is left on the walls of the
 * ports burns in the pipe: a ragged run of small pops, crowded at first and thinning out, over in a second or two as the
 * revs fall. It takes a real pull to earn one and there is a rest after it, so an engine whose load hunts up and down does not
 * crackle. This only says which firings pop and how hard; {@link NoteBangs} makes them. Pure Java; the sound thread alone
 * uses it.
 */
final class NoteBurbles {

	/** How fast, as a share of the shaft's top speed, and how hard an engine has to work to earn one, and for how long. */
	static final float FAST = 0.55f;
	static final float HARD = 0.55f;
	private static final float EARNED_IN = 0.6f;
	/** How long an engine that eases off a little remembers its pull, in seconds. */
	private static final float FORGOTTEN_IN = 1.2f;
	/** How much of a whole pull is enough: a closing throttle takes a moment to be heard as shut. */
	private static final float ENOUGH = 0.7f;
	/** The load under which the throttle is shut. */
	static final float LIFTED = 0.22f;
	/** How long a burble lasts, at least and at most more, and how long before there can be another, in seconds. */
	private static final float LASTS = 0.8f;
	private static final float LASTS_MORE = 0.9f;
	static final float REST = 4;
	/** The shortest gap between two pops and how much longer it may be: mostly little, now and then a lot. */
	private static final float GAP = 0.045f;
	private static final float GAP_MORE = 0.2f;
	/** The weakest pop of a burble and how much harder it may be, against a whole backfire: mostly weak ones. */
	private static final float WEAKEST = 0.3f;
	private static final float HARDER = 0.65f;

	/** The load asked of the engine this moment, from the game thread, where the note's own is drawn out; NaN if untold. */
	private volatile float asked = Float.NaN;
	private float pull;
	private float rest;
	private float left;
	private float whole;
	private float due;
	private int random;

	NoteBurbles(int seed) {
		random = seed == 0 ? 0x4F1BBCDC : seed;
	}

	/** Takes the load the engine is asked for now, ahead of what the note has swelled or sagged to ({@link NoteSwell}). */
	void asked(float load) {
		asked = load;
	}

	/**
	 * Watches the throttle.
	 *
	 * @param seconds since it was last asked
	 * @param heard   how hard the engine is heard to work, used where {@link #asked} was never told
	 * @param speed   its speed as a share of the fastest its shaft may turn
	 * @param able    whether it leaves fuel to burn: a spark engine with nothing holding its exhaust or its valves
	 */
	void follow(float seconds, float heard, float speed, boolean able) {
		float told = asked;
		float load = Float.isNaN(told) ? heard : told;
		rest = Math.max(0, rest - seconds);
		due -= seconds;
		if (!able || !(load >= 0) || !(speed >= 0)) {
			pull = left = 0;
			return;
		}
		if (load > HARD && speed > FAST) {
			pull = Math.min(1, pull + seconds / EARNED_IN);
			// Back on the throttle, the pipe is swept clean
			left = 0;
		} else if (load < LIFTED && pull >= ENOUGH && rest <= 0) {
			whole = left = LASTS + LASTS_MORE * unit();
			rest = REST;
			pull = 0;
			due = GAP * unit();
		} else
			pull = Math.max(0, pull - seconds / FORGOTTEN_IN);
		left = Math.max(0, left - seconds);
	}

	/** A cylinder has fired: how hard what is left in the pipe goes off with it, 0 if it does not. */
	float fired() {
		if (left <= 0 || due > 0)
			return 0;
		float fading = left / whole;
		float gap = unit();
		// They thin out as it goes
		due = GAP + GAP_MORE * gap * gap * (1.6f - fading);
		float hard = unit();
		return (WEAKEST + HARDER * hard * hard) * (0.5f + 0.5f * fading);
	}

	/** Whether a burble is going on. */
	boolean going() {
		return left > 0;
	}

	void clear() {
		pull = rest = left = due = 0;
	}

	private float unit() {
		random ^= random << 13;
		random ^= random >>> 17;
		random ^= random << 5;
		return (random >>> 8) / (float) (1 << 24);
	}
}
