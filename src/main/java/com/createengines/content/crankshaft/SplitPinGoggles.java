package com.createengines.content.crankshaft;

import java.util.List;

import com.createengines.content.GoggleLines;
import com.createengines.content.cylinder.CylinderBlockEntity;
import com.createengines.registry.CELang;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** What goggles say of a split pin: on a throw, that it is fitted and how far apart its pins are; on a cylinder, which pin its rod rides. */
public final class SplitPinGoggles {

	private SplitPinGoggles() {
	}

	/** Adds the throw's lines; whether it added any. */
	public static boolean forThrow(CrankshaftBlockEntity crank, List<Component> tooltip) {
		if (!crank.hasSplitPin() || crank.getLevel() == null)
			return false;
		GoggleLines.add(CELang.translate("goggles.split_pin", Math.round(crank.splitAngle()))
			.style(ChatFormatting.AQUA), tooltip, 1);
		if (!SplitPins.moves(at -> crank.getLevel()
			.getBlockState(at), crank.getBlockPos()))
			GoggleLines.add(CELang.translate("goggles.split_pin.idle")
				.style(ChatFormatting.GOLD), tooltip, 2);
		return true;
	}

	/** Adds a cylinder's line, when the throw it sits on has a split pin. */
	public static void forCylinder(CylinderBlockEntity cylinder, List<Component> tooltip) {
		CrankshaftBlockEntity crank = cylinder.crankThrow();
		if (crank == null || !crank.hasSplitPin() || cylinder.getLevel() == null)
			return;
		double share = SplitPins.share(at -> cylinder.getLevel()
			.getBlockState(at), crank.getBlockPos(), cylinder.getBlockPos());
		String which = share > 0 ? "ahead" : share < 0 ? "behind" : "centre";
		GoggleLines.add(CELang.translate("goggles.split_pin.rod." + which)
			.style(share == 0 ? ChatFormatting.GRAY : ChatFormatting.AQUA), tooltip, 1);
	}
}
