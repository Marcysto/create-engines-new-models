package com.createengines.engine;

import java.util.List;

import com.createengines.api.FiringStep;

/** How a firing order is put into words and numbers. Pure Java so it can be tested. */
public final class FiringWords {

	private FiringWords() {
	}

	/** An angle to a tenth of a degree, in [0, 720). */
	static float tenths(double angle) {
		return Math.floorMod(Math.round(angle * 10), (long) FiringAngles.CYCLE_TENTHS) / 10f;
	}

	/** Where a cylinder sits from its throw, given the offset in blocks, as words: up or down first, then across. */
	static String bank(int x, int y, int z) {
		StringBuilder words = new StringBuilder();
		join(words, y, "down", "up");
		join(words, z, "north", "south");
		join(words, x, "west", "east");
		return words.toString();
	}

	private static void join(StringBuilder words, int offset, String below, String above) {
		if (offset == 0)
			return;
		if (!words.isEmpty())
			words.append('-');
		words.append(offset < 0 ? below : above);
	}

	/**
	 * The firing order as text, as the Timing Tool writes it ("1-3-4-2"), or empty with nothing timed. Piston two-strokes
	 * alone repeat every turn, so theirs is the order of one turn.
	 */
	public static String sequence(List<FiringStep> steps) {
		StringBuilder text = new StringBuilder();
		int shown = repeats(steps) ? steps.size() / 2 : steps.size();
		for (int i = 0; i < shown; i++) {
			if (!text.isEmpty())
				text.append('-');
			text.append(steps.get(i)
				.cylinder());
		}
		return text.toString();
	}

	/** Whether the second half of the steps names the same pistons in the same order as the first. */
	private static boolean repeats(List<FiringStep> steps) {
		int half = steps.size() / 2;
		if (half == 0 || steps.size() != 2 * half)
			return false;
		for (int i = 0; i < half; i++)
			if (steps.get(i)
				.rotor() || steps.get(i)
				.cylinder() != steps.get(i + half)
				.cylinder())
				return false;
		return true;
	}
}
