package com.createengines.client;

/**
 * Tells {@code SoundTickGuardMixin} whether Minecraft's sound engine is in the middle of walking its list of ticking
 * sounds, and counts the sounds it had to hold back. Kept apart from the mixin because a mixin class cannot be named from
 * ordinary code. Client thread only.
 */
public final class SoundTickGuard {

	private static boolean walking;
	private static int deferred;

	private SoundTickGuard() {
	}

	/** The sound engine starts, or stops, walking its ticking sounds. */
	public static void walking(boolean now) {
		walking = now;
	}

	public static boolean isWalking() {
		return walking;
	}

	/** A ticking sound that something started during the walk was held for the engine's next tick. */
	public static void deferred() {
		deferred++;
	}

	public static int deferredCount() {
		return deferred;
	}
}
