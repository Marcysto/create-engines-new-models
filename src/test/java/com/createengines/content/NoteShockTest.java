package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

/** Waves that lean as they leave an exhaust ({@link NoteShock}): brighter for it, no louder, and safe whatever goes in. */
class NoteShockTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	/** A second of a pure tone through a wave leaned this far, once it has settled. */
	private static float[] lean(float share, double hz, float height) {
		NoteShock shock = new NoteShock();
		shock.lean(share);
		float[] out = new float[RATE];
		for (int i = -RATE; i < RATE; i++) {
			float sample = shock.next(height * (float) Math.sin(2 * Math.PI * hz * i / RATE));
			if (i >= 0)
				out[i] = sample;
		}
		return out;
	}

	private static double rms(float[] samples) {
		double sum = 0;
		for (float sample : samples)
			sum += sample * sample;
		return Math.sqrt(sum / samples.length);
	}

	/** The strength of one frequency in a second of sound. */
	private static double at(float[] samples, double hz) {
		double re = 0;
		double im = 0;
		for (int i = 0; i < samples.length; i++) {
			re += samples[i] * Math.cos(2 * Math.PI * hz * i / RATE);
			im += samples[i] * Math.sin(2 * Math.PI * hz * i / RATE);
		}
		return 2 * Math.hypot(re, im) / samples.length;
	}

	@Test
	void aWaveThatDoesNotLeanLeavesAsItCame() {
		float[] out = lean(0, 200, 1);
		assertEquals(1, at(out, 200), 0.01);
		assertTrue(at(out, 400) < 0.001 && at(out, 600) < 0.001);
	}

	@Test
	void theHarderItIsBlownTheMoreHarmonicsAPureToneGrows() {
		double before = 0.001;
		for (float share : new float[] {0.3f, 0.6f, 1}) {
			float[] out = lean(share, 100, 1);
			double harmonics = 0;
			for (int h = 2; h <= 20; h++)
				harmonics += Math.pow(at(out, 100 * h), 2);
			assertTrue(harmonics > before * 1.5, "leaned " + share + ": " + harmonics + " after " + before);
			before = harmonics;
		}
		assertTrue(before > 0.05, "blown hardest: " + before);
	}

	@Test
	void theEdgeIsInStepWithTheWaveAndNotAHiss() {
		float[] out = lean(1, 200, 1);
		double harmonics = 0;
		for (int h = 1; h <= 79; h++)
			harmonics += Math.pow(at(out, 200 * h), 2) / 2;
		assertEquals(1, harmonics / Math.pow(rms(out), 2), 0.02, "the share of the sound in the wave's own harmonics");
	}

	/** An offset that came and went with the load would be a thud under every stab of the throttle. */
	@Test
	void aLeaningWaveIsNotPushedOffCentre() {
		for (double hz : new double[] {80, 200, 400, 700}) {
			double sum = 0;
			float[] out = lean(1, hz, 1);
			for (float sample : out)
				sum += sample;
			assertEquals(0, sum / out.length, 0.01, hz + " Hz");
		}
	}

	@Test
	void aQuietEngineLeansAsFarAsALoudOneAndNeitherGetsLouder() {
		for (float height : new float[] {0.001f, 1, 300}) {
			float[] out = lean(1, 150, height);
			float peak = 0;
			for (float sample : out)
				peak = Math.max(peak, Math.abs(sample));
			assertTrue(peak <= height * 1.5f, "a wave " + height + " high left " + peak + " high");
			assertEquals(at(lean(1, 150, 1), 300), at(out, 300) / height, 0.01);
		}
	}

	@Test
	void whateverGoesInNothingWildComesOut() {
		NoteShock shock = new NoteShock();
		Random random = new Random(3);
		for (int i = 0; i < 20 * RATE; i++) {
			if (i % 997 == 0)
				shock.lean(random.nextFloat() * 3 - 1);
			float height = i % (2 * RATE) < RATE ? 1 : 0;
			float in = height * (random.nextInt(50) == 0 ? 40 : 1) * (random.nextFloat() * 2 - 1);
			float out = shock.next(in);
			assertTrue(Math.abs(out) <= 80, "at " + i + ": " + out);
		}
	}

	/** A wave dying away for ever, or one far too small to hear, must not leave a division by next to nothing behind. */
	@Test
	void aWaveTooSmallToHearDoesNotSpoilTheNext() {
		NoteShock shock = new NoteShock();
		shock.lean(1);
		for (int i = 0; i < 4 * RATE; i++)
			assertTrue(Float.isFinite(shock.next((i & 1) == 0 ? Float.MIN_VALUE : -1e-42f)), "at " + i);
		float peak = 0;
		for (int i = 0; i < RATE; i++)
			peak = Math.max(peak, Math.abs(shock.next((float) Math.sin(2 * Math.PI * 200 * i / RATE))));
		assertTrue(peak > 0.8f && peak < 1.5f, "the next wave leaves " + peak + " high");
	}

	@Test
	void aBadNumberDoesNotOutliveAClear() {
		for (float bad : new float[] {Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY}) {
			NoteShock shock = new NoteShock();
			shock.lean(1);
			shock.next(bad);
			for (int i = 0; i < 1000; i++)
				shock.next(1);
			shock.clear();
			for (int i = 0; i < 1000; i++)
				assertTrue(Float.isFinite(shock.next(0.5f)), "after " + bad);
		}
	}
}
