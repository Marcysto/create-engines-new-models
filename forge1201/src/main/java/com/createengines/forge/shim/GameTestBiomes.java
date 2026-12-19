package com.createengines.forge.shim;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Either;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;

/**
 * 1.21's {@code FillBiomeCommand.fill(level, from, to, biome)}, which the GameTests use to paint a biome. 1.20.1's is
 * private and takes a command source, so this runs the same {@code /fillbiome} command through the server's dispatcher,
 * silently, and answers as 1.21's does: the count filled, or the command's error.
 */
public final class GameTestBiomes {

	private GameTestBiomes() {
	}

	public static Either<Integer, CommandSyntaxException> fill(ServerLevel level, BlockPos from, BlockPos to,
			Holder.Reference<Biome> biome) {
		CommandSourceStack source = level.getServer()
			.createCommandSourceStack()
			.withLevel(level)
			.withPermission(4)
			.withSuppressedOutput();
		String command = "fillbiome " + from.getX() + " " + from.getY() + " " + from.getZ() + " " + to.getX() + " " + to.getY()
			+ " " + to.getZ() + " " + biome.key()
				.location();
		try {
			return Either.left(level.getServer()
				.getCommands()
				.getDispatcher()
				.execute(command, source));
		} catch (CommandSyntaxException e) {
			return Either.right(e);
		}
	}
}
