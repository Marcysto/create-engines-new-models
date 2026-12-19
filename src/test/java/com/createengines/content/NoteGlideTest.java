package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A speed told every half second is played as a slope, not as stairs (the author, 2026-12-12). */
class NoteGlideTest {

	private static final long TICK = 50_000_000L;

	@Test
	void aClimbToldEveryTenTicksMovesEveryTickByAboutTheSameAmount() {
		NoteGlide glide = new NoteGlide();
		float before = glide.toward(100, 0);
		for (int tick = 1; tick <= 100; tick++) {
			float now = glide.toward(100 + 8 * (tick / 10), tick * TICK);
			// Once under way: told 8 more every 10 ticks, so about 0.8 a tick and never held or jumped
			if (tick > 20)
				assertTrue(now - before > 0.4f && now - before < 1.2f, "tick " + tick + " moved " + (now - before));
			before = now;
		}
	}

	@Test
	void itArrivesAtTheSpeedToldAndStaysThere() {
		NoteGlide glide = new NoteGlide();
		glide.toward(100, 0);
		glide.toward(120, 20 * TICK);
		assertEquals(120, glide.toward(120, 40 * TICK), 1e-4);
		assertEquals(120, glide.toward(120, 400 * TICK), 1e-4);
	}

	@Test
	void afterAResetTheNextSpeedIsTakenAtOnce() {
		NoteGlide glide = new NoteGlide();
		glide.toward(100, 0);
		glide.reset();
		assertEquals(30, glide.toward(30, TICK), 1e-4);
	}

	@Test
	void onlyFiringsTooFastToTellApartLeaveTheDrawnCranksTime() {
		// A V12 at Create's usual limit still keeps step with the flashes
		assertEquals(0, EngineNoteDrive.toneShare(12, 256), 1e-6);
		assertEquals(1, EngineNoteDrive.toneShare(8, 2048), 1e-6);
		assertEquals(0.5, EngineNoteDrive.toneShare(8, 37.5f * 120 / 8), 1e-4);
	}
}
