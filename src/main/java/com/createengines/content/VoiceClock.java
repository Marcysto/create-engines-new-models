package com.createengines.content;

/**
 * The clock the sounds that are started again once gone are aged and rested by: the client's own ticks, counted here.
 * <p>
 * Not the world's game time, which they were aged by before. The server sets the client's copy of it every second, so
 * while the server is behind it crawls or goes back, and it stands still while a resource reload pauses the game. A note
 * dropped by a sound reload was then taken for newer than it was and rested, and its engine was silent for many times as
 * long as meant. An age below zero still reads as stale, never "still settling". Pure Java so it can be tested.
 */
public final class VoiceClock {

	/** Ticks to leave a new instance alone before deciding the sound engine declined it. */
	static final int SETTLE_TICKS = 20;

	/** Written and read on the client thread alone. */
	private static long ticks;

	private VoiceClock() {
	}

	/** The client's ticks so far. */
	public static long now() {
		return ticks;
	}

	/** One more client tick; the client calls this on every one, the game paused or not. */
	public static void tick() {
		ticks++;
	}

	/** Whether a voice started at {@code startedAt} has had its moment to start, or is from another world's clock. */
	public static boolean settled(long now, long startedAt) {
		long age = now - startedAt;
		return age < 0 || age >= SETTLE_TICKS;
	}
}
