package com.createengines.client.designer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.pack.designer.DesignerWear;
import com.createengines.registry.CELang;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** What the designer says of the parts that want servicing: what is the matter with each, and what sets it right. */
final class DesignerWearText {

	/** Most lines a tooltip gives them. */
	private static final int MOST_LINES = 6;

	private DesignerWearText() {
	}

	/** Parts alike are one line: the same kind, cured the same way. */
	private record Alike(DesignerWear.Kind kind, boolean kit) {
	}

	private static Component text(String key, Object... args) {
		return CELang.translate("designer.wear." + key, args)
			.component();
	}

	private static Component name(DesignerWear.Kind kind) {
		return text(kind.name()
			.toLowerCase(Locale.ROOT));
	}

	private static Component line(DesignerWear worst, int count) {
		Component said = name(worst.kind());
		int percent = (int) Math.round(worst.wear() * 100);
		if (count > 1)
			said = worst.kind()
				.failure() ? text("many", count, said) : text("worn.many", count, said, percent);
		else if (!worst.kind()
			.failure())
			said = text("worn", said, percent);
		return text(worst.kit() ? "use_kit" : "fit_new", said);
	}

	/** The worst of the block in {@code cell}, or null when nothing there wants servicing. {@code wear} is worst first. */
	static @Nullable DesignerWear worstIn(List<DesignerWear> wear, BlockPos cell) {
		for (DesignerWear part : wear)
			if (part.cell()
				.equals(cell))
				return part;
		return null;
	}

	static Component said(DesignerWear part) {
		return line(part, 1);
	}

	/** The failures in a few words for the verdict, or null with none. */
	static @Nullable Component failures(List<DesignerWear> wear) {
		if (wear.isEmpty() || !wear.get(0)
			.kind()
			.failure())
			return null;
		long failed = wear.stream()
			.filter(part -> part.kind()
				.failure())
			.count();
		Component first = name(wear.get(0)
			.kind());
		return failed == 1 ? first : CELang.translate("designer.screen.faults", first, failed - 1)
			.component();
	}

	/** Everything that wants servicing, a line to each kind of part. */
	static List<Component> lines(List<DesignerWear> wear) {
		// Worst first, so the first of each kind is its worst
		Map<Alike, DesignerWear> worst = new LinkedHashMap<>();
		Map<Alike, Integer> counts = new LinkedHashMap<>();
		for (DesignerWear part : wear) {
			Alike alike = new Alike(part.kind(), part.kit());
			worst.putIfAbsent(alike, part);
			counts.merge(alike, 1, Integer::sum);
		}
		List<Component> lines = new ArrayList<>();
		worst.forEach((alike, part) -> {
			if (lines.size() < MOST_LINES)
				lines.add(line(part, counts.get(alike)));
		});
		if (worst.size() > MOST_LINES)
			lines.add(text("more", worst.size() - MOST_LINES));
		return lines;
	}
}
