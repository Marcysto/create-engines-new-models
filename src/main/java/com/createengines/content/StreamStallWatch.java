package com.createengines.content;

/**
 * Notices a streamed voice the sound engine still lists as playing but has stopped reading from, which is silence that
 * nothing else reports (the instance is "active", so the engine's bangs keep giving way to it). A hitch such as a world
 * load can starve the audio source, and a starved source stays stopped. The game's own sound engine reads a playing
 * stream about ten times a second, so many ticks in a row with no read means it is dead. Something that fills a larger
 * buffer at each read (another mod, or a launcher's sound library) reads it far less often, so the run only counts once
 * the audio already handed over has had time to play. Ticks that arrive after a long gap are not counted: a frozen game
 * says nothing about the stream. Pure Java so it can be tested.
 */
public final class StreamStallWatch {

	/** Ticks in a row without a read before the stream is called stalled: three quarters of a second. */
	static final int STALLED_TICKS = 15;
	/** A tick this long after the last one means the game hitched, so it neither counts nor clears the run. */
	static final long HITCH_NANOS = 150_000_000L;
	/** The most audio counted as still to be played, so a stream handed far too much is still noticed in the end. */
	static final long MAX_AHEAD_NANOS = 5_000_000_000L;

	private long lastHanded;
	private long ahead;
	private long lastTick;
	private int quiet;

	/**
	 * One game tick, given how much audio the stream has handed over so far, as time to play. Returns whether the stream
	 * has stalled.
	 */
	public boolean tick(long handedNanos, long nowNanos) {
		long gap = nowNanos - lastTick;
		lastTick = nowNanos;
		boolean hitch = gap > HITCH_NANOS || gap < 0;
		if (!hitch)
			ahead = Math.max(0, ahead - gap);
		if (handedNanos != lastHanded) {
			ahead = Math.min(MAX_AHEAD_NANOS, ahead + handedNanos - lastHanded);
			lastHanded = handedNanos;
			quiet = 0;
			return false;
		}
		if (hitch) {
			quiet = 0;
			return false;
		}
		return ++quiet >= STALLED_TICKS && ahead == 0;
	}
}
