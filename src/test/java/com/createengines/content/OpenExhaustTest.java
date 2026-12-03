package com.createengines.content;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An open exhaust stays loud in the world; a muffled one is played as it always was. */
class OpenExhaustTest {

	@Test
	void aMuffledEngineIsPlayedAsItWas() {
		float open = OpenExhaust.share(1);
		assertEquals(0, open);
		assertEquals(EngineChorus.Settle.SETTLED, OpenExhaust.settled(EngineChorus.Settle.SETTLED, open));
		assertEquals(0.9f, OpenExhaust.volume(open));
	}

	@Test
	void anOpenEngineNeverSettlesAndPlaysAtFullVolume() {
		float open = OpenExhaust.share(0);
		assertEquals(1, OpenExhaust.settled(EngineChorus.Settle.SETTLED, open), 1e-6);
		assertEquals(1, OpenExhaust.volume(open), 1e-6);
		double decibels = 20 * Math.log10(OpenExhaust.volume(open) / OpenExhaust.volume(0) / EngineChorus.Settle.SETTLED);
		assertTrue(decibels > 3.9 && decibels < 4.1, "a steady open engine against how it was: " + decibels);
	}

	@Test
	void aPartMuffledEngineIsBetweenTheTwoAndHostileFiguresStayInRange() {
		float half = OpenExhaust.settled(0.7f, OpenExhaust.share(0.5f));
		assertTrue(half > 0.7f && half < 1);
		for (float muffling : new float[] {-5, 7, Float.NaN, Float.POSITIVE_INFINITY}) {
			float volume = OpenExhaust.volume(OpenExhaust.share(muffling));
			assertTrue(volume >= 0.9f && volume <= 1, "at " + muffling);
		}
	}
}
