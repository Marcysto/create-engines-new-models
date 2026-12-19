package com.createengines.forge.shim;

import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

/**
 * 1.21's {@code GameTestHelper.makeMockPlayer(GameType)} makes a mock player of the given game mode; 1.20.1's makes
 * only a creative one. This is the 1.21 one, so a survival test (items used up, no free placing) stays a survival test.
 */
public final class GameTestPlayers {

	private GameTestPlayers() {
	}

	public static Player mock(GameTestHelper helper, GameType mode) {
		return new Player(helper.getLevel(), BlockPos.ZERO, 0.0F, new GameProfile(UUID.randomUUID(), "test-mock-player")) {
			@Override
			public boolean isSpectator() {
				return mode == GameType.SPECTATOR;
			}

			@Override
			public boolean isCreative() {
				return mode.isCreative();
			}

			@Override
			public boolean isLocalPlayer() {
				return true;
			}
		};
	}
}
