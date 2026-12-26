package com.createengines.content.pack;

import java.util.List;
import java.util.Set;

import com.createengines.content.GoggleLines;
import com.createengines.registry.CELang;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;

/**
 * What a placed Packed Engine tells a player about using it: the last lines of its goggle readout, and the card an empty hand
 * gets for right-clicking it, which says how it is started, fed, controlled and unpacked as it stands now.
 */
final class PackGuide {

	private PackGuide() {
	}

	/** How to unpack it and where to read the rest, under the goggles' readout of {@code design}. */
	static void goggles(List<Component> tooltip, PackedDesign design) {
		BlockPos full = design.size();
		GoggleLines.add(CELang.translate("goggles.pack.unpack", full.getX(), full.getY(), full.getZ())
			.style(ChatFormatting.GRAY), tooltip, 1);
		GoggleLines.add(CELang.translate("goggles.pack.help")
			.style(ChatFormatting.DARK_GRAY), tooltip, 1);
	}

	/** Server only: sends the card to {@code player}. */
	static void explain(Player player, PackedEngineBlockEntity pack) {
		PackedDesign design = pack.design();
		if (design == null)
			return;
		BlockPos full = design.size();
		say(player, line("pack.help.title", BenchtopDesigner.sizeName(pack.size())), ChatFormatting.GOLD);
		say(player, line("pack.help.shaft", side(pack.getBlockState()
			.getValue(PackedEngineBlock.FACING))), ChatFormatting.GRAY);
		if (pack.refused())
			say(player, line("goggles.pack.refused"), ChatFormatting.RED);
		else if (pack.summary() != null && pack.summary()
			.state()
			.turning())
			say(player, line("pack.help.running"), ChatFormatting.GREEN);
		else
			say(player, line(pack.starterFitted() ? "pack.help.starter_fitted" : "pack.help.start"), ChatFormatting.YELLOW);
		say(player, fuel(pack), ChatFormatting.GRAY);
		say(player, line("pack.help.fluids"), ChatFormatting.GRAY);
		say(player, line("pack.help.redstone"), ChatFormatting.GRAY);
		say(player, line("pack.help.unpack", full.getX(), full.getY(), full.getZ()), ChatFormatting.AQUA);
		say(player, line("pack.help.parts"), ChatFormatting.GRAY);
	}

	/** The faces that take fuel, known once the engine inside has been set up. */
	private static MutableComponent fuel(PackedEngineBlockEntity pack) {
		PackedEngine engine = pack.engine();
		if (engine == null)
			return line("pack.help.fuel.unknown");
		Set<Direction> inlets = engine.ports()
			.inlets();
		if (inlets.size() == Direction.values().length)
			return line("pack.help.fuel.any");
		MutableComponent faces = Component.empty();
		for (Direction face : inlets) {
			if (!faces.getSiblings()
				.isEmpty())
				faces.append(", ");
			faces.append(side(face));
		}
		return line("pack.help.fuel.faces", faces);
	}

	/** A face's name, as the designer's editor says it. */
	private static Component side(Direction face) {
		return line("designer.screen.side." + face.getName());
	}

	private static MutableComponent line(String key, Object... args) {
		return CELang.translate(key, args)
			.component();
	}

	private static void say(Player player, MutableComponent line, ChatFormatting colour) {
		player.displayClientMessage(line.withStyle(colour), false);
	}
}
