package com.createengines.content;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.content.EngineNoteSynth.Voice;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A firing heard by itself slams, growling and weighty without clipping; where firings make a tone they are as before. */
class NoteSlamTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	@Test
	void anEngineFiringFastIsAsItWas() {
		NoteSlam slam = new NoteSlam();
		for (float rate : new float[] {NoteSlam.GONE_FROM, 100, 500}) {
			slam.pace(rate);
			slam.strike(1);
			assertEquals(1, slam.thump(1), "thump at " + rate);
			assertEquals(0, slam.held(1), "held thump at " + rate);
			assertEquals(1, slam.between(1), "between firings at " + rate);
			for (int i = 0; i < 500; i++) {
				float in = (float) Math.sin(i * 0.07);
				assertEquals(in, slam.next(in, 1), "at " + rate + " firings a second");
			}
		}
	}

	@Test
	void theThumpHoldsItsPitchUntilFiringsMakeATone() {
		NoteSlam slam = new NoteSlam();
		slam.pace(2);
		assertEquals(1, slam.held(1));
		assertEquals(1, slam.thump(1), "all of it, while heard one by one");
		assertTrue(slam.between(1) < 1 && slam.between(1) > 0.8, "a little less between firings: " + slam.between(1));
		slam.pace(NoteSlam.TONE_AT);
		assertEquals(0, slam.held(1));
		assertTrue(slam.thump(1) < 1, "thinned where the drive carries into the tone: " + slam.thump(1));
	}

	@Test
	void aHitHasMoreLowEndWhileHeardByItself() {
		double apart = gain(2, 60, 0.2f);
		double tone = gain(NoteSlam.TONE_AT, 60, 0.2f);
		assertTrue(apart > 1.15 * tone, "at 60 Hz, " + apart + " against " + tone);
	}

	@Test
	void aLoudHitIsBentRoundNotLetThrough() {
		double quiet = gain(2, 700, 0.2f);
		double loud = gain(2, 700, 3);
		assertTrue(loud < 0.7 * quiet, "a loud one gains less: " + loud + " against " + quiet);
	}

	@Test
	void theHitIsShorterWhereFiringsCloseUp() {
		assertTrue(left(20) < 0.5 * left(1), "left after 30 ms at 20 firings a second: " + left(20) + " against " + left(1));
	}

	@Test
	void aMufflerTakesItAway() {
		NoteSlam slam = new NoteSlam();
		slam.pace(1);
		slam.strike(1);
		assertEquals(1, slam.thump(0));
		assertEquals(0, slam.held(0));
		assertEquals(1, slam.between(0));
		for (int i = 0; i < 500; i++) {
			float in = (float) Math.sin(i * 0.07);
			assertEquals(in, slam.next(in, 0));
		}
	}

	@Test
	void itDiesAwayAfterItsFiring() {
		NoteSlam slam = new NoteSlam();
		slam.pace(1);
		slam.strike(1);
		for (int i = 0; i < RATE; i++)
			slam.next(0.1f, 1);
		assertEquals(0.1f, slam.next(0.1f, 1), 1e-5);
		slam.strike(1);
		slam.clear();
		assertEquals(0.1f, slam.next(0.1f, 1));
	}

	/** The author heard a harder drive as limited: a single stays out of the soft clip's squashed range at any speed. */
	@Test
	void aSingleHardlyReachesTheClip() {
		for (Ignition ignition : Ignition.values()) {
			for (float rpm : new float[] {96, 256, 1024, 2048}) {
				EngineNoteSynth synth = new EngineNoteSynth(7);
				synth.setTopRpm(2048);
				synth.set(new Params(rpm, new float[] {0}, 1, 0.75f, 1, 0.5f, 0.5f, 0.1f,
					new Voice(new int[1], new float[] {0.6f}, ignition, 1)));
				for (int i = 0; i < RATE; i++)
					synth.next();
				int squashed = 0;
				for (int i = 0; i < 4 * RATE; i++)
					if (Math.abs(synth.next()) > 0.76f)
						squashed++;
				double share = squashed / (4.0 * RATE);
				assertTrue(share < 0.005, ignition + " at " + rpm + " RPM, share squashed: " + share);
			}
		}
	}

	/** How much of what a hit does to a steady input is left 30 ms after it, beside the most it did. */
	private static double left(float firingsASecond) {
		NoteSlam slam = new NoteSlam();
		slam.pace(firingsASecond);
		slam.strike(1);
		double most = 0;
		double now = 0;
		for (int i = 0; i < RATE * 3 / 100; i++) {
			now = Math.abs(slam.next(0.5f, 1) - 0.5f);
			most = Math.max(most, now);
		}
		return now / most;
	}

	private static double gain(float firingsASecond, double hz, float amplitude) {
		NoteSlam slam = new NoteSlam();
		slam.pace(firingsASecond);
		double in = 0;
		double out = 0;
		for (int i = 0; i < RATE / 10; i++) {
			// Struck again every sample, so the hit is held open while it is measured
			slam.strike(1);
			float sample = (float) (amplitude * Math.sin(2 * Math.PI * hz * i / RATE));
			float got = slam.next(sample, 1);
			if (i > RATE / 20) {
				in += sample * sample;
				out += got * got;
			}
		}
		return Math.sqrt(out / in);
	}
}
