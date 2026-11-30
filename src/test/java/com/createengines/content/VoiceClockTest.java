package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

class VoiceClockTest {

	@Test
	void aNewVoiceGetsItsMomentToStart() {
		assertFalse(VoiceClock.settled(100, 100));
		assertFalse(VoiceClock.settled(100 + VoiceClock.SETTLE_TICKS - 1, 100));
		assertTrue(VoiceClock.settled(100 + VoiceClock.SETTLE_TICKS, 100));
	}

	/** Joining a world whose clock is behind the last one's must not leave the old voices holding their slots for ever. */
	@Test
	void aVoiceFromAnotherWorldsLaterClockIsStale() {
		assertTrue(VoiceClock.settled(50, 1_000_000));
		assertTrue(VoiceClock.settled(0, Long.MAX_VALUE / 2));
	}

	@Test
	void theClockCountsTheTicksItIsGiven() {
		long before = VoiceClock.now();
		VoiceClock.tick();
		VoiceClock.tick();
		assertEquals(before + 2, VoiceClock.now());
	}

	/**
	 * The engine notes that stayed silent after a sound reload on a server that was behind: they were aged by the world's
	 * game time, which the server holds back. The unit tests have no game, so this reads the source of everything that rests
	 * or ages a sound.
	 */
	@Test
	void noSoundIsAgedByTheWorldsGameTime() throws IOException {
		for (String file : List.of("MachineLoopSound.java", "starter/StarterWhirSound.java", "EngineNoteSound.java")) {
			String source = Files.readString(Path.of("src/main/java/com/createengines/content", file));
			assertTrue(source.contains("long now = VoiceClock.now();"), file + " starts its sounds by another clock");
			for (String line : source.lines()
				.toList())
				// The world's time still runs the shared room's scene and forgets exhaust openings
				if (line.contains("getGameTime()"))
					assertFalse(line.contains("startedAt") || line.contains("BUDGET") || line.contains("lost("),
						file + ": " + line.strip());
		}
	}

	@Test
	void extremeClocksDoNotOverflowIntoNonsense() {
		assertTrue(VoiceClock.settled(Long.MIN_VALUE / 2, Long.MAX_VALUE / 2));
		assertTrue(VoiceClock.settled(Long.MAX_VALUE / 2, 0));
	}
}
