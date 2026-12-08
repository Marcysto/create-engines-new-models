package com.createengines.content;

import java.util.List;
import java.util.Locale;

import com.createengines.content.head.GalleryMember;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.InjectorHint;
import com.createengines.engine.sim.Mixture;
import com.createengines.registry.CELang;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** What goggles say of the charge a cylinder or a rotor's chambers last burned, in the same words on both. */
public final class ChargeReadout {

	/** Mixtures within these equivalence ratios read as balanced. */
	private static final float LEAN = (float) Mixture.LEAN_BAND;
	private static final float RICH = (float) Mixture.RICH_BAND;
	/** Share of the burn lost to lighting early from which it is said, and from which it is said in red. */
	private static final int EARLY_SHOWN = 2;
	private static final int EARLY_BAD = 15;
	/** Soot on a plug, in percent, from which it is said, and from which it is said in red. */
	private static final int SOOT_SHOWN = 5;
	private static final int SOOT_BAD = 50;

	private ChargeReadout() {
	}

	/**
	 * The mixture, and the metering that would balance one that is off.
	 *
	 * @param injector what meters the fuel, or null where none was found to suggest a setting for
	 */
	public static void addMixture(List<Component> tooltip, CylinderStatus status, GalleryMember injector) {
		if (status.rich())
			GoggleLines.add(CELang.translate("goggles.cycle.rich")
				.style(ChatFormatting.GOLD), tooltip, 1);
		if (status.lean())
			GoggleLines.add(CELang.translate("goggles.cycle.lean")
				.style(ChatFormatting.GOLD), tooltip, 1);
		float mixture = status.mixture();
		if (Float.isNaN(mixture))
			return;
		boolean off = mixture < LEAN || mixture > RICH;
		GoggleLines.add(CELang.translate("goggles.mixture", mixture(mixture))
			.style(off ? ChatFormatting.GOLD : ChatFormatting.GRAY), tooltip, 1);
		InjectorHint hint = status.injectorHint();
		if (hint != InjectorHint.NONE) {
			// The metering can't fix a shot the injector is what limits, so say what can instead
			GoggleLines.add(CELang.translate(hint.key())
				.style(ChatFormatting.AQUA), tooltip, 2);
			return;
		}
		if (off && injector != null)
			GoggleLines.add(CELang.translate("goggles.mixture.suggest",
					GalleryMember.balancedMetering(injector.meteringFraction(), mixture))
				.style(ChatFormatting.AQUA), tooltip, 2);
	}

	/** The share of the burn lost to a charge that boost lit early, once there is any to speak of. */
	public static void addPreignition(List<Component> tooltip, float share, boolean sneaking) {
		addShare(tooltip, "goggles.preignition", Math.round(share * 100), EARLY_SHOWN, EARLY_BAD, sneaking);
	}

	/** The soot on a spark plug, once there is any to speak of. */
	public static void addFouling(List<Component> tooltip, float fouling, boolean sneaking) {
		addShare(tooltip, "goggles.fouling", Math.round(fouling * 100), SOOT_SHOWN, SOOT_BAD, sneaking);
	}

	private static void addShare(List<Component> tooltip, String key, int percent, int shown, int bad, boolean sneaking) {
		if (percent < shown)
			return;
		GoggleLines.add(CELang.translate(key, percent)
			.style(percent >= bad ? ChatFormatting.RED : ChatFormatting.GOLD), tooltip, 1);
		if (sneaking)
			GoggleLines.add(CELang.translate(key + ".hint")
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
	}

	/** The mixture as a plain reading: balanced, or how many times richer or leaner than balanced it is. */
	private static Component mixture(float equivalence) {
		if (equivalence < LEAN)
			return CELang.translate("goggles.mixture.lean", String.format(Locale.ROOT, "%.1f", 1 / equivalence))
				.component();
		if (equivalence > RICH)
			return CELang.translate("goggles.mixture.rich", String.format(Locale.ROOT, "%.1f", equivalence))
				.component();
		return CELang.translate("goggles.mixture.balanced")
			.component();
	}
}
