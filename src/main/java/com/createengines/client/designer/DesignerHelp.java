package com.createengines.client.designer;

import java.util.List;

import com.createengines.registry.CELang;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The card of controls the designer's ? button shows, over the middle of the designer's screen: what to press on the left,
 * what it does on the right, under a heading for building and one for the view.
 */
final class DesignerHelp {

	private static final List<String> BUILDING = List.of("place", "row", "take", "take_part", "pick", "turn", "dial", "next_dial", "undo");
	private static final List<String> VIEWING = List.of("look", "look_held", "move", "zoom", "layer", "all", "corner", "modes");

	/** A row's height, a heading's, and the card's margin inside its frame. */
	private static final int ROW = 11, HEADING = 14, PAD = 10;
	/** Between the two columns, and above the second heading. */
	private static final int GAP = 12, APART = 4;
	/** Above the slots and their items. */
	private static final int ABOVE = 400;

	private DesignerHelp() {
	}

	private static Component label(String key) {
		return CELang.translate("designer.help." + key)
			.component();
	}

	/** @param middle of the designer's screen, which a recipe viewer may have moved off the middle of the window */
	static void render(GuiGraphics graphics, Font font, int middle, int screenWidth, int screenHeight) {
		int keys = 0, actions = 0;
		for (List<String> group : List.of(BUILDING, VIEWING))
			for (String row : group) {
				keys = Math.max(keys, font.width(label(row + ".key")));
				actions = Math.max(actions, font.width(label(row)));
			}
		int width = Math.min(screenWidth - 4, 2 * PAD + keys + GAP + actions);
		int height = 2 * PAD + 2 * HEADING + APART + (BUILDING.size() + VIEWING.size()) * ROW - 2;
		int x = Math.max(2, Math.min(screenWidth - width - 2, middle - width / 2)), y = (screenHeight - height) / 2;

		graphics.pose()
			.pushPose();
		graphics.pose()
			.translate(0, 0, ABOVE);
		graphics.fill(0, 0, screenWidth, screenHeight, 0xA0000000);
		DesignerSkin.frame(graphics, x, y, width, height);
		int at = group(graphics, font, "building", BUILDING, x, y + PAD, width, keys);
		group(graphics, font, "view", VIEWING, x, at + APART, width, keys);
		graphics.pose()
			.popPose();
	}

	/** A heading with a rule under it, then its rows, every other one shaded so the eye keeps to it; returns where it ended. */
	private static int group(GuiGraphics graphics, Font font, String name, List<String> rows, int x, int y, int width, int keys) {
		graphics.drawString(font, label("heading." + name), x + PAD, y, DesignerSkin.BRASS_LIGHT, false);
		graphics.fill(x + PAD, y + 10, x + width - PAD, y + 11, DesignerSkin.BRASS_DARK);
		int at = y + HEADING;
		for (int i = 0; i < rows.size(); i++) {
			if (i % 2 == 1)
				graphics.fill(x + PAD - 3, at - 2, x + width - PAD + 3, at + ROW - 2, 0x18FFFFFF);
			graphics.drawString(font, label(rows.get(i) + ".key"), x + PAD, at, DesignerSkin.BRASS, false);
			DesignerSkin.cut(graphics, font, label(rows.get(i)), x + PAD + keys + GAP, at, width - 2 * PAD - keys - GAP, DesignerSkin.TEXT);
			at += ROW;
		}
		return at;
	}
}
