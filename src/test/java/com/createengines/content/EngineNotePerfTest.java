package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.createengines.content.EngineNoteSynth.Params;

/**
 * The engine note is rendered on the sound engine's thread for every engine in earshot, 32000 samples a second each, so
 * its cost per sample is multiplied by the number of voices. The measured numbers are printed on every run; the budget is
 * set well above them so a busy build agent does not trip it, but below what a reintroduced per-sample allocation or
 * transcendental pile-up costs. The checksum line lets a before and after run show whether a change moved the sound.
 */
class EngineNotePerfTest {

	/** Nanoseconds a sample may take, one voice, any scenario. A real-time voice has 31250 ns a sample available. */
	private static final double MAX_NS_PER_SAMPLE = 600;

	private static float[] even(int cylinders) {
		float[] angles = new float[cylinders];
		for (int i = 0; i < cylinders; i++)
			angles[i] = i * 720f / cylinders;
		return angles;
	}

	private static final int BLOCK = 2205;
	/** Blocks in one timed round, and how many rounds each case gets. */
	private static final int BLOCKS = 20;
	private static final int ROUNDS = 60;

	/**
	 * Renders every scenario before any is timed, so the compiler has finished with the synth and every path through it. Without
	 * this the first scenarios were timed while it was still being compiled: on a shared build agent one cylinder, timed first,
	 * cost twice what sixteen did, and went over the budget on some runs.
	 */
	private static void warmUp(Object[][] scenarios) {
		short[] out = new short[BLOCK];
		for (int pass = 0; pass < 3; pass++)
			for (Object[] scenario : scenarios) {
				EngineNoteSynth synth = new EngineNoteSynth(7);
				synth.set((Params) scenario[1]);
				for (int i = 0; i < 100; i++)
					synth.render(out, 0, BLOCK);
			}
	}

	/** One case being timed: its own voice, the cheapest round so far, and the checksum of its first round's samples. */
	private static final class Timed {
		final String name;
		final EngineNoteSynth synth = new EngineNoteSynth(7);
		final short[] out = new short[BLOCK];
		double best = Double.MAX_VALUE;
		long checksum;

		Timed(String name, Params params) {
			this.name = name;
			synth.set(params);
			for (int i = 0; i < 40; i++)
				synth.render(out, 0, BLOCK);
		}

		void round(boolean first) {
			long start = System.nanoTime();
			for (int block = 0; block < BLOCKS; block++) {
				synth.render(out, 0, BLOCK);
				if (first)
					for (short s : out)
						checksum = checksum * 31 + s;
			}
			best = Math.min(best, (System.nanoTime() - start) / ((double) BLOCKS * BLOCK));
		}
	}

	/**
	 * Times every case in turn, round after round, and keeps each one's cheapest. Other test JVMs share the machine, and a
	 * busy stretch is longer than one case's rounds back to back: timed that way, every round of a case could land in it,
	 * and on CI one did, at 874 ns where a quiet run took 346. Taking turns spreads each case's rounds over the whole test.
	 */
	private static List<Timed> time(Object[][] scenarios) {
		List<Timed> timed = new ArrayList<>();
		for (Object[] scenario : scenarios)
			timed.add(new Timed((String) scenario[0], (Params) scenario[1]));
		for (int round = 0; round < ROUNDS; round++)
			for (Timed one : timed)
				one.round(round == 0);
		return timed;
	}

	@Test
	void aVoiceStaysUnderItsBudget() {
		Object[][] scenarios = {
			{ "1 cyl @ 90 rpm", new Params(90, even(1), 1, 0.5f, 1) },
			{ "4 cyl @ 1500 rpm", new Params(1500, even(4), 1, 0.6f, 1) },
			{ "8 cyl @ 3000 rpm", new Params(3000, even(8), 0.9f, 0.8f, 1, 0.7f, 0.8f) },
			{ "16 cyl @ 8000 rpm", new Params(8000, even(16), 1, 1, 1) },
			{ "idle coast @ 400 rpm", new Params(400, even(6), 1, 0, 0.25f) },
			// Every layer the build can switch on: four outlets, a diesel's knock, a rough crude engine
			{ "16 cyl full voice @ 3000 rpm", new Params(3000, even(16), 1, 0.3f, 1, 0, 0.8f, 0.5f,
				new EngineNoteSynth.Voice(new int[] {0, 1, 2, 3, 0, 1, 2, 3, 0, 1, 2, 3, 0, 1, 2, 3}, new float[] {0.2f, 0.4f, 0.6f, 0.8f},
					EngineNoteSynth.Ignition.COMPRESSION, 0)) },
		};
		warmUp(scenarios);
		List<Timed> timed = time(scenarios);
		for (Timed one : timed)
			System.out.printf("PERF note %s: %.1f ns/sample (budget %.0f) checksum %x%n", one.name, one.best, MAX_NS_PER_SAMPLE,
				one.checksum);
		for (Timed one : timed)
			assertTrue(one.best < MAX_NS_PER_SAMPLE, one.name + " takes " + one.best + " ns a sample");
	}
}
