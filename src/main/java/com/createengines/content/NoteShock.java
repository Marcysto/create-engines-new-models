package com.createengines.content;

/**
 * What makes a hard-worked exhaust blare instead of hum. A strong pressure wave does not keep its shape down a pipe: the
 * crest is hotter gas and travels faster than the trough, so the front leans forward until it is nearly a wall, a small
 * shock, the way a trombone turns brassy when it is blown hard. That puts edge on every pulse in step with the engine, which
 * is why it is heard as metal and not as hiss. How far a wave leans goes by how hard the engine works, how long the run is and
 * how much of it a muffler swallows. Each outlet has its own. Pure Java; the sound thread alone uses it.
 */
final class NoteShock {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;
	/** Room for the wave to lean either way; a power of two, so wrapping is a mask. */
	private static final int LINE = 256;
	/** How late a wave leaves with nothing leaning, in samples: under two thousandths of a second. */
	private static final float MIDDLE = 52;
	/** The most samples a crest gets ahead, and a trough falls behind, however hard it is blown. */
	static final float MOST = 46;
	/** The steepest a front gets, in times as fast as it came, and the slowest a tail is drawn out. */
	private static final float STEEPEST = 5;
	private static final float SLOWEST = 0.25f;
	private static final float MOST_MOVE = 1 - SLOWEST;
	private static final float LEAST_MOVE = 1 - STEEPEST;
	private static final int EVERY = 32;
	/** How long the wave's usual height is remembered, which the lean is measured against. */
	private static final float FORGET = (float) Math.exp(-EVERY / (0.12 * RATE));

	/** A leaning wave spends longer on one side than the other: what that pushes the whole off centre by is taken out. */
	private static final float SETTLE = (float) (1 - Math.exp(-2 * Math.PI * 12 / RATE));

	private final float[] line = new float[LINE];
	private int at;
	private float height;
	private float lean;
	private float perHeight;
	private float delay = MIDDLE;
	private float last;
	private float offset;

	/** Leans the waves by {@code share} of the most, 0 (they leave as they came, a moment later) to 1. */
	void lean(float share) {
		lean = MOST * Math.clamp(share, 0f, 1f);
	}

	float next(float in) {
		int now = at++ & (LINE - 1);
		line[now] = in;
		float size = Math.abs(in);
		if (size > height && size > Denormals.FLOOR) {
			height = size;
			perHeight = lean / height;
		} else if ((now & (EVERY - 1)) == 0) {
			// A division each sample is dear, and the height falls by a hundredth in this many
			height = Denormals.flush(height * FORGET);
			perHeight = height > 0 ? lean / height : 0;
		}
		// The place read may only move forward: a crest that overtook the trough before it would fold the wave over itself
		float move = MIDDLE - perHeight * last - delay;
		delay += move > MOST_MOVE ? MOST_MOVE : move < LEAST_MOVE ? LEAST_MOVE : move;
		// It never goes under one sample or over the line's length: the lean is held to less than MIDDLE
		int whole = (int) delay;
		float near = line[(now - whole) & (LINE - 1)];
		float far = line[(now - whole - 1) & (LINE - 1)];
		last = near + (far - near) * (delay - whole);
		offset += SETTLE * (last - offset);
		if (offset < Denormals.FLOOR && offset > -Denormals.FLOOR)
			offset = 0;
		return last - offset;
	}

	void clear() {
		java.util.Arrays.fill(line, 0);
		height = perHeight = last = offset = 0;
		delay = MIDDLE;
	}
}
