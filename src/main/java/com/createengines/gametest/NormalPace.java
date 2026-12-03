package com.createengines.gametest;

import java.util.concurrent.locks.LockSupport;

import net.minecraft.server.level.ServerLevel;

/**
 * Holds the GameTest server to the normal tick rate while a test waits on work done on other threads.
 * <p>
 * {@code GameTestServer.waitUntilNextTick} only runs the queued tasks, so the test server ticks as fast as it can: an idle
 * batch logged 20 ticks every 13 ms. Loading, saving and generating chunks, and reading their entities, are done on other
 * threads in real time, so a wait counted in ticks for them shrank to a second or so whenever the machine was busy, and the
 * far-chunk tests failed now and then ("the engine's chunks never ticked", "no engine summary 200 ticks after loading").
 * Held to 20 ticks a second while they wait, their tick counts mean what they were written to mean.
 * <p>
 * Only the waits are held, never the ticks a test measures an engine over, and the hold falls between whole ticks, so nothing
 * timed within a tick sees it.
 */
final class NormalPace {

	private static final long TICK_NANOS = 50_000_000L;

	private static int heldTick = Integer.MIN_VALUE;
	private static long heldAt;

	private NormalPace() {
	}

	/** Call on each tick a test waits on other threads. Several tests waiting in the same tick hold it once. */
	static void hold(ServerLevel level) {
		int tick = level.getServer()
			.getTickCount();
		if (tick == heldTick)
			return;
		long wait = heldAt + TICK_NANOS - System.nanoTime();
		if (heldTick == tick - 1 && wait > 0)
			LockSupport.parkNanos(wait);
		heldTick = tick;
		heldAt = System.nanoTime();
	}
}
