package com.createengines.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class SoundTickGuardTest {

	@AfterEach
	void reset() {
		SoundTickGuard.walking(false);
	}

	@Test
	void startsNotWalking() {
		assertFalse(SoundTickGuard.isWalking());
	}

	@Test
	void followsTheSoundEnginesWalk() {
		SoundTickGuard.walking(true);
		assertTrue(SoundTickGuard.isWalking());
		SoundTickGuard.walking(false);
		assertFalse(SoundTickGuard.isWalking());
	}

	@Test
	void countsTheSoundsItHeldBack() {
		int before = SoundTickGuard.deferredCount();
		SoundTickGuard.deferred();
		SoundTickGuard.deferred();
		assertEquals(before + 2, SoundTickGuard.deferredCount());
	}
}
