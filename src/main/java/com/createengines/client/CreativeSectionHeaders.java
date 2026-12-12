package com.createengines.client;

import java.util.ArrayList;
import java.util.List;

import com.createengines.CreateEngines;
import com.createengines.registry.CECreativeOrder;
import com.createengines.registry.CECreativeTabs;
import com.createengines.registry.CreativeSectionLayout;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Splits the mod's creative tab into titled sections. Only the open screen's slots are padded; the tab's contents, which
 * search and recipe viewers read, are left as they are.
 * <p>
 * The screen refills its slots whenever a tab is picked, so they are checked before each frame: a padded list starts with
 * an empty slot (the first header), a freshly filled one never does. Needs the access transformer for the open tab and the
 * scroll position.
 */
public final class CreativeSectionHeaders {

	/** The first slot's corner inside the screen, and the size of a slot. */
	private static final int LEFT = 9;
	private static final int TOP = 18;
	private static final int SLOT = 18;

	/** The header rows of the padded list in the open screen, and each section's icon. */
	private static CreativeSectionLayout layout;
	private static final List<ItemStack> ICONS = new ArrayList<>();

	private CreativeSectionHeaders() {
	}

	public static void beforeRender(ScreenEvent.Render.Pre event) {
		if (!(event.getScreen() instanceof CreativeModeInventoryScreen screen) || !ourTab())
			return;
		var menu = screen.getMenu();
		if (menu.items.isEmpty() || menu.items.get(0)
			.isEmpty())
			return;
		List<ItemStack> items = new ArrayList<>(menu.items);
		List<Integer> sections = items.stream()
			.map(CreativeSectionHeaders::sectionOf)
			.toList();
		layout = CreativeSectionLayout.of(sections);
		ICONS.clear();
		for (int section = 0; section <= CECreativeOrder.sections()
			.size(); section++) {
			int first = sections.indexOf(section);
			ICONS.add(first < 0 ? ItemStack.EMPTY : items.get(first));
		}
		menu.items.clear();
		for (int slot : layout.slots())
			menu.items.add(slot == CreativeSectionLayout.EMPTY ? ItemStack.EMPTY : items.get(slot));
		menu.scrollTo(screen.scrollOffs);
	}

	/** Draws over the empty header rows. After the slots, so that pointing at one does not light a slot up. */
	public static void drawHeaders(ContainerScreenEvent.Render.Foreground event) {
		if (!(event.getContainerScreen() instanceof CreativeModeInventoryScreen screen) || !ourTab() || layout == null)
			return;
		int first = CreativeSectionLayout.firstRow(screen.scrollOffs, screen.getMenu().items.size());
		GuiGraphics graphics = event.getGuiGraphics();
		for (int row = 0; row < CreativeSectionLayout.ROWS_SHOWN; row++) {
			Integer section = layout.headers()
				.get(first + row);
			if (section != null)
				drawHeader(graphics, section, TOP + row * SLOT - 1);
		}
	}

	/** A brass name plate the width of the grid, with the section's first item on it. */
	private static void drawHeader(GuiGraphics graphics, int section, int y) {
		int x = LEFT - 1;
		int right = x + CreativeSectionLayout.COLUMNS * SLOT;
		graphics.fill(x, y, right, y + SLOT, 0xFF3B2A1A);
		graphics.fill(x + 1, y + 1, right - 1, y + SLOT - 1, 0xFFE3BF78);
		graphics.fillGradient(x + 2, y + 2, right - 2, y + SLOT - 2, 0xFFA87C43, 0xFF76532D);
		graphics.renderFakeItem(ICONS.get(section), x + 2, y + 1);
		graphics.drawString(net.minecraft.client.Minecraft.getInstance().font,
			Component.translatable(CECreativeOrder.titleKey(section)), x + 22, y + 5, 0xFFFFF4E0, true);
	}

	private static boolean ourTab() {
		return CreativeModeInventoryScreen.selectedTab == CECreativeTabs.MAIN.get();
	}

	/** Items another mod added to the tab have no place in ours, so they come under the last header. */
	private static int sectionOf(ItemStack stack) {
		ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		return id.getNamespace()
			.equals(CreateEngines.MOD_ID) ? CECreativeOrder.sectionOf(id.getPath())
				: CECreativeOrder.sections()
					.size();
	}
}
