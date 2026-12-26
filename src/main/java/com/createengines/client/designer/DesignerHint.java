package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector2i;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Draws the designer's hints beside the mouse, wrapped to a readable width and kept in the window ({@link DesignerHintPlace}). */
final class DesignerHint {

	private static final int WIDEST = 200;

	private DesignerHint() {
	}

	static void render(GuiGraphics graphics, Font font, List<Component> said, int mouseX, int mouseY) {
		List<FormattedCharSequence> lines = new ArrayList<>();
		for (Component each : said)
			for (String part : each.getString()
				.split("\n"))
				lines.addAll(font.split(Component.literal(part), WIDEST));
		if (lines.isEmpty())
			return;
		graphics.renderTooltip(font, lines, (screenWidth, screenHeight, x, y, width, height) -> {
			int[] at = DesignerHintPlace.at(screenWidth, screenHeight, x, y, width, height);
			return new Vector2i(at[0], at[1]);
		}, mouseX, mouseY);
	}
}
