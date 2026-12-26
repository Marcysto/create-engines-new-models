package com.createengines.client.designer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class DesignerLayoutTest {

	private record Box(String name, int x, int y, int right, int bottom) {
		boolean meets(Box other) {
			return x < other.right && other.x < right && y < other.bottom && other.y < bottom;
		}
	}

	/** The frames of everything along the bottom and under the pane, as drawn. */
	private static List<Box> boxes(DesignerLayout at) {
		List<Box> boxes = new ArrayList<>();
		boxes.add(new Box("view", DesignerLayout.VIEW_X, DesignerLayout.VIEW_Y, DesignerLayout.VIEW_X + at.viewWidth(),
			DesignerLayout.VIEW_Y + at.viewHeight()));
		boxes.add(new Box("inventory", at.pocketsX() - 1, at.slotsY() - 1, at.pocketsX() + 161, at.slotsY() + 75));
		boxes.add(new Box("stash", at.stashX() - 1, at.slotsY() - 1, at.stashX() + 89, at.slotsY() + at.stashLastRow() + 17));
		boxes.add(new Box("buttons", at.panelX(), at.packY(), at.panelX() + at.panelWidth(), at.packY() + 29));
		for (int i = 0; i < 8; i++) {
			DesignerLayout.Tool tool = at.tool(i);
			boxes.add(new Box("tool " + i, tool.x(), tool.y(), tool.x() + tool.width(), tool.y() + tool.height()));
		}
		return boxes;
	}

	@Test
	void nothingOverlapsOrLeavesTheScreenAtAnyWindowSize() {
		for (int width = 320; width <= 1000; width++)
			for (int height = 240; height <= 600; height += 3)
				for (boolean viewer : new boolean[] {false, true}) {
					DesignerLayout at = DesignerLayout.of(width, height, viewer);
					String window = width + "x" + height + (viewer ? " with a viewer" : "") + ": ";
					assertTrue(at.left() >= 0 && at.left() + at.width() <= width && at.height() <= height, window + at);
					List<Box> boxes = boxes(at);
					for (Box box : boxes) {
						assertTrue(box.x() >= 0 && box.right() <= at.width() && box.bottom() <= at.height(), window + box);
						for (Box other : boxes)
							if (other != box)
								assertFalse(box.meets(other), window + box + " lies over " + other);
					}
				}
	}

	/** A bigger window must not pull the inventory, the tools and the stash apart. */
	@Test
	void theBottomRowStaysTogether() {
		for (int width = 320; width <= 1000; width++) {
			DesignerLayout at = DesignerLayout.of(width, 600, false);
			int inventoryEnds = at.pocketsX() + 161;
			if (at.width() == DesignerLayout.WIDE) {
				assertTrue(at.stashX() - 1 - inventoryEnds <= 12, "gap beside the inventory at " + width);
				continue;
			}
			assertTrue(at.tool(0)
				.x() - inventoryEnds <= 8, "gap before the tools at " + width);
			assertTrue(at.stashX() - 1 - (at.tool(1)
				.x()
				+ at.tool(1)
					.width()) <= 8, "gap after the tools at " + width);
		}
	}

	@Test
	void aRecipeViewerGetsItsRoomBesideTheScreen() {
		for (int width = 422; width <= 1000; width++) {
			DesignerLayout at = DesignerLayout.of(width, 300, true);
			assertTrue(width - at.left() - at.width() >= DesignerLayout.VIEWER_ROOM, "room at " + width + ": " + at);
		}
	}
}
