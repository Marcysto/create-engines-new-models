package com.createengines.content;

/**
 * What changes where an engine's firings come so fast that they run together: many cylinders, high revs, or both. Left to
 * the rest of the note, such an engine was one rough, airy tone, no louder than a modest one, and at some speeds a whistle
 * (the author, 2026-11-28). The variation from one firing to the next that keeps a slow engine from sounding synthetic is
 * only hiss at these rates, so there it <i>steadies</i> and there is less roar of gas. In its place each cylinder is
 * always a little stronger, weaker or later than its neighbours, which repeats every cycle and so is heard as a
 * <i>growl</i> under the firing note and not as noise. The resonances are flattened ({@link NoteBody#flatten}) and the whole
 * is turned up a little. A firing harmonic that still sticks out is trimmed ({@link NoteWhistle}). Noise laid on each pulse for more edge was tried and sounded broken (the author, the same day).
 * Under {@link #FROM} firings a second it does nothing at all. Pure Java; the sound thread alone uses it.
 */
final class NoteDense {

	/** Firings a second from which an engine counts as dense, and by which it is as dense as it gets. */
	static final float FROM = 36;
	static final float BY = 200;
	/**
	 * Decibels the whole is turned up, fully dense: at no load, and more under load. Kept small: there is little room left
	 * under the soft clip, and driven 6 dB into it a dense engine broke up into harsh distortion (the author, 2026-11-28).
	 */
	private static final float LIFT = 1;
	private static final float LOADED_LIFT = 0.5f;
	/** How much of the random variation between firings a fully dense engine loses, and of its roar. */
	private static final float STEADIED = 0.85f;
	private static final float HUSHED = 0.75f;
	/** How far a cylinder's strength is from the rest, either way, and how late it may be, of the closest two firings. */
	private static final float GROWL = 0.45f;
	private static final float LATE = 0.25f;
	/** Past this much steadying, every firing plays the same take of its sample: changing takes is hiss as well. */
	private static final float ONE_TAKE_FROM = 0.4f;

	private final NoteWhistle whistle = new NoteWhistle();
	private float share;
	private float lift = 1;
	private float rate;

	/** How dense firings coming this often are, 0 to 1, easing in and out. */
	static float share(float firingsASecond) {
		float along = Math.clamp((firingsASecond - FROM) / (BY - FROM), 0f, 1f);
		return along * (2 - along);
	}

	/** Takes up the present speed and work. */
	void follow(float firingsASecond, float load) {
		share = share(firingsASecond);
		rate = firingsASecond;
		float decibels = share * (LIFT + LOADED_LIFT * Math.clamp(load, 0f, 1f));
		lift = decibels > 0 ? (float) Math.pow(10, decibels / 20) : 1;
	}

	/** How dense the engine is now, 0 to 1. */
	float share() {
		return share;
	}

	/** What the note is multiplied by before its soft clip: 1 where it is not dense. */
	float lift() {
		return lift;
	}

	/**
	 * The sample without whatever one harmonic has too much of ({@link NoteWhistle}), all of it from half dense.
	 *
	 * @param turns firings gone by in the cycle, whole and part
	 */
	float tame(float sample, double turns) {
		return share <= 0 ? sample : whistle.next(sample, turns, rate, Math.min(1, 2 * share));
	}

	void clear() {
		whistle.clear();
	}

	/** What the random variation between firings is multiplied by: 1 where it is not dense. */
	float steady() {
		return 1 - STEADIED * share;
	}

	/** Whether every firing is to play the same take of its sample. */
	boolean oneTake() {
		return STEADIED * share > ONE_TAKE_FROM;
	}

	/** What the roar of gas is multiplied by. */
	static float roar(float share) {
		return 1 - HUSHED * share;
	}

	/** What the firing at {@code index} of the cycle is multiplied by, the same every cycle. */
	float strength(int index) {
		return 1 + GROWL * share * own(index, 1);
	}

	/** How late the firing at {@code index} always lands, in degrees, with the closest two firings this far apart. */
	double late(int index, float closest) {
		return GROWL * share * LATE * closest * (own(index, 77) + 1) * 0.5;
	}

	/** A fixed -1 to 1 for a firing. */
	private static float own(int index, int salt) {
		int hash = (index + salt) * 0x9E3779B1;
		hash ^= hash >>> 15;
		hash *= 0x85EBCA6B;
		hash ^= hash >>> 13;
		return (hash & 0xFFFF) / 32767.5f - 1;
	}
}
