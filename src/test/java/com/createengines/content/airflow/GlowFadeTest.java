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
	void fadesOutAsItFadesIn() {
		assertEquals(1, GlowFade.opacity(1, false, 0));
		assertEquals(0.5f, GlowFade.opacity(1, false, GlowFade.TICKS / 2), 1e-6);
		assertEquals(0, GlowFade.opacity(1, false, GlowFade.TICKS));
		assertEquals(0, GlowFade.opacity(1, false, Float.POSITIVE_INFINITY));
		// Heating from dark is the fade in; cooling from part way takes only the part's share of the time
		assertEquals(GlowFade.opacity(20), GlowFade.opacity(0, true, 20), 1e-6);
		assertEquals(0, GlowFade.opacity(0.5f, false, GlowFade.TICKS / 2), 1e-6);
		assertEquals(0.5f, GlowFade.opacity(0.5f, true, 0), 1e-6);
		assertEquals(0, GlowFade.opacity(0, false, 10));
	}

	@Test
	void coolingNeverRisesAndWithoutAJump() {
		float last = 1;
		for (float age = 0; age <= GlowFade.TICKS; age += 0.25f) {
			float now = GlowFade.opacity(1, false, age);
			assertTrue(now <= last, "rose at " + age);
			assertTrue(last - now < 0.01f, "jumped at " + age);
			last = now;
		}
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
