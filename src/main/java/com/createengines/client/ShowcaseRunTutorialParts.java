package com.createengines.client;

import java.util.List;

import com.createengines.gametest.TutorialParts;
import com.createengines.gametest.TutorialParts.Part;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The tutorial video's list of what to gather, drawn by the game over the finished engine so that each part has its real
 * icon and name. Recorded after the steps; the cut puts it before the first of them. Kept out of the jar like the rest of
 * the showcase. It is drawn twice: across the whole screen, and narrow for the vertical cut, which keeps only a square of
 * the picture's middle.
 */
final class ShowcaseRunTutorialParts extends Screen {

	private static final int MARGIN = 20;
	private static final int GOLD = 0xFFFFAA00;
	private static final int WHITE = 0xFFFFFFFF;

	private final TutorialParts.Lists lists = TutorialParts.count();

	private final int columns;
	private final int rowHeight;
	/** Whether the list keeps to the square in the middle of the screen. */
	private final boolean narrow;

	ShowcaseRunTutorialParts(boolean narrow) {
		super(Component.literal("What you need"));
		this.narrow = narrow;
		columns = narrow ? 2 : 4;
		rowHeight = narrow ? 18 : 20;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0xD00C0C0F);
		int y = MARGIN + section(graphics, "To build and start it", lists.engine(), MARGIN + 36);
		section(graphics, "For the upgrades", lists.upgrades(), y);
		graphics.pose()
			.pushPose();
		graphics.pose()
			.translate(width / 2f, MARGIN, 0);
		graphics.pose()
			.scale(2, 2, 1);
		graphics.drawCenteredString(font, title, 0, 0, GOLD);
		graphics.pose()
			.popPose();
	}

	/** One heading and its parts in columns, from {@code y}; returns where the next may begin, less the margin. */
	private int section(GuiGraphics graphics, String heading, List<Part> parts, int y) {
		int across = narrow ? Math.min(width, height) : width;
		int left = (width - across) / 2 + MARGIN;
		graphics.drawString(font, heading, left, y, GOLD);
		int cell = (across - 2 * MARGIN) / columns;
		for (int i = 0; i < parts.size(); i++) {
			int x = left + i % columns * cell;
			int row = y + 14 + i / columns * rowHeight;
			ItemStack stack = new ItemStack(parts.get(i)
				.item());
			graphics.renderItem(stack, x, row);
			graphics.drawString(font, parts.get(i)
				.count() + "x " + stack.getHoverName()
					.getString(),
				x + 20, row + 4, WHITE);
		}
		return y + (parts.size() + columns - 1) / columns * rowHeight + 10;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
