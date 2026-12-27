package com.createengines.client.smoke;

import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;

/**
 * Ends an unattended run with the world's server first, then the client's world, then the game. Stopping the game with the
 * server still ticking closes the connection under packets the server is sending, which logs "Exception caught in
 * connection". And a client left in the world while the server stops goes on ticking and drawing it with the world's settings
 * unloaded, which crashed the game in some runs. So the client thread waits here for the server, and leaves the world before
 * it does anything else.
 */
final class OrderlyStop {

	private OrderlyStop() {
	}

	static void stop() {
		Minecraft minecraft = Minecraft.getInstance();
		IntegratedServer server = minecraft.getSingleplayerServer();
		if (server != null) {
			server.halt(true);
			if (minecraft.level != null)
				minecraft.level.disconnect();
			minecraft.disconnect();
		}
		minecraft.stop();
	}
}
