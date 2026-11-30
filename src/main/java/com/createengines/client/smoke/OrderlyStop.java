package com.createengines.client.smoke;

import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Ends an unattended run with the world's server first and the game after it. Stopping the game with the server still
 * ticking closes the connection under packets the server is sending, and one of those logs "Exception caught in
 * connection" with a ClosedChannelException: an error in the log of a run in which every check passed, which cost the
 * Create 6.0.10-281 compatibility row a point on CI.
 */
final class OrderlyStop {

	private static IntegratedServer stopping;

	private OrderlyStop() {
	}

	static void stop() {
		Minecraft minecraft = Minecraft.getInstance();
		IntegratedServer server = minecraft.getSingleplayerServer();
		if (server == null) {
			minecraft.stop();
			return;
		}
		stopping = server;
		NeoForge.EVENT_BUS.addListener(OrderlyStop::onClientTick);
		server.halt(false);
	}

	private static void onClientTick(ClientTickEvent.Post event) {
		if (stopping != null && stopping.isShutdown()) {
			stopping = null;
			Minecraft.getInstance()
				.stop();
		}
	}
}
