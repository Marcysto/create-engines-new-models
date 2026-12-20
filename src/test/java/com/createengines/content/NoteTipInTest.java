package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.createengines.content.EngineNoteSynth.Params;
import org.junit.jupiter.api.Test;

/** Stabbing the throttle barks for a moment; holding it or lifting it does not. */
class NoteTipInTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	private static Params at(float load) {
		float[] angles = {0, 180, 360, 540};
		return new Params(128, angles, 1, load, 1, 0.5f, 0.15f + 0.55f * Math.min(load, 1f));
	}

	private static double rms(EngineNoteSynth synth, double seconds, double[] peak) {
		int n = (int) (seconds * RATE);
		double sum = 0;
		for (int i = 0; i < n; i++) {
			float x = synth.next();
			sum += x * x;
			peak[0] = Math.max(peak[0], Math.abs(x));
		}
		return Math.sqrt(sum / n);
	}

	private static EngineNoteSynth settled(float load) {
		EngineNoteSynth synth = new EngineNoteSynth(7);
		synth.set(at(load));
		rms(synth, 2, new double[1]);
		return synth;
	}

	@Test
	void aStabbedThrottleBarksOverTheLevelItSettlesAt() {
		EngineNoteSynth held = settled(1f);
		double steady = rms(held, 1, new double[1]);
		EngineNoteSynth stabbed = settled(0.1f);
		stabbed.set(at(1f));
		double[] peak = new double[1];
		double barking = rms(stabbed, 0.3, peak);
		assertTrue(barking > steady * 1.08, "A stab should bark over full load: " + barking + " against " + steady);
		assertTrue(peak[0] < 1.25, "The bark stays near full scale: " + peak[0]);
		rms(stabbed, 2, new double[1]);
		double after = rms(stabbed, 1, new double[1]);
		assertEquals(steady, after, steady * 0.15, "The bark dies away to the steady level");
	}

	@Test
	void liftingOffDoesNotBark() {
		EngineNoteSynth lifted = settled(1f);
		lifted.set(at(0.1f));
		double dropping = rms(lifted, 0.3, new double[1]);
		double steady = rms(settled(1f), 1, new double[1]);
		assertTrue(dropping < steady, "Lifting off does not turn the note up: " + dropping + " against " + steady);
	}

	@Test
	void aHeldLoadIsNotChanged() {
		NoteTipIn tip = new NoteTipIn();
		for (int i = 0; i < RATE; i++)
			assertEquals(0.7f, tip.next(0.5f, 0.7f), 1e-6);
		assertEquals(0f, tip.bark(), 1e-6);
	}

	@Test
	void theBarkNeverPassesTheCeiling() {
		NoteTipIn tip = new NoteTipIn();
		float load = 0;
		for (int i = 0; i < RATE / 4; i++) {
			load += 0.01f;
			assertTrue(tip.next(load, 1f) <= NoteTipIn.CEILING + 1e-6f);
		}
		assertTrue(tip.next(load, 1f) > 1f, "A fast rise barks");
		// An engine already above the ceiling is not pulled down by it
		assertEquals(1.3f, tip.next(load, 1.3f), 1e-6);
	}

	@Test
	void aSnappedShutThrottleDipsThenRecovers() {
		NoteTipIn tip = new NoteTipIn();
		float load = 1f;
		for (int i = 0; i < RATE / 10; i++)
			tip.next(load, 0.8f);
		float lowest = 1f;
		for (int i = 0; i < RATE / 10; i++) {
			load = Math.max(0.1f, load - 0.9f / (RATE / 10f));
			lowest = Math.min(lowest, tip.next(load, 0.8f));
		}
		assertTrue(lowest < 0.8f * 0.85f, "A lift-off dips the level: " + lowest);
		assertEquals(0f, tip.bark(), 1e-6);
		float after = 0;
		for (int i = 0; i < 2 * RATE; i++)
			after = tip.next(load, 0.8f);
		assertEquals(0.8f, after, 1e-3);
	}
}
