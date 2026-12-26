package com.createengines.client.designer;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.designer.DesignerDials;
import com.createengines.content.pack.designer.DesignerGrid;
import com.createengines.registry.CELang;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Which dial of the block pointed at the wheel moves; pointing at another block starts at its first. */
final class DesignerDialPick {

	private int dial;
	private @Nullable BlockPos dialled;

	private static List<DesignerDials.Set> on(DesignerViewport view, BlockPos cell) {
		return view.build() == null ? List.of() : DesignerDials.on(view.build(), DesignerGrid.at(cell));
	}

	private int chosen(BlockPos cell, int of) {
		if (!cell.equals(dialled)) {
			dialled = cell;
			dial = 0;
		}
		return Math.floorMod(dial, of);
	}

	/** The number of the dial the wheel would move on this block, or -1 for a block with none. */
	int at(DesignerViewport view, BlockPos cell) {
		List<DesignerDials.Set> dials = on(view, cell);
		return dials.isEmpty() ? -1 : chosen(cell, dials.size());
	}

	/** Moves on to the block's next dial. */
	void next(DesignerViewport view, BlockPos cell) {
		if (!on(view, cell).isEmpty())
			dial = chosen(cell, Integer.MAX_VALUE) + 1;
	}

	/** The dial the wheel would move, and where it stands; null for a block with none. */
	@Nullable Component said(DesignerViewport view, BlockPos cell) {
		List<DesignerDials.Set> dials = on(view, cell);
		if (dials.isEmpty())
			return null;
		var box = dials.get(chosen(cell, dials.size()))
			.box();
		Component said = Component.literal(box.label.getString() + " " + box.formatValue());
		return dials.size() == 1 ? said : said.copy()
			.append(CELang.translate("designer.screen.more_dials")
				.component());
	}
}
