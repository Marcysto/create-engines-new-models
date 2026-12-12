package com.createengines.content;

/**
 * Carries an engine's speed smoothly from one the game was told to the next. A speed arrives at most every half second
 * ({@code EngineController.SYNC_INTERVAL}), and the synthesizer reaches each in about a tenth of a second and then holds
 * it: heard as stairs in the pitch. Here each change is spread over about as long as the one before it took to come, so
 * the pitch is still moving when the next arrives. Pure Java so it is tested; times are passed in.
 */
final class NoteGlide {

	/** The least and most seconds a change is spread over. */
	static final double LEAST = 0.05;
	static final double MOST = 0.5;
	/** How much longer than the last gap, so a speed a tick late finds the pitch still on its way. */
	private static final double OVERLAP = 1.15;

	private boolean started;
	private float from;
	private float to;
	private long since;
	private double seconds;

	/** The speed to play at {@code nowNanos}, on the way to {@code target}, the latest the game was told. */
	float toward(float target, long nowNanos) {
		if (!started) {
			started = true;
			from = to = target;
			since = nowNanos;
			seconds = MOST;
			return target;
		}
		if (target != to) {
			double gap = (nowNanos - since) * 1e-9;
			from = at(nowNanos);
			to = target;
			since = nowNanos;
			seconds = Math.clamp(gap, LEAST, MOST) * OVERLAP;
		}
		return at(nowNanos);
	}

	/** Forgets where it was, so the next speed is taken at once. */
	void reset() {
		started = false;
	}

	private float at(long nowNanos) {
		double share = Math.clamp((nowNanos - since) * 1e-9 / seconds, 0, 1);
		return (float) (from + (to - from) * share);
	}
}
