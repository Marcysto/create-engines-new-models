package com.createengines.client.designer;

/**
 * Where everything on the designer's screen sits, from its corner. The screen grows with the window, from the smallest a scaled
 * window can be up to a size past which the view gains little: the view and the pane beside it take the room, and the inventory,
 * the tools and the stash along the bottom move apart.
 *
 * @param width  of the whole screen
 * @param height of the whole screen
 */
public record DesignerLayout(int width, int height) {

	private static final int LEAST_WIDTH = 320, LEAST_HEIGHT = 240;
	private static final int MOST_WIDTH = 440, MOST_HEIGHT = 320;
	/** Left of the world round the screen, where the window can spare it. */
	private static final int MARGIN = 8;

	public static final int VIEW_X = 7, VIEW_Y = 17;
	/** The pane beside the view at its narrowest, and the most it is widened by. */
	private static final int PANEL_WIDTH = 91, PANEL_MORE = 23;
	/** Between the view and the pane: the gauge of layers and a gap either side of it. */
	private static final int GAUGE = 17;
	/** The tools' two columns. */
	private static final int TOOLS_WIDTH = 38;

	public static DesignerLayout of(int screenWidth, int screenHeight) {
		return new DesignerLayout(Math.max(LEAST_WIDTH, Math.min(MOST_WIDTH, screenWidth - 2 * MARGIN)),
			Math.max(LEAST_HEIGHT, Math.min(MOST_HEIGHT, screenHeight - 2 * MARGIN)));
	}

	private int wider() {
		return width - LEAST_WIDTH;
	}

	private int taller() {
		return height - LEAST_HEIGHT;
	}

	/** The room left empty between the view and what lies under it. */
	private int gap() {
		return Math.min(4, taller());
	}

	public int panelWidth() {
		return PANEL_WIDTH + Math.min(PANEL_MORE, wider() / 4);
	}

	public int panelX() {
		return width - VIEW_X - panelWidth();
	}

	public int viewWidth() {
		return panelX() - GAUGE - VIEW_X;
	}

	public int viewHeight() {
		return 136 + taller() - gap();
	}

	/** Where the inventory's slots start, or the draft's parts in their place. */
	public int pocketsX() {
		return 8 + wider() / 12;
	}

	/** The top of the inventory's slots and the stash's. */
	public int slotsY() {
		return 158 + taller();
	}

	/** The stash, in the middle of the pane's column. */
	public int stashX() {
		return panelX() + 1 + (panelWidth() - PANEL_WIDTH) / 2;
	}

	/** The tools, halfway between the inventory and the stash. */
	public int toolsX() {
		return (pocketsX() + 9 * 18 - 1 + stashX() - 1 - TOOLS_WIDTH) / 2;
	}

	public int toolsY() {
		return slotsY() - 1;
	}

	/** The left edge of the view's three tabs, which end where the view does. */
	public int tabsX() {
		return VIEW_X + viewWidth() - 92;
	}
}
