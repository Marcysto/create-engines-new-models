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
 * <p>
 * The budget is for the machine the figures were taken on. A CI runner that is slower (the 2.8.0 publish run measured every
 * case, including ones that had not changed, 1.7 times what a developer's machine does, and failed at 617 and 603 ns against
 * 600) gets the budget scaled by how much slower it runs a fixed piece of arithmetic of the same kind, timed in the same
 * rounds. The budget is never scaled down, and a slowdown of the code itself still shows, since the arithmetic does not use it.
 */
class EngineNotePerfTest {

	/** Nanoseconds a sample may take, one voice, any scenario. A real-time voice has 31250 ns a sample available. */
	private static final double MAX_NS_PER_SAMPLE = 600;

	/**
	 * What {@link Calibration} costs a sample on the machine the budget was set on (best of its rounds, a quiet developer's
	 * machine). A machine that takes longer gets the budget in proportion.
	 */
	private static final double CALIBRATION_NS = 2.1;

	/**
	 * A fixed piece of the same kind of arithmetic the synth does a sample (a few one-pole filters, a table lookup, a float
	 * multiply-add chain), which uses none of the synth's code, so it measures the machine and not the change under test.
	 */
	private static final class Calibration {
		private static final float[] TABLE = new float[1024];
		static {
			for (int i = 0; i < TABLE.length; i++)
				TABLE[i] = (float) Math.sin(i * 2 * Math.PI / TABLE.length);
		}
		double best = Double.MAX_VALUE;
		private float a, b, c;
		private int phase;
		float sink;

		void round() {
			long start = System.nanoTime();
			int n = BLOCKS * BLOCK;
			for (int i = 0; i < n; i++) {
				phase = phase + 37 & 1023;
				float x = TABLE[phase] * 0.5f + (i & 255) * 0.001f;
				a = 0.93f * a + 0.07f * x;
				b = 0.9f * b + 0.1f * a;
				c = 0.8f * c + 0.2f * (b - a);
				sink += c * 0.001f;
			}
			best = Math.min(best, (System.nanoTime() - start) / (double) n);
		}
	}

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
	 * How many sets of rounds a run may take while a case is over its budget. A busy stretch can outlast one set (on CI one
	 * case stayed 0.6% over through all 60 rounds), and a slowdown of the code is over budget in every set.
	 */
	private static final int SETS = 3;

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
	private static List<Timed> time(Object[][] scenarios, Calibration calibration) {
		List<Timed> timed = new ArrayList<>();
		for (Object[] scenario : scenarios)
			timed.add(new Timed((String) scenario[0], (Params) scenario[1]));
		for (int round = 0; round < ROUNDS * SETS; round++) {
			if (round > 0 && round % ROUNDS == 0 && timed.stream()
				.allMatch(one -> one.best < budget(calibration)))
				break;
			for (Timed one : timed)
				one.round(round == 0);
			calibration.round();
		}
		return timed;
	}

	/** A slower machine than the one the budget was set on gets it in proportion; a faster one is held to it as it stands. */
	private static double budget(Calibration calibration) {
		return MAX_NS_PER_SAMPLE * Math.max(1, calibration.best / CALIBRATION_NS);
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
		Calibration calibration = new Calibration();
		List<Timed> timed = time(scenarios, calibration);
		double budget = budget(calibration);
		System.out.printf("PERF calibration: %.2f ns/sample (set on %.2f), so the budget is %.0f%n", calibration.best, CALIBRATION_NS,
			budget);
		for (Timed one : timed)
			System.out.printf("PERF note %s: %.1f ns/sample (budget %.0f) checksum %x%n", one.name, one.best, budget,
				one.checksum);
		for (Timed one : timed)
			assertTrue(one.best < budget, one.name + " takes " + one.best + " ns a sample, over the budget of " + budget);
	}
}
