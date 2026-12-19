package com.createengines.content.airflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GlowFadeTest {

	@Test
	void startsDarkAndEndsFull() {
		assertEquals(0, GlowFade.opacity(0));
		assertEquals(0.5f, GlowFade.opacity(GlowFade.TICKS / 2), 1e-6);
		assertEquals(1, GlowFade.opacity(GlowFade.TICKS));
		// A client clock behind the stamp, and a pipe that was hot before it was ever seen
		assertEquals(0, GlowFade.opacity(-5));
		assertEquals(1, GlowFade.opacity(Float.POSITIVE_INFINITY));
	}

	@Test
	void onlyEverRisesAndWithoutAJump() {
		float last = 0;
		for (float age = 0; age <= GlowFade.TICKS; age += 0.25f) {
			float now = GlowFade.opacity(age);
			assertTrue(now >= last, "fell at " + age);
			assertTrue(now - last < 0.01f, "jumped at " + age);
			last = now;
		}
	}
}
