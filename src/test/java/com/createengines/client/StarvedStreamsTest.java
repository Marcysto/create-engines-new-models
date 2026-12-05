package com.createengines.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StarvedStreamsTest {

	/** OpenAL's source states; LWJGL is not on the test classpath. */
	private static final int AL_INITIAL = 0x1011, AL_PLAYING = 0x1012, AL_PAUSED = 0x1013, AL_STOPPED = 0x1014;

	@Test
	void anEngineVoiceThatRanDryPlaysOn() {
		assertTrue(StarvedStreams.resume(true, false, AL_STOPPED, 4));
	}

	@Test
	void aVoiceTheSoundEngineStoppedEnds() {
		assertFalse(StarvedStreams.resume(true, true, AL_STOPPED, 4));
	}

	@Test
	void anotherModsOrTheGamesStreamIsLeftAlone() {
		// Music and records end by running out, which looks the same
		assertFalse(StarvedStreams.resume(false, false, AL_STOPPED, 4));
	}

	@Test
	void aPlayingPausedOrNewSourceIsLeftAlone() {
		assertFalse(StarvedStreams.resume(true, false, AL_PLAYING, 4));
		assertFalse(StarvedStreams.resume(true, false, AL_PAUSED, 4));
		assertFalse(StarvedStreams.resume(true, false, AL_INITIAL, 4));
	}

	@Test
	void aSourceWithNothingQueuedIsNotPlayed() {
		assertFalse(StarvedStreams.resume(true, false, AL_STOPPED, 0));
	}

	@Test
	void theStoppedStateIsOpenAls() {
		// What Minecraft's own Channel.stopped() compares with
		assertEquals(4116, StarvedStreams.AL_STOPPED);
	}
}
