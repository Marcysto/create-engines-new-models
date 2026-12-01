package com.createengines.content;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.content.EngineNoteSynth.Voice;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A firing heard by itself slams: its bark is far louder than its low end alone would make it; crowded ones are as before. */
class NoteSlamTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	@Test
	void firingsFarApartSlamAndCrowdedOnesAreAsTheyWere() {
		NoteSlam slam = new NoteSlam();
		for (float rate : new float[] {NoteSlam.GONE_FROM, 40, 500}) {
			slam.pace(rate);
			slam.strike(1);
			assertEquals(1, slam.thump(1), "thump at " + rate);
			for (int i = 0; i < 500; i++) {
				float in = (float) Math.sin(i * 0.07);
				assertEquals(in, slam.next(in, 1), "at " + rate + " firings a second");
			}
		}
		slam.pace(NoteSlam.WHOLE_TO);
		assertEquals(1 - NoteSlam.THUMP_LOST, slam.thump(1), 1e-6);
	}

	@Test
	void theBarkIsLiftedAndTheLowEndUnderItIsNot() {
		assertTrue(gain(320) > 1.5 * gain(60), "the bark at 320 Hz: " + gain(320) + " against " + gain(60));
		assertTrue(gain(60) < 1.1, "the low end at 60 Hz: " + gain(60));
		// Cracks higher up are not driven further into the clip
		assertTrue(gain(4000) < 1, "a crack at 4 kHz: " + gain(4000));
	}

	@Test
	void aMufflerTakesItAway() {
		NoteSlam slam = new NoteSlam();
		slam.pace(1);
		slam.strike(1);
		assertEquals(1, slam.thump(0));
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

	@Test
	void aSlowSingleFiresWithMostOfABarkAboveItsBoom() {
		for (Ignition ignition : Ignition.values()) {
			EngineNoteSynth synth = new EngineNoteSynth(7);
			synth.set(new Params(96, new float[] {0}, 1, 0.5f, 1, 0.5f, 0.5f, 0,
				new Voice(new int[1], new float[] {0.6f}, ignition, 1)));
			float[] out = new float[6 * RATE];
			for (int i = 0; i < out.length; i++) {
				out[i] = synth.next();
				assertTrue(Math.abs(out[i]) <= 1);
			}
			double share = barkShare(out);
			assertTrue(share > 0.3, ignition + ": the share above 200 Hz as each firing lands: " + share);
		}
	}

	/** The share of the power above about 200 Hz in the 20 ms from where each firing first gets loud. */
	private static double barkShare(float[] out) {
		float peak = 0;
		for (float sample : out)
			peak = Math.max(peak, Math.abs(sample));
		double pole = 1 - Math.exp(-2 * Math.PI * 200 / RATE);
		double low = 0;
		double all = 0;
		double above = 0;
		int left = 0;
		int quiet = 0;
		for (float sample : out) {
			low += pole * (sample - low);
			if (left == 0 && quiet == 0 && Math.abs(sample) > 0.35f * peak) {
				left = RATE / 50;
				quiet = RATE / 5;
			}
			if (left > 0) {
				left--;
				all += sample * sample;
				above += (sample - low) * (sample - low);
			}
			if (quiet > 0)
				quiet--;
		}
		return above / all;
	}

	private static double gain(double hz) {
		NoteSlam slam = new NoteSlam();
		slam.pace(1);
		double in = 0;
		double out = 0;
		for (int i = 0; i < RATE / 100; i++) {
			// Struck again every sample, so the slam is held open while it is measured
			slam.strike(1);
			float sample = (float) (0.1 * Math.sin(2 * Math.PI * hz * i / RATE));
			float got = slam.next(sample, 1);
			if (i > RATE / 400) {
				in += sample * sample;
				out += got * got;
			}
		}
		return Math.sqrt(out / in);
	}
}
