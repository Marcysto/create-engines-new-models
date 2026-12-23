package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.content.EngineNoteSynth.Voice;

/**
 * A diesel clatters without crackling, and a long exhaust run takes the edge off its knock and off a spark engine's crack
 * (the author found a supercharged diesel V6 with long manifolds too bright below its top speed, 2026-12-23).
 */
class NoteRapsTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	/** The power from 1.5 to 4 kHz beside all of it, in dB, of a six working at under half load. */
	private static double top(Ignition ignition, float rpm, float run) {
		float[] angles = {0, 120, 240, 360, 480, 600};
		Voice voice = new Voice(new int[6], new float[] {run}, ignition, 1f);
		EngineNoteSynth synth = new EngineNoteSynth(7);
		synth.setTopRpm(3072);
		synth.set(new Params(rpm, angles, 1, 0.45f, 1, EngineNoteVoicing.size(6), 0.73f, 0, voice));
		for (int i = 0; i < 2 * RATE; i++)
			synth.next();
		double[] real = new double[1 << 16];
		double[] imaginary = new double[real.length];
		for (int i = 0; i < real.length; i++)
			real[i] = synth.next() * (0.5 - 0.5 * Math.cos(2 * Math.PI * i / real.length));
		BoostSoundsTest.transform(real, imaginary);
		double in = 0;
		double all = 0;
		for (int k = 1; k < real.length / 2; k++) {
			double hz = k * (double) RATE / real.length;
			double power = real[k] * real[k] + imaginary[k] * imaginary[k];
			if (hz > 30)
				all += power;
			if (hz >= 1500 && hz < 4000)
				in += power;
		}
		return 10 * Math.log10(in / all);
	}

	@Test
	void aLongPipedDieselDoesNotCrackleBelowItsTopSpeed() {
		for (float rpm : new float[] {600, 1166}) {
			double diesel = top(Ignition.COMPRESSION, rpm, 0.8f);
			assertTrue(diesel < -11, "At " + rpm + " RPM its top is at " + diesel + " dB");
		}
	}

	@Test
	void itStillClatters() {
		double diesel = top(Ignition.COMPRESSION, 600, 0.8f);
		double spark = top(Ignition.SPARK, 600, 0.8f);
		assertTrue(diesel > spark + 3, "Its top is at " + diesel + " dB, a spark engine's at " + spark);
	}

	@Test
	void aLongRunTakesTheEdgeOff() {
		double middling = top(Ignition.COMPRESSION, 600, 0.5f);
		double run = top(Ignition.COMPRESSION, 600, 1);
		assertTrue(run < middling - 2, run + " dB down a long run, " + middling + " down a middling one");
	}
}
