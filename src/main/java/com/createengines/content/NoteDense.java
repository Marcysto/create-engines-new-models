package com.createengines.content;

/**
 * What changes where an engine's firings come so fast that they run together: many cylinders, high revs, or both. Left to
 * the rest of the note, such an engine was one rough, airy tone, no louder than a modest one, and at some speeds a whistle
 * (the author, 2026-11-28). The variation from one firing to the next that keeps a slow engine from sounding synthetic is
 * only hiss at higher rates, so there it <i>steadies</i>, and there is less roar of gas and much less of its rush, from {@link
 * #HUSH_FROM} firings a second: a four revved high was airy too (the author, the same day). In its place each cylinder is
 * always a little stronger, weaker or later than its neighbours, which repeats every cycle and so is heard as a
 * <i>growl</i> under the firing note and not as noise. The resonances are flattened ({@link NoteBody#flatten}) and the whole
 * is turned up a little. A firing harmonic that still sticks out is trimmed ({@link NoteWhistle}). Noise laid on each pulse for more edge was tried and sounded broken (the author, the same day).
 * The growl, the flattening and the rest start at {@link #FROM}. Under {@link #HUSH_FROM} it does nothing at all. Pure Java; the sound thread alone uses it.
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
	/** Firings a second from which the hiss is taken out, and by which as much of it as ever is. */
	static final float HUSH_FROM = 28;
	static final float HUSH_BY = 90;
	/** How much of the random variation between firings is lost then, of the roar of gas and of its rush. */
	private static final float STEADIED = 0.85f;
	private static final float HUSHED = 0.75f;
	private static final float HUSHED_FLOW = 0.7f;
	/** How far a cylinder's strength is from the rest, either way, and how late it may be, of the closest two firings. */
	private static final float GROWL = 0.45f;
	private static final float LATE = 0.25f;
	/** Past this much steadying, every firing plays the same take of its sample: changing takes is hiss as well. */
	private static final float ONE_TAKE_FROM = 0.4f;

	private final NoteWhistle whistle = new NoteWhistle();
	private float share;
	private float hush;
	private float lift = 1;
	private float rate;

	/** How dense firings coming this often are, 0 to 1, easing in and out. */
	static float share(float firingsASecond) {
		return eased(firingsASecond, FROM, BY);
	}

	/** How much of the hiss is to be taken out of firings coming this often, 0 to 1. */
	static float hush(float firingsASecond) {
		return eased(firingsASecond, HUSH_FROM, HUSH_BY);
	}

	private static float eased(float rate, float from, float by) {
		float along = Math.clamp((rate - from) / (by - from), 0f, 1f);
		return along * (2 - along);
	}

	/** Takes up the present speed and work. */
	void follow(float firingsASecond, float load) {
		share = share(firingsASecond);
		hush = hush(firingsASecond);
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
		return 1 - STEADIED * hush;
	}

	/** Whether every firing is to play the same take of its sample. */
	boolean oneTake() {
		return STEADIED * hush > ONE_TAKE_FROM;
	}

	/** How much of the hiss is being taken out now, 0 to 1. */
	float hush() {
		return hush;
	}

	/** What the roar of gas is multiplied by. */
	static float roar(float hush) {
		return 1 - HUSHED * hush;
	}

	/** What the rush of gas down the pipes is multiplied by. */
	float flow() {
		return 1 - HUSHED_FLOW * hush;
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
