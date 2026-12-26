package com.createengines.client.designer;

/**
 * Where a hint goes beside the mouse. The game's own rule keeps a tooltip off the right and the bottom of the window but lets it run
 * off the top, and the designer's screen fills a small window to its edges, so its top buttons' hints were cut off.
 */
final class DesignerHintPlace {

	/** A tooltip's frame stands this far out from its text. */
	static final int FRAME = 4;
	private static final int BESIDE = 12;
	/** Under the pointer's arrow, for a hint there is no room for above. */
	private static final int BELOW = 18;

	private DesignerHintPlace() {
	}

	/** The top left corner of a hint's text, {@code x, y}: wholly in the window whenever it can be. */
	static int[] at(int screenWidth, int screenHeight, int mouseX, int mouseY, int width, int height) {
		int x = mouseX + BESIDE;
		if (x + width + FRAME > screenWidth)
			x = mouseX - BESIDE - width;
		int y = mouseY - BESIDE;
		if (y < FRAME)
			y = mouseY + BELOW;
		return new int[] {inside(x, width, screenWidth), inside(y, height, screenHeight)};
	}

	private static int inside(int from, int length, int screen) {
		return Math.max(FRAME, Math.min(from, screen - FRAME - length));
	}
}
