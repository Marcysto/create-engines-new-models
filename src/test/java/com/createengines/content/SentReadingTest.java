package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SentReadingTest {

	/** The case comparing with last tick's reading lost: a drift slower than the step, which adds up all the same. */
	@Test
	void aSlowDriftIsSentOnceItAddsUpToAStep() {
		SentReading sent = new SentReading(1, 0.02f, 1);
		sent.sent(80, 0.5f, 80);
		int packets = 0;
		float rpm = 80;
		for (int tick = 0; tick < 200; tick++) {
			rpm += 0.1f;
			if (sent.outOfDate(rpm, 0.5f, 80)) {
				sent.sent(rpm, 0.5f, 80);
				packets++;
			}
			assertFalse(sent.outOfDate(rpm, 0.5f, 80), "never a step behind once sent: " + rpm);
		}
		assertTrue(packets >= 18 && packets <= 20, "20 RPM of drift is about 20 packets, not 200 or none: " + packets);
	}

	@Test
	void eachNumberCountsByItsOwnStep() {
		SentReading sent = new SentReading(1, 0.02f, 5);
		sent.sent(10, 0.5f, 100);
		assertFalse(sent.outOfDate(10.9f, 0.51f, 104));
		assertTrue(sent.outOfDate(11, 0.5f, 100));
		assertTrue(sent.outOfDate(10, 0.47f, 100), "down as well as up");
		assertTrue(sent.outOfDate(10, 0.5f, 105));
	}

	@Test
	void aSteadyReadingIsNeverSentAgain() {
		SentReading sent = new SentReading(0.005f, 0.005f, 0.005f);
		sent.sent(0.81f, 0.1f, 0);
		for (int tick = 0; tick < 100; tick++)
			assertFalse(sent.outOfDate(0.81f, 0.1f, 0));
	}
}
