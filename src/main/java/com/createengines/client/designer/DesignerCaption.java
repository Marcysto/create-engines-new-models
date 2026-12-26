package com.createengines.client.designer;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.designer.BenchtopDesignerBlockEntity;
import com.createengines.content.pack.designer.DesignerEditor;
import com.createengines.content.pack.designer.DesignerPlacing;
import com.createengines.content.pack.designer.DesignerTurns;
import com.createengines.content.pack.designer.DesignerWear;
import com.createengines.registry.CELang;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The line along the bottom of the designer's view: what is pointed at and what is wrong with it, or what a click would do. */
final class DesignerCaption {

	private DesignerCaption() {
	}

	/** The frame's facts the line is written from. */
	record Scene(DesignerViewport view, BenchtopDesignerBlockEntity designer, ItemStack held, List<DesignerWear> wear,
		DesignerDialPick dials) {
	}

	private static Component label(String key, Object... args) {
		return CELang.translate("designer.screen." + key, args)
			.component();
	}

	/**
	 * @param placing where the held block would go, or null when a click would set none down
	 * @param row     the blocks in the row being drawn, 1 with none
	 * @param loads   whether a click here lays a whole design on the designer
	 * @param links   whether a click here runs the held belt or chain on
	 */
	static void render(GuiGraphics graphics, Font font, Scene scene, DesignerEditor.@Nullable Aim aim,
		@Nullable DesignerPlacing placing, int row, boolean loads, boolean links) {
		DesignerViewport view = scene.view();
		Component text;
		int colour = DesignerSkin.TEXT;
		if (row > 1)
			text = label("row", row, scene.held()
				.getHoverName());
		else if (loads)
			text = label("click_loads");
		else if (links)
			text = label(linkHint(scene, aim.cell()));
		else if (placing != null) {
			text = label(placing.fits() ? "places" : "blocked", scene.held()
				.getHoverName());
			if (!placing.fits())
				colour = DesignerSkin.WARN;
			else if (DesignerTurns.ways(placing.state()) > 1)
				text = text.copy()
					.append(label("turns"));
		} else {
			BlockState state = aim == null ? null : view.standing(aim.cell());
			if (state == null) {
				if (view.layer() < 0)
					return;
				text = label("layer", view.layer() + 1);
				colour = DesignerSkin.DIM;
			} else {
				text = state.getBlock()
					.getName();
				List<Component> faults = DesignerPanel.faultsIn(scene.designer()
					.report(), aim.cell());
				if (scene.designer()
					.report()
					.offenders()
					.contains(aim.cell()) || !faults.isEmpty())
					colour = DesignerSkin.WARN;
				if (!faults.isEmpty())
					text = text.copy()
						.append(": ")
						.append(faults.get(0));
				DesignerWear part = DesignerWearText.worstIn(scene.wear(), aim.cell());
				// Ctrl is held to set a dial, so its reading takes the line then
				Component dials = part == null || Screen.hasControlDown() ? scene.dials()
					.said(view, aim.cell()) : null;
				if (part != null && !Screen.hasControlDown() && (faults.isEmpty() || part.kind()
					.failure())) {
					text = DesignerWearText.said(part);
					if (!part.kit() || part.kind()
						.failure())
						colour = DesignerSkin.WARN;
				}
				if (dials != null)
					text = text.copy()
						.append(" - ")
						.append(dials);
			}
		}
		graphics.fill(view.x, view.y + view.height - 11, view.x + view.width, view.y + view.height, 0xB0141216);
		DesignerSkin.cut(graphics, font, text, view.x + 3, view.y + view.height - 9, view.width - 6, colour);
	}

	/** What a click on this block does with the belt or chain in hand. */
	private static String linkHint(Scene scene, BlockPos cell) {
		List<BlockPos> linked = scene.designer()
			.linked();
		if (linked.isEmpty())
			return "link.start";
		if (cell.equals(linked.get(linked.size() - 1)))
			return "link.back";
		return !(scene.held()
			.getItem() instanceof BeltConnectorItem) && cell.equals(linked.get(0)) ? "link.close" : "link.on";
	}
}
