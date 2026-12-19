package com.createengines.forge.shim;

import net.minecraft.server.level.ServerPlayer;

/** Sending a payload, with the 1.20.5 names. A player without the mod is not sent to. */
public final class PacketDistributor {

	private PacketDistributor() {
	}

	public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
		if (PayloadRegistrar.channel()
			.isRemotePresent(player.connection.connection))
			PayloadRegistrar.channel()
				.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), PayloadRegistrar.message(payload));
	}

	public static void sendToServer(CustomPacketPayload payload) {
		PayloadRegistrar.channel()
			.sendToServer(PayloadRegistrar.message(payload));
	}
}
