package com.createengines.client;

/**
 * Starts an engine voice's audio source again when a hitch has run its queue dry, so the engine is heard again as soon as
 * the game is back instead of falling silent.
 *
 * <p>The sound engine keeps a streamed voice four reads ahead, a fifth of a second for an engine note, and tops it up once
 * a client tick. A hitch longer than that (a garbage collection, a chunk burst, a machine busy with something else) plays
 * the queue out, and OpenAL stops the source. Minecraft takes a stopped source for a finished sound and lets it go, so
 * every engine note and the shared engine voice ended together on any long enough hitch, and were only replaced once their
 * owners noticed, a second or more later. A hitch every second or so kept them silent nearly all the time. Our streams never
 * end on their own, so a stopped source with audio still queued that nobody asked to stop can only be a starved one: it is
 * played on from what is queued. {@code StarvedStreamMixin} on {@code Channel.updateStream} asks here; it is counted, so
 * the client audit can tell that it still applies to the game it runs in. Pure Java so the rule can be tested.
 */
public final class StarvedStreams {

	/** OpenAL's {@code AL_STOPPED}. */
	public static final int AL_STOPPED = 0x1014;

	private static volatile int resumed;

	private StarvedStreams() {
	}

	/**
	 * Whether a source is to be played on after the stream was topped up.
	 *
	 * @param ours            whether its stream is one of ours, which never ends on its own
	 * @param stoppedOnPurpose whether the sound engine asked it to stop
	 * @param state           its OpenAL state
	 * @param queued          buffers queued on it after the top-up
	 */
	public static boolean resume(boolean ours, boolean stoppedOnPurpose, int state, int queued) {
		return ours && !stoppedOnPurpose && state == AL_STOPPED && queued > 0;
	}

	/** A starved source was played on; called on the sound thread. Returns how many have been so far. */
	public static int resumed() {
		return ++resumed;
	}

	public static int count() {
		return resumed;
	}
}
