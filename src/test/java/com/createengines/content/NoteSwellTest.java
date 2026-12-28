package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.content.EngineNoteSynth.Params;

/** A throttle thrown open or shut is heard to swell and sag, not switch, at any tick rate, and nonsense does not stick. */
class NoteSwellTest {

	private static final long TICK = 50_000_000L;
	/** What a pressure plate does: an engine at its idle stop, and the same one with its throttle wide open. */
	private static final float IDLE = 0;
	private static final float OPEN = 0.85f;

	/** Ticks {@code swell} towards {@code load} from {@code from} for {@code seconds} and gives the last figure heard. */
	private static float run(NoteSwell swell, long from, double seconds, float load) {
		float heard = 0;
		for (long at = from + TICK; at <= from + (long) (seconds * 1e9); at += TICK)
			heard = swell.toward(load, at);
		return heard;
	}

	private static float loudness(float load) {
		return NoteThrottle.gain(load, 1);
	}

	@Test
	void theFirstLoadIsTakenAsItIs() {
		assertEquals(OPEN, new NoteSwell().toward(OPEN, 0));
	}

	@Test
	void aPedalStampedSwellsOverAboutASecond() {
		NoteSwell swell = new NoteSwell();
		swell.toward(IDLE, 0);
		float first = swell.toward(OPEN, TICK);
		assertTrue(first < 0.2f * OPEN, "the first tick is most of the way already: " + first);
		assertTrue(loudness(first) - loudness(IDLE) < 0.4f * (loudness(OPEN) - loudness(IDLE)), "no jump in level");
		float soon = run(swell, TICK, 0.4, OPEN);
		assertTrue(soon > 0.5f * OPEN && soon < 0.8f * OPEN, "after half a second: " + soon);
		assertTrue(run(swell, TICK + 8 * TICK, 1.5, OPEN) > 0.95f * OPEN, "and then all the way");
	}

	@Test
	void aPedalLetGoDiesAwayMoreSlowlyThanItCame() {
		NoteSwell swell = new NoteSwell();
		swell.toward(OPEN, 0);
		float half = run(swell, 0, 0.5, IDLE);
		assertTrue(loudness(half) > loudness(IDLE) + 0.66f * (loudness(OPEN) - loudness(IDLE)),
			"two thirds of its level half a second on: " + half);
		float second = run(swell, 10 * TICK, 0.5, IDLE);
		assertTrue(second > 0.25f * OPEN && second < half, "still on its way down after a second: " + second);
		assertTrue(run(swell, 20 * TICK, 3, IDLE) < 0.05f * OPEN, "and quiet in the end");
		assertTrue(NoteSwell.FALL > NoteSwell.RISE);
	}

	@Test
	void theTickRateDoesNotChangeHowLongItTakes() {
		NoteSwell steady = new NoteSwell();
		NoteSwell lagging = new NoteSwell();
		steady.toward(IDLE, 0);
		lagging.toward(IDLE, 0);
		float often = run(steady, 0, 1, OPEN);
		float once = lagging.toward(OPEN, 20 * TICK);
		assertEquals(often, once, 1e-4);
	}

	@Test
	void nonsenseIsPassedOnAndForgotten() {
		NoteSwell swell = new NoteSwell();
		swell.toward(OPEN, 0);
		assertTrue(Float.isNaN(swell.toward(Float.NaN, TICK)));
		assertEquals(IDLE, swell.toward(IDLE, 2 * TICK), "the next figure starts afresh");
		assertEquals(IDLE, swell.toward(IDLE, 0), 1e-6, "and a clock that steps back does no harm");
		assertTrue(Float.isFinite(swell.toward(OPEN, -TICK)));
	}

	private static Params running(float load, float combustion, float rpm) {
		return new Params(rpm, new float[] {0, 360}, 1, load, combustion, 0.5f, NoteSwell.sharpness(load, 0));
	}

	@Test
	void theCrackSwellsWithTheLoad() {
		NoteSwell swell = new NoteSwell();
		swell.swelled(running(IDLE, 1, 100), 0, 0);
		Params opening = swell.swelled(running(OPEN, 1, 100), 0, TICK);
		assertTrue(opening.load() > IDLE && opening.load() < OPEN);
		assertEquals(NoteSwell.sharpness(opening.load(), 0), opening.sharpness());
		assertEquals(100, opening.rpm(), "nothing else is touched");
	}

	@Test
	void aStoppedOrSilentEngineIsLeftAloneAndStartsAfresh() {
		NoteSwell swell = new NoteSwell();
		swell.swelled(running(IDLE, 1, 100), 0, 0);
		for (Params still : new Params[] {running(OPEN, 0, 100), running(OPEN, 1, 0)}) {
			assertSame(still, swell.swelled(still, 0, TICK));
			assertEquals(OPEN, swell.swelled(running(OPEN, 1, 100), 0, 2 * TICK).load());
			swell.reset();
			swell.swelled(running(IDLE, 1, 100), 0, 0);
		}
	}

	@Test
	void boostCracksHarderAndNothingCracksPastFull() {
		assertEquals(0.15f, NoteSwell.sharpness(0, 0), 1e-6);
		assertEquals(0.7f, NoteSwell.sharpness(1.3f, 0), 1e-6);
		assertEquals(0.4f, NoteSwell.sharpness(0, 0.5f), 1e-6);
		assertEquals(1f, NoteSwell.sharpness(1, 5), 1e-6);
	}
}
