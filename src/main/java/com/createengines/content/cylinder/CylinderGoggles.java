package com.createengines.content.cylinder;

import java.util.List;
import java.util.Locale;

import com.createengines.content.ChargeReadout;
import com.createengines.content.GoggleLines;
import com.createengines.content.PartCompression;
import com.createengines.content.WearReadout;
import com.createengines.content.camshaft.CamshaftBlockEntity;
import com.createengines.content.crankshaft.SplitPinGoggles;
import com.createengines.content.head.GalleryMember;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.Diagnosis;
import com.createengines.engine.LoadedBlocks;
import com.createengines.engine.sim.CycleResult;
import com.createengines.engine.sim.CylinderSpec;
import com.createengines.engine.sim.Knock;
import com.createengines.engine.sim.Thermal;
import com.createengines.engine.sim.Tuning;
import com.createengines.engine.sim.Wear;
import com.createengines.engine.topology.CylinderFault;
import com.createengines.registry.CELang;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/** What goggles say of a cylinder: what its last cycle did, what is wrong with how it is built, and how worn its parts are. */
final class CylinderGoggles {

	private CylinderGoggles() {
	}

	static void add(CylinderBlockEntity cylinder, List<Component> tooltip, boolean sneaking) {
		CELang.translate("goggles.cylinder")
			.forGoggles(tooltip);
		BlockState state = cylinder.getBlockState();
		CylinderStatus status = cylinder.status();
		int faults = status == null ? 0 : status.faults();
		if (!state.getValue(CylinderBlock.HAS_PISTON))
			faults |= CylinderFault.NO_PISTON.bit();
		if (!state.getValue(CylinderBlock.HAS_ROD))
			faults |= CylinderFault.NO_ROD.bit();
		if (status == null && cylinder.crankThrow() == null)
			faults |= CylinderFault.NOT_ON_THROW.bit();

		if (status != null && ported(state))
			GoggleLines.add(CELang.translate(status.lobe() != null || CylinderFault.BROKEN_CAM.in(faults)
					? "goggles.two_stroke.blown" : "goggles.two_stroke.crankcase")
				.style(ChatFormatting.AQUA), tooltip, 1);

		if (status != null && !CylinderFault.disables(faults))
			addCycle(cylinder, status, tooltip, sneaking);
		if (status != null && status.fuelCut())
			GoggleLines.add(CELang.translate("goggles.fuel_cut")
				.style(ChatFormatting.GOLD), tooltip, 1);
		addFaults(cylinder, faults, tooltip);
		addWear(tooltip, "goggles.wear.piston", state.getValue(CylinderBlock.HAS_PISTON), cylinder.pistonWear(), sneaking);
		addWear(tooltip, "goggles.wear.rod", state.getValue(CylinderBlock.HAS_ROD), cylinder.rodWear(), sneaking);
		addParts(cylinder, state, tooltip);
	}

	/** What the last cycle did, how it was lit and how well it is timed. */
	private static void addCycle(CylinderBlockEntity cylinder, CylinderStatus status, List<Component> tooltip, boolean sneaking) {
		CycleResult result = status.result();
		ChatFormatting colour = result.fired() ? ChatFormatting.GREEN
			: result == CycleResult.NONE ? ChatFormatting.GRAY
				: ChatFormatting.RED;
		GoggleLines.add(CELang.translate("goggles.cycle." + result.name()
				.toLowerCase(Locale.ROOT))
			.style(colour), tooltip, 1);
		// Why it did not fire, in words a player can act on (what a fault is stopping is listed with the faults below)
		Diagnosis.Cause cause = Diagnosis.ofCylinder(0, result);
		if (cause != Diagnosis.Cause.NONE)
			GoggleLines.add(CELang.translate("goggles.cylinder.cause", CELang.translate(cause.langKey())
					.string())
				.style(ChatFormatting.GRAY), tooltip, 2);
		ChargeReadout.addMixture(tooltip, status, LoadedBlocks.blockEntity(cylinder.getLevel(), cylinder.getBlockPos()
			.relative(cylinder.getBlockState()
				.getValue(CylinderBlock.FACING))) instanceof GalleryMember head ? head : null);
		if (status.sparkPlug()) {
			ChargeReadout.addPreignition(tooltip, status.preignition(), sneaking);
			if (Tuning.wearMode && Knock.intensity(status.preignition()) > 0)
				GoggleLines.add(CELang.translate("goggles.wear.knock")
					.style(ChatFormatting.GOLD), tooltip, 1);
			boolean plasma = plasmaHead(cylinder);
			GoggleLines.add(CELang.translate(plasma ? "goggles.ignition.plasma" : "goggles.ignition.spark")
				.style(ChatFormatting.GRAY), tooltip, 1);
			if (!plasma)
				ChargeReadout.addFouling(tooltip, status.fouling(), sneaking);
		} else if (!Float.isNaN(status.chargeTemp()) && !Float.isNaN(status.ignitionTemp()))
			GoggleLines.add(CELang.translate("goggles.compression", com.createengines.config.Temperatures.format(Thermal.chargeDegrees(status.chargeTemp())),
					com.createengines.config.Temperatures.format(Thermal.chargeDegrees(status.ignitionTemp())))
				.style(status.chargeTemp() >= status.ignitionTemp() ? ChatFormatting.GRAY : ChatFormatting.GOLD), tooltip, 1);
		if (!Float.isNaN(status.timingError()))
			GoggleLines.add(CELang.translate("goggles.timing", CamshaftBlockEntity.timingText(status.timingError()))
				.style(Math.abs(status.timingError()) < 7.5f ? ChatFormatting.GRAY : ChatFormatting.GOLD), tooltip, 1);
		else if (status.lobe() != null)
			GoggleLines.add(CELang.translate("goggles.timing", CELang.translate(ported(cylinder.getBlockState())
						? "goggles.timing.unlocked.two_stroke" : "goggles.timing.unlocked")
					.component())
				.style(ChatFormatting.RED), tooltip, 1);
		GoggleLines.add(CELang.translate("goggles.phase", Math.round(((status.tdcAngle() % 360) + 360) % 360))
			.style(ChatFormatting.DARK_GRAY), tooltip, 1);
	}

	private static boolean ported(BlockState state) {
		return state.getBlock() instanceof CylinderBlock block && block.ported();
	}

	/** Whether the head over {@code cylinder} holds a Plasma Injection System. */
	private static boolean plasmaHead(CylinderBlockEntity cylinder) {
		return cylinder.getLevel()
			.getBlockState(cylinder.getBlockPos()
				.relative(cylinder.getBlockState()
					.getValue(CylinderBlock.FACING)))
			.getOptionalValue(com.createengines.content.head.CylinderHeadBlock.PLASMA)
			.orElse(false);
	}

	private static void addFaults(CylinderBlockEntity cylinder, int faults, List<Component> tooltip) {
		for (CylinderFault fault : CylinderFault.values())
			if (fault.in(faults))
				GoggleLines.add(CELang.translate(fault.langKey())
					.style(fault.disablesCylinder ? ChatFormatting.RED : ChatFormatting.GOLD), tooltip, 1);
		// On an engine the fault above says it already
		if (cylinder.showsThrown() && !CylinderFault.THROWN_ROD.in(faults))
			GoggleLines.add(CELang.translate("goggles.wear.thrown")
				.style(ChatFormatting.RED), tooltip, 1);
		if (cylinder.showsSeized() && !CylinderFault.SEIZED.in(faults))
			GoggleLines.add(CELang.translate("goggles.wear.seized")
				.style(ChatFormatting.RED), tooltip, 1);
	}

	/** How worn a part is, only with the wear mode on and once it has any (a cylinder that never wore says nothing). */
	private static void addWear(List<Component> tooltip, String key, boolean fitted, double wear, boolean sneaking) {
		int percent = (int) Math.round(wear * 100);
		if (!Tuning.wearMode || !fitted || percent < 5)
			return;
		GoggleLines.add(CELang.translate(key, percent)
			.style(WearReadout.colour(wear)), tooltip, 1);
		if (sneaking)
			GoggleLines.add(CELang.translate(Wear.repairable(wear) ? "goggles.wear.light" : "goggles.wear.heavy")
				.style(ChatFormatting.DARK_GRAY), tooltip, 2);
	}

	/** The kinds of part fitted, where they are not the plain ones. */
	private static void addParts(CylinderBlockEntity cylinder, BlockState state, List<Component> tooltip) {
		PartCompression compression = state.getValue(CylinderBlock.COMPRESSION);
		if (compression != PartCompression.STANDARD)
			GoggleLines.add(CELang.translate("goggles.piston." + compression.getSerializedName())
				.style(ChatFormatting.AQUA), tooltip, 1);
		int rings = state.getValue(CylinderBlock.RINGS);
		if (rings > 0)
			GoggleLines.add(CELang.translate("goggles.piston.rings", rings, CylinderSpec.MAX_RINGS)
				.style(ChatFormatting.AQUA), tooltip, 1);
		// Which rod is in matters with the wear mode on or off, as it drags and weighs its own way either way
		if (state.getValue(CylinderBlock.HAS_ROD) && cylinder.rodKind() != Wear.Rod.STANDARD)
			GoggleLines.add(CELang.translate("goggles.wear.rod." + cylinder.rodKind()
				.name()
				.toLowerCase(Locale.ROOT))
				.style(ChatFormatting.AQUA), tooltip, 1);
		SplitPinGoggles.forCylinder(cylinder, tooltip);
	}
}
