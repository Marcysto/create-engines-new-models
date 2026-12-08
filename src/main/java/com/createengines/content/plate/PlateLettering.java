package com.createengines.content.plate;

import java.util.ArrayList;
import java.util.List;

/**
 * The lines stamped on the face of a Maker's Plate, top to bottom: the engine's name, who built it, then its figures and its
 * class once stamped. A line with nothing to say is left out, so the engine's name and its builder both show whenever both
 * are known. Kept apart from the renderer so it can be tested without the client.
 */
public final class PlateLettering {

	/** Text pixels from one line's top to the next. */
	public static final int LINE_PITCH = 11;
	/** How tall the letters of one line are, in text pixels. */
	static final int LETTER_HEIGHT = 8;

	private PlateLettering() {
	}

	/**
	 * One line of lettering. {@code figures} marks the measured lines, which fade with a stale stamp; the name and the builder
	 * never do.
	 */
	public record Line(String text, boolean figures) {
	}

	/**
	 * The lines for a plate.
	 *
	 * @param name    the engine's name, or empty
	 * @param builtBy the builder line ("Built by ..."), or empty when no builder is known
	 * @param figures the figures line, or empty when not stamped
	 * @param badge   the class and rating, or empty when not stamped
	 */
	public static List<Line> lines(String name, String builtBy, String figures, String badge) {
		List<Line> out = new ArrayList<>(4);
		if (!name.isEmpty())
			out.add(new Line(name, false));
		if (!builtBy.isEmpty())
			out.add(new Line(builtBy, false));
		if (!figures.isEmpty())
			out.add(new Line(figures, true));
		if (!badge.isEmpty())
			out.add(new Line(badge, true));
		return out;
	}

	/** Where the first of {@code count} lines goes, so the whole block of text sits in the middle of the face. */
	public static float top(int count) {
		return count <= 0 ? 0 : -((count - 1) * LINE_PITCH + LETTER_HEIGHT) / 2f;
	}
}
