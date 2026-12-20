package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.createengines.content.EngineNoteSynth.Params;
import org.junit.jupiter.api.Test;

/** An engine on the throttle sounds harder than the same engine idling, at every speed the game runs. */
class ThrottleAggressionTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;
	private static final float IDLE = 0.1f;
	private static final float FULL = 1f;

	private static float[] angles(int cylinders) {
		float[] a = new float[cylinders];
		for (int i = 0; i < cylinders; i++)
			a[i] = i * 720f / cylinders;
		return a;
	}

	/** Level and the level of what is above the fundamental (a first difference), in dB, and the peak. */
	private static double[] measure(int cylinders, float rpm, float load) {
		EngineNoteSynth synth = new EngineNoteSynth(7);
		float sharpness = 0.15f + 0.55f * Math.min(load, 1f);
		synth.set(new Params(rpm, angles(cylinders), 1, load, 1, 0.5f, sharpness));
		for (int i = 0; i < 2 * RATE; i++)
			synth.next();
		int n = 4 * RATE;
		double sum = 0, high = 0, peak = 0, previous = 0;
		for (int i = 0; i < n; i++) {
			float x = synth.next();
			sum += x * x;
			peak = Math.max(peak, Math.abs(x));
			double d = x - previous;
			high += d * d;
			previous = x;
		}
		return new double[] {10 * Math.log10(sum / n + 1e-12), 10 * Math.log10(high / n + 1e-12), peak};
	}

	@Test
	void throttleIsLouderAndBrighterThanIdleAtEverySpeed() {
		for (int cylinders : new int[] {1, 4, 8}) {
			for (float rpm : new float[] {32, 64, 128, 256}) {
				if (cylinders == 1 && rpm == 32)
					continue;
				double[] idle = measure(cylinders, rpm, IDLE);
				double[] full = measure(cylinders, rpm, FULL);
				String at = cylinders + " cylinders at " + rpm + " RPM";
				assertTrue(full[0] - idle[0] >= 5, "Throttle is not louder than idle at " + at + ": " + (full[0] - idle[0]) + " dB");
				assertTrue(full[1] - idle[1] >= 12, "Throttle is not brighter than idle at " + at + ": " + (full[1] - idle[1]) + " dB");
				assertTrue(full[2] < 0.95, "Throttle runs into the clip at " + at + ": " + full[2]);
			}
		}
	}

	@Test
	void theGainRisesWithLoadAndLeavesACoastingEngineAlone() {
		float last = 0;
		for (float load = 0; load <= 1.3f; load += 0.05f) {
			float gain = NoteThrottle.gain(load, 1);
			assertTrue(gain >= last - 1e-6f, "The gain falls as the load rises, at " + load);
			last = gain;
		}
		assertEquals(NoteThrottle.IDLE, NoteThrottle.gain(0, 1), 1e-6);
		assertEquals(1f, NoteThrottle.gain(0, 0), 1e-6, "A note with nothing burning is not scaled");
		assertEquals(1f, NoteThrottle.gain(0, 0.22f), 1e-6, "A coasting engine, braking or not, is left as it was");
		assertEquals(1f, NoteThrottle.gain(0, 0.3f), 1e-6, "A cranking engine is left as it was");
		assertTrue(NoteThrottle.gain(0, 0.85f) < 1f, "An overloaded engine is a working one");
		assertEquals(1f, NoteThrottle.gain(1, 1), 1e-6, "Full load is as loud as it was");
		assertTrue(NoteThrottle.gain(1.3f, 1) <= 1f, "Nothing is turned up past what it was");
	}
}
