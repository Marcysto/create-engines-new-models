package com.createengines.client;

/**
 * Where Create's goggle readout may start vertically. Create keeps its bottom 20 GUI pixels above the screen edge, which
 * is inside the survival status bars (hunger starts 39 pixels up, air bubbles 49), so a tall readout is drawn under
 * them. Our readouts are tall, so the margin is raised to clear the bars.
 */
public final class GoggleOverlayLayout {

	/** Extra margin over Create's 20: bottom of the readout ends 56 pixels up, clearing hunger and air bubbles. */
	public static final int EXTRA_BOTTOM_MARGIN = 36;
	/** The readout is never pushed above this, so a very tall one on a small screen still starts on screen. */
	public static final int TOP_LIMIT = 8;

	/** Create's readout height for {@code lines} lines: 8 for one, then 10 for each more and 2 of padding. */
	public static int heightOf(int lines) {
		return lines > 1 ? 10 + (lines - 1) * 10 : 8;
	}

	/** The lines of the readout being drawn and the scale it is drawn at; set by {@code GoggleOverlayMixin} each frame. */
	public static java.util.List<?> lines = java.util.List.of();
	public static float scale = 1f;

	/** The smallest a tall readout is drawn at; under this it would be hard to read, and it is cut off instead. */
	public static final float MIN_SCALE = 0.5f;

	/**
	 * How much to shrink a readout of {@code lines} lines so that all of it fits between the top limit and the raised bottom
	 * margin of a screen {@code guiHeight} GUI pixels tall: 1 when it already fits, never under {@link #MIN_SCALE}.
	 */
	public static float fitScale(int guiHeight, int lines) {
		int room = guiHeight - 20 - EXTRA_BOTTOM_MARGIN - TOP_LIMIT;
		int height = heightOf(lines);
		if (room <= 0 || height <= room)
			return 1f;
		return Math.max(MIN_SCALE, (float) room / height);
	}

	private GoggleOverlayLayout() {
	}

	/**
	 * Replaces Create's {@code Math.min(y, screenHeight - tooltipHeight - 20)}. {@code createLimit} is that second
	 * argument. The result is never lower than the raised limit and never above Create's own answer, and when the
	 * raised limit would push the readout off the top it falls back to Create's answer.
	 */
	public static int clampTop(int y, int createLimit) {
		int create = Math.min(y, createLimit);
		int raised = createLimit - EXTRA_BOTTOM_MARGIN;
		if (raised < TOP_LIMIT)
			return create;
		return Math.min(create, raised);
	}
}
