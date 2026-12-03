package com.createengines.engine.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class ImportThrottleTest {

	private static final UUID A = new UUID(1, 1);
	private static final UUID B = new UUID(2, 2);

	@Test
	void aFloodFromOnePlayerIsAnsweredOncePerInterval() {
		ImportThrottle throttle = new ImportThrottle();
		assertTrue(throttle.allow(A, 100));
		int let = 0;
		for (int tick = 100; tick < 100 + ImportThrottle.INTERVAL; tick++)
			if (throttle.allow(A, tick))
				let++;
		assertEquals(0, let, "nothing gets through inside the interval");
		assertTrue(throttle.allow(A, 100 + ImportThrottle.INTERVAL), "the next interval starts");
	}

	@Test
	void aRefusedTryDoesNotExtendTheWait() {
		ImportThrottle throttle = new ImportThrottle();
		assertTrue(throttle.allow(A, 0));
		for (int tick = 1; tick < ImportThrottle.INTERVAL; tick++)
			assertFalse(throttle.allow(A, tick));
		// Hammering the packet must not keep a player locked out for longer than the interval
		assertTrue(throttle.allow(A, ImportThrottle.INTERVAL));
	}

	@Test
	void playersDoNotShareAnInterval() {
		ImportThrottle throttle = new ImportThrottle();
		assertTrue(throttle.allow(A, 5));
		assertTrue(throttle.allow(B, 5));
		assertFalse(throttle.allow(A, 6));
		assertFalse(throttle.allow(B, 6));
	}

	@Test
	void aClockThatWentBackwardsDoesNotLockAnyoneOut() {
		ImportThrottle throttle = new ImportThrottle();
		assertTrue(throttle.allow(A, 1_000_000));
		assertTrue(throttle.allow(A, 10), "a different world's clock");
	}

	@Test
	void finishedPlayersAreForgottenSoTheMemoryStaysSmall() {
		ImportThrottle throttle = new ImportThrottle();
		for (int i = 0; i < 10_000; i++)
			assertTrue(throttle.allow(new UUID(i, i), i * 100L));
		assertTrue(throttle.remembered() <= ImportThrottle.PRUNE_AT + 1, "remembered " + throttle.remembered());
	}
}
