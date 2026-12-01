package com.createengines.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Asks whether a player may build in places other than the one they clicked, as a tool that builds many blocks does. */
public final class BuildPermission {

	private BuildPermission() {
	}

	/**
	 * Whether spawn protection, the world border and any claim or protection mod let the player build at {@code pos}. A mod is
	 * asked through the ordinary place event, as it would be for the player's own hand.
	 */
	public static boolean mayBuild(Player player, Level level, BlockPos pos) {
		if (!level.mayInteract(player, pos))
			return false;
		BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
		BlockEvent.EntityPlaceEvent event = new BlockEvent.EntityPlaceEvent(snapshot, level.getBlockState(pos.below()), player);
		NeoForge.EVENT_BUS.post(event);
		return !event.isCanceled();
	}
}
