package com.createengines.content;

import com.createengines.engine.FaultBeat;

/**
 * The faults of a note, each heard at its own place in the engine's cycle ({@link FaultBeat}): the ping of a knock, the
 * dull knock of a worn rod and the chuff of a blown head gasket. They are kept apart from the note's own sample, so that
 * what turns the note down (its settling, the ceiling over many engines) never turns down a warning, and so that a sound
 * engine's note is what it always was. Its own noise, for the same reason. Pure Java; the sound thread alone uses it, and
 * it allocates nothing.
 */
final class NoteFaults {

	private static final int[] NONE = new int[0];
	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	/** How loud each is at its strongest, of full scale. */
	private static final float PING = 0.22f;
	private static final float ROD = 0.3f;
	private static final float CHUFF = 0.8f;
	/** No more than this however many faults sound at once. */
	private static final float MOST = 0.6f;

	/** A struck ring that dies away: added to, it never jumps, so striking it again makes no click. */
	private static final class Ring {
		private final float twice;
		private final float shrink;
		private final float strike;
		private float last;
		private float before;

		Ring(double hertz, double seconds) {
			double w = 2 * Math.PI * hertz / RATE;
			double r = Math.exp(-1 / (seconds * RATE));
			twice = (float) (2 * r * Math.cos(w));
			shrink = (float) (r * r);
			strike = (float) Math.sin(w);
		}

		void hit(float size) {
			last += size * strike;
		}

		float next() {
			float out = last;
			last = Denormals.flush(twice * out - shrink * before);
			before = out;
			return out;
		}

		boolean still() {
			return Math.abs(last) < 1e-4f && Math.abs(before) < 1e-4f;
		}

		void clear() {
			last = before = 0;
		}
	}

	private static final float CHUFF_LASTS = (float) Math.exp(-1 / (0.025 * RATE));
	private static final float CHUFF_OPENS = (float) Math.exp(-1 / (0.004 * RATE));
	/** One-pole low-passes near 1.4 kHz and 250 Hz: between them, the breath of the chuff. */
	private static final float CHUFF_TOP = 0.24f;
	private static final float CHUFF_FLOOR = 0.048f;

	private final Ring ping = new Ring(3100, 0.006);
	private final Ring pingOver = new Ring(4700, 0.004);
	private final Ring rod = new Ring(240, 0.012);
	private final Ring rodClack = new Ring(900, 0.003);
	private float slow;
	private float fast;
	private float top;
	private float floor;

	private int[] beats = NONE;
	private int due;
	private int random;

	NoteFaults(int seed) {
		random = seed == 0 ? 0x1B873593 : seed * 0x9E3779B1 | 1;
	}

	/** Takes up a newly synced list, finding its place in it from where the cycle is. */
	void take(int[] next, double phase) {
		if (next == beats)
			return;
		boolean same = java.util.Arrays.equals(next, beats);
		beats = next;
		// The same list sent again keeps its place, or a beat still waiting would be skipped
		if (!same)
			seek(phase);
	}

	/** Finds the first beat at or after {@code phase}. */
	void seek(double phase) {
		due = 0;
		while (due < beats.length && FaultBeat.angle(beats[due]) < phase)
			due++;
	}

	/** The cycle has come round to its start. */
	void turned() {
		due = 0;
	}

	/** Sounds every beat the cycle has now reached. */
	void strikeDue(double phase, float combustion, float load) {
		while (due < beats.length && FaultBeat.angle(beats[due]) <= phase) {
			strike(beats[due], combustion, load);
			due++;
		}
	}

	private void strike(int beat, float combustion, float load) {
		FaultBeat.Kind kind = FaultBeat.kind(beat);
		if (kind == null)
			return;
		float level = FaultBeat.level(beat);
		float spread = 0.85f + 0.15f * noise();
		switch (kind) {
			case KNOCK -> {
				// Only a firing can knock, and only some do: the level is the chance
				if (combustion > 0.5f && (noise() + 1) * 0.5f < level) {
					ping.hit(PING * spread);
					pingOver.hit(PING * 0.5f * spread);
				}
			}
			case ROD -> {
				float size = ROD * (0.35f + 0.65f * level) * (0.55f + 0.45f * Math.min(1f, load)) * spread;
				rod.hit(size);
				rodClack.hit(size * 0.6f);
			}
			case GASKET -> {
				// Added to both, their difference starts from where it was: no click
				slow += CHUFF * level * spread;
				fast += CHUFF * level * spread;
			}
		}
	}

	/** The next sample. Silent and next to free while nothing rings. */
	float next() {
		if (idle())
			return 0;
		float out = ping.next() + pingOver.next() + rod.next() + rodClack.next();
		if (slow > 0) {
			top = Denormals.flush(top + CHUFF_TOP * (noise() - top));
			floor = Denormals.flush(floor + CHUFF_FLOOR * (top - floor));
			out += (top - floor) * (slow - fast);
			slow *= CHUFF_LASTS;
			fast *= CHUFF_OPENS;
			if (slow < 1e-3f)
				slow = fast = top = floor = 0;
		}
		return Math.max(-MOST, Math.min(MOST, out));
	}

	boolean idle() {
		return slow == 0 && ping.still() && pingOver.still() && rod.still() && rodClack.still();
	}

	void clear() {
		ping.clear();
		pingOver.clear();
		rod.clear();
		rodClack.clear();
		slow = fast = top = floor = 0;
		due = 0;
	}

	/** White noise, -1 to 1. */
	private float noise() {
		random ^= random << 13;
		random ^= random >>> 17;
		random ^= random << 5;
		return random / (float) Integer.MAX_VALUE;
	}
}
