package com.createengines.content;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.content.EngineNoteSynth.Voice;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An exhaust with nothing to hold it back barks: louder and harder-edged, a piped one most, a muffled one not at all. */
class NoteStraightTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	private static Voice pipes(float... lengths) {
		return new Voice(new int[] {0, 1}, lengths, Ignition.SPARK, 1);
	}

	private static float bark(Voice voice, float... muffled) {
		return NoteStraight.bark(muffled, muffled.length, voice);
	}

	@Test
	void aStraightPipeHasAllOfItAndABareOpeningMost() {
		assertEquals(1, bark(pipes(1), 0), 1e-6);
		assertEquals(1, bark(pipes(NoteStraight.PIPE_FROM), 0), 1e-6);
		assertEquals(NoteStraight.STUB, bark(pipes(0), 0), 1e-6);
		assertTrue(bark(pipes(0.2f), 0) > NoteStraight.STUB && bark(pipes(0.2f), 0) < 1);
	}

	@Test
	void aMufflerTakesItAway() {
		assertEquals(0, bark(pipes(1), 1));
		assertEquals(0, bark(pipes(1, 1), 1, 1));
		assertEquals(0.5f, bark(pipes(1), 0.5f), 1e-6);
		// The open bank of a half-muffled V barks as it would alone
		assertEquals(1, bark(pipes(1, 1), 0, 1), 1e-6);
	}

	@Test
	void withNoBarkEverySampleIsAsItWas() {
		NoteStraight straight = new NoteStraight();
		straight.follow(0, 0.5f);
		for (int i = 0; i < 1000; i++) {
			float in = (float) Math.sin(i * 0.3) * 1.5f;
			assertEquals(in, straight.next(in));
		}
	}

	@Test
	void aMufflerFittedFadesTheBarkOutRatherThanCuttingIt() {
		NoteStraight straight = new NoteStraight();
		straight.follow(1, 0);
		float barking = straight.next(0.1f);
		straight.clear();
		straight.follow(1, 0);
		straight.follow(0, 0);
		float next = straight.next(0.1f);
		assertTrue(next > 0.1f && Math.abs(next - barking) < 0.05f * barking, barking + " then " + next);
		for (int i = 0; i < 4000; i++)
			straight.follow(0, 0);
		straight.next(0.1f);
		for (int i = 0; i < 100; i++)
			straight.next(0);
		assertEquals(0, straight.next(0), 1e-6);
		straight.clear();
		straight.follow(0, 0);
		assertEquals(0.1f, straight.next(0.1f));
	}

	@Test
	void theBarkIsLouderAndSharperAndADenseEngineHasLess() {
		for (double hz : new double[] {100, 3000}) {
			double plain = level(0, 0, hz);
			double barked = level(1, 0, hz);
			double dense = level(1, 1, hz);
			assertTrue(barked > 1.1 * plain, "louder at " + hz + ": " + barked / plain);
			assertTrue(dense > plain && dense < barked, "less when dense at " + hz);
		}
		// Rasp: the top is lifted further than the bottom
		assertTrue(level(1, 0, 3000) / level(0, 0, 3000) > 1.3 * level(1, 0, 100) / level(0, 0, 100));
	}

	private static double level(float bark, float dense, double hz) {
		NoteStraight straight = new NoteStraight();
		straight.follow(bark, dense);
		double sum = 0;
		for (int i = 0; i < RATE; i++) {
			float out = straight.next((float) (0.1 * Math.sin(2 * Math.PI * hz * i / RATE)));
			sum += out * out;
		}
		return Math.sqrt(sum / RATE);
	}

	@Test
	void anOpenEngineIsClearlyLouderThanTheNoteItWasAndNeverPastFullScale() {
		NoteExit plain = new NoteExit();
		NoteExit barking = new NoteExit();
		barking.barks(1, 0);
		double before = 0;
		double after = 0;
		for (int i = 0; i < RATE; i++) {
			float in = (float) Math.sin(2 * Math.PI * 120 * i / RATE) * 0.3f;
			float was = plain.next(in, 0, 0, false);
			float is = barking.next(in, 0, 0, false);
			assertTrue(Math.abs(is) <= 1);
			before += was * was;
			after += is * is;
		}
		assertTrue(Math.sqrt(after / before) > 1.1, "most of a decibel and more: " + Math.sqrt(after / before));
	}

	@Test
	void aWholeStraightPipedNoteStaysInRangeAcrossItsSpeeds() {
		for (float rpm : new float[] {60, 256, 1200, 6000}) {
			EngineNoteSynth synth = new EngineNoteSynth(7);
			synth.set(new Params(rpm, new float[] {0, 90, 180, 270, 360, 450, 540, 630}, 1, 1, 1, 0.5f, 0.5f, 0, pipes(1, 1)));
			for (int i = 0; i < 3 * RATE; i++) {
				float out = synth.next();
				assertTrue(Float.isFinite(out) && Math.abs(out) <= 1, "at " + rpm + ": " + out);
			}
		}
	}
}
