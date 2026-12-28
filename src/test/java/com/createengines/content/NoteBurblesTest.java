package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.content.EngineNoteSynth.Voice;

/** The pops of the overrun: earned by a real pull, ragged, soon over, and only from an engine that would make them. */
class NoteBurblesTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;
	private static final float STEP = 0.001f;

	private static void hold(NoteBurbles burbles, float seconds, float load, float speed) {
		for (float t = 0; t < seconds; t += STEP)
			burbles.follow(STEP, load, speed, true);
	}

	/** When each pop goes off, and how hard, in seconds since the throttle shut, with a cylinder firing every 5 ms. */
	private static List<float[]> lift(NoteBurbles burbles, float seconds) {
		List<float[]> pops = new ArrayList<>();
		for (int i = 0; i * STEP < seconds; i++) {
			burbles.follow(STEP, 0, 0.8f, true);
			if (i % 5 != 0)
				continue;
			float hard = burbles.fired();
			if (hard > 0)
				pops.add(new float[] {i * STEP, hard});
		}
		return pops;
	}

	@Test
	void aLiftAfterARealPullBurblesRaggedlyAndIsSoonOver() {
		for (int seed = 1; seed <= 20; seed++) {
			NoteBurbles burbles = new NoteBurbles(seed);
			hold(burbles, 1.5f, 1, 0.9f);
			List<float[]> pops = lift(burbles, 6);
			assertTrue(pops.size() >= 5 && pops.size() <= 30, "pops: " + pops.size());
			assertTrue(pops.get(pops.size() - 1)[0] < 1.8f, "still popping at " + pops.get(pops.size() - 1)[0]);
			float shortest = 9;
			float longest = 0;
			float softest = 9;
			float hardest = 0;
			for (int i = 0; i < pops.size(); i++) {
				softest = Math.min(softest, pops.get(i)[1]);
				hardest = Math.max(hardest, pops.get(i)[1]);
				if (i > 0) {
					float gap = pops.get(i)[0] - pops.get(i - 1)[0];
					shortest = Math.min(shortest, gap);
					longest = Math.max(longest, gap);
				}
			}
			assertTrue(shortest >= 0.044f && longest > 1.5f * shortest, "gaps from " + shortest + " to " + longest);
			assertTrue(hardest < 0.96f && hardest > 1.4f * softest, "from " + softest + " to " + hardest);
		}
	}

	@Test
	void anEngineThatHuntsOrPottersDoesNotCrackle() {
		NoteBurbles burbles = new NoteBurbles(3);
		// Never hard, never fast, never for long
		hold(burbles, 5, 0.4f, 0.9f);
		assertEquals(0, lift(burbles, 3).size(), "from half throttle");
		hold(burbles, 5, 1, 0.3f);
		assertEquals(0, lift(burbles, 3).size(), "from low revs");
		hold(burbles, 0.3f, 1, 0.9f);
		assertEquals(0, lift(burbles, 3).size(), "from a blip");
		int bursts = 0;
		boolean going = false;
		for (int i = 0; i < 60; i++) {
			hold(burbles, 0.7f, 1, 0.9f);
			hold(burbles, 0.3f, 0, 0.9f);
			if (burbles.going() && !going)
				bursts++;
			going = burbles.going();
		}
		assertTrue(bursts <= 60 / NoteBurbles.REST + 1, "in a minute of hunting it burbles " + bursts + " times");
	}

	@Test
	void theThrottleSweepsItCleanAndADieselHasNone() {
		NoteBurbles burbles = new NoteBurbles(3);
		hold(burbles, 1.5f, 1, 0.9f);
		hold(burbles, 0.1f, 0, 0.9f);
		assertTrue(burbles.going());
		hold(burbles, 0.05f, 1, 0.9f);
		assertFalse(burbles.going());
		NoteBurbles diesel = new NoteBurbles(3);
		for (int i = 0; i < 3000; i++) {
			diesel.follow(STEP, i < 2000 ? 1 : 0, 0.9f, false);
			assertEquals(0, diesel.fired());
		}
	}

	/** The note's own load sags for a second or two after a lift ({@link NoteSwell}): the pops go by the pedal. */
	@Test
	void thePedalLetGoBurblesWhileTheNoteIsStillLoud() {
		NoteBurbles burbles = new NoteBurbles(3);
		burbles.asked(1);
		hold(burbles, 1.5f, 1, 0.9f);
		burbles.asked(0);
		hold(burbles, STEP, 1, 0.9f);
		assertTrue(burbles.going());
		burbles.asked(1);
		hold(burbles, STEP, 0, 0.9f);
		assertFalse(burbles.going(), "and back on it they stop, though the note has yet to swell");
	}

	@Test
	void nonsenseIsNotAPull() {
		NoteBurbles burbles = new NoteBurbles(0);
		for (float bad : new float[] {Float.NaN, Float.NEGATIVE_INFINITY}) {
			hold(burbles, 1.5f, 1, 0.9f);
			burbles.follow(STEP, bad, 0.9f, true);
			assertFalse(burbles.going());
			assertEquals(0, lift(burbles, 1).size());
		}
	}

	private static float[] overrun(Ignition ignition, float muffling, float bangs, float[] peak) {
		float[] angles = {0, 90, 180, 270, 360, 450, 540, 630};
		Voice voice = new Voice(new int[] {0, 1, 0, 0, 1, 1, 1, 0}, new float[] {0.5f, 0.5f}, ignition, 0.7f);
		EngineNoteSynth synth = new EngineNoteSynth(7);
		synth.setTopRpm(256);
		synth.setMuffling(muffling);
		synth.setBangLevel(bangs);
		synth.set(new Params(240, angles, 1, 1, 1, 0.5f, 0.7f, 0.05f, voice));
		for (int i = 0; i < 3 * RATE; i++)
			synth.next();
		synth.set(new Params(200, angles, 1, 0, 1, 0.5f, 0.15f, 0.05f, voice));
		float[] out = new float[4 * RATE];
		for (int i = 0; i < out.length; i++) {
			out[i] = synth.next();
			peak[0] = Math.max(peak[0], Math.abs(out[i]));
		}
		return out;
	}

	private static int differing(float[] one, float[] other, int from, int to) {
		int count = 0;
		for (int i = from; i < to; i++)
			if (one[i] != other[i])
				count++;
		return count;
	}

	@Test
	void theNoteBurblesOnTheOverrunAsLoudAsBangsAreSetAndComesBackAsItWas() {
		float[] peak = new float[1];
		float[] with = overrun(Ignition.SPARK, 0, 1, peak);
		float[] without = overrun(Ignition.SPARK, 0, 0, peak);
		assertTrue(peak[0] < 1, "reaches " + peak[0]);
		assertTrue(differing(with, without, 0, 2 * RATE) > RATE / 10, "nothing burbled");
		assertEquals(0, differing(with, without, 3 * RATE, 4 * RATE), "the note itself is left alone");
		assertEquals(0, differing(overrun(Ignition.SPARK, 1, 1, peak), overrun(Ignition.SPARK, 1, 0, peak), 0, 4 * RATE),
			"a muffler swallows it");
		assertEquals(0, differing(overrun(Ignition.COMPRESSION, 0, 1, peak), overrun(Ignition.COMPRESSION, 0, 0, peak), 0,
			4 * RATE), "a diesel has no fuel left in the pipe");
	}
}
