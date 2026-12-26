package com.createengines.client.designer;

/**
 * Where everything on the designer's screen sits. There are two arrangements, neither stretched, so that nothing drifts apart:
 * the narrow one fits the smallest window a scaled game has, with the tools between the inventory and the stash; the wide one
 * puts the stash beside the inventory under a bigger view, and the tools under the pane. With a recipe viewer installed the
 * screen leaves room to its right for the viewer's list, moving left or staying narrow to do so.
 *
 * @param width  of the whole screen
 * @param height of the whole screen
 * @param left   where its left edge goes in the window
 */
public record DesignerLayout(int width, int height, int left) {

	static final int NARROW = 320, WIDE = 374;
	/** Past the most, the pane under the figures is only empty. */
	private static final int LEAST_HEIGHT = 240, MOST_HEIGHT = 264;
	/** Left of the window beside the screen, and above and below it, where the window can spare it. */
	private static final int EDGE = 4, ABOVE = 4;
	/** What a recipe viewer's list wants beside the screen: four columns of items. */
	static final int VIEWER_ROOM = 98;

	public static final int VIEW_X = 7, VIEW_Y = 17;
	private static final int PANEL_WIDTH = 91;
	/** Between the view and the pane: the gauge of layers and a gap either side of it. */
	private static final int GAUGE = 17;
	private static final int TOOL_HEIGHT = 18;

	/** A tool button's place. */
	record Tool(int x, int y, int width, int height) {
	}

	static DesignerLayout of(int screenWidth, int screenHeight, boolean viewer) {
		int room = viewer ? VIEWER_ROOM : 0;
		int width = screenWidth - room - 2 * EDGE >= WIDE ? WIDE : NARROW;
		int height = Math.max(LEAST_HEIGHT, Math.min(MOST_HEIGHT, screenHeight - 2 * ABOVE));
		int left = (screenWidth - width) / 2;
		if (screenWidth - left - width < room)
			left = Math.max(Math.min(EDGE, left), screenWidth - width - room);
		return new DesignerLayout(width, height, left);
	}

	private boolean wide() {
		return width == WIDE;
	}

	private int taller() {
		return height - LEAST_HEIGHT;
	}

	public int panelWidth() {
		return PANEL_WIDTH;
	}

	public int panelX() {
		return width - VIEW_X - PANEL_WIDTH;
	}

	public int viewWidth() {
		return panelX() - GAUGE - VIEW_X;
	}

	public int viewHeight() {
		return 136 + taller() - Math.min(4, taller());
	}

	/** Where the inventory's slots start, or the draft's parts in their place. */
	public int pocketsX() {
		return 8;
	}

	/** The top of the inventory's slots and the stash's. */
	public int slotsY() {
		return 158 + taller();
	}

	/** The stash: under the pane, or ending where the gauge does, beside the inventory. */
	public int stashX() {
		return wide() ? viewWidth() - 72 : panelX() + 1;
	}

	/** How far under its top the stash's last row lies: beside the inventory it lines up with the hotbar. */
	public int stashLastRow() {
		return wide() ? 58 : 54;
	}

	/** The top of the Pack and Print buttons, which Load and Record follow. */
	public int packY() {
		return wide() ? toolsY() - 33 : viewHeight() - 11;
	}

	private int toolsY() {
		return wide() ? slotsY() + 38 : slotsY() - 1;
	}

	/** The tool numbered {@code index}: four to a row under the pane, or two between the inventory and the stash. */
	Tool tool(int index) {
		int columns = wide() ? 4 : 2;
		int size = wide() ? 22 : 18;
		int x = wide() ? panelX() : 176;
		return new Tool(x + index % columns * (wide() ? 23 : 20), toolsY() + index / columns * (TOOL_HEIGHT + 1), size, TOOL_HEIGHT);
	}

	/** The middle of a tool button, for the pictures' pointer. */
	public int toolX(int index) {
		return tool(index).x() + tool(index).width() / 2;
	}

	public int toolY(int index) {
		return tool(index).y() + TOOL_HEIGHT / 2;
	}

	/** The left edge of the view's three tabs, which end where the view does. */
	public int tabsX() {
		return VIEW_X + viewWidth() - 92;
	}
}
