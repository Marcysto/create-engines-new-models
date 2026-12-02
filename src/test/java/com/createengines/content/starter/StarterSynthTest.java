package com.createengines.content.starter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

/**
 * The streamed starter: its strokes come at the engine's own rate and are plainly heard in the level, it glides
 * through a speed reported in steps without clicking, stays bounded, and winds down to silence after letting go.
 * Writes previews to build/starter-preview to listen to.
 */
class StarterSynthTest {

	private static final int SR = StarterSynth.SAMPLE_RATE;
	/** One game tick of samples, the size the stream is read in. */
	private static final int TICK = SR / 20;

	/** Cranks for {@code seconds}, setting it every tick as the game does. */
	private static short[] crank(StarterSynth synth, float rpm, int cylinders, boolean diesel, float seconds) {
		int ticks = Math.round(seconds * 20);
		short[] out = new short[ticks * TICK];
		short[] part = new short[TICK];
		for (int t = 0; t < ticks; t++) {
			synth.set(rpm, cylinders, diesel, true, 0.9f);
			synth.render(part, 0, TICK);
			System.arraycopy(part, 0, out, t * TICK, TICK);
		}
		return out;
	}

	/** Loudness in 5 ms windows. */
	private static double[] envelope(short[] x, int from) {
		int w = SR / 200;
		double[] env = new double[(x.length - from) / w];
		for (int i = 0; i < env.length; i++) {
			double sum = 0;
			for (int j = 0; j < w; j++) {
				double v = x[from + i * w + j];
				sum += v * v;
			}
			env[i] = Math.sqrt(sum / w);
		}
		return env;
	}

	/** How strongly the loudness swings at {@code hz}, against its mean: 0 for none. */
	private static double swingAt(double[] env, double hz) {
		double mean = 0;
		for (double e : env)
			mean += e;
		mean /= env.length;
		double re = 0, im = 0;
		for (int i = 0; i < env.length; i++) {
			double angle = 2 * Math.PI * hz * i / 200.0;
			re += (env[i] - mean) * Math.cos(angle);
			im += (env[i] - mean) * Math.sin(angle);
		}
		return 2 * Math.hypot(re, im) / env.length / mean;
	}

	private static int peak(short[] x, int from, int to) {
		int peak = 0;
		for (int i = from; i < to; i++)
			peak = Math.max(peak, Math.abs(x[i]));
		return peak;
	}

	@Test
	void strokesComeAtTheEnginesOwnRate() {
		// Once spun up, a V8 cranked at 150 rpm compresses ten times a second, a four five, a diesel or not: the crank
		// slows into each stroke but keeps the starter's speed on average
		for (boolean diesel : new boolean[] { true, false })
			for (int cylinders : new int[] { 8, 4 }) {
				StarterSynth synth = new StarterSynth(1);
				crank(synth, 150, cylinders, diesel, 1);
				double before = synth.strokes();
				crank(synth, 150, cylinders, diesel, 2);
				double rate = (synth.strokes() - before) / 2;
				assertEquals(cylinders * 150 / 120.0, rate, 0.02 * cylinders * 150 / 120.0,
					cylinders + " cylinders at 150 rpm, diesel " + diesel);
			}
	}

	@Test
	void itRunsAtTheNotesSampleRate() {
		assertEquals(com.createengines.content.EngineNoteSynth.SAMPLE_RATE, StarterSynth.SAMPLE_RATE);
	}

	@Test
	void eachStrokeIsPlainlyHeardInTheLevel() {
		// The engines the author tried: a diesel V8 on a button, a diesel V6 on a hand crank
		float[][] engines = { { 150, 8 }, { 64, 6 }, { 200, 4 } };
		for (float[] engine : engines) {
			short[] x = crank(new StarterSynth(7), engine[0], (int) engine[1], true, 3);
			double[] env = envelope(x, SR);
			double rate = engine[0] / 60 * engine[1] / 2;
			double at = swingAt(env, rate);
			double off = swingAt(env, rate * 1.37);
			assertTrue(at > 0.35, engine[1] + " cylinders at " + engine[0] + " rpm: loudness swings only " + at + " with each stroke");
			assertTrue(at > 3 * off, "the swing is at the stroke rate (" + at + "), not elsewhere (" + off + ")");
		}
	}

	@Test
	void aSpeedReportedInStepsGlidesWithoutAClick() {
		StarterSynth steady = new StarterSynth(3);
		StarterSynth stepped = new StarterSynth(3);
		short[] a = crank(steady, 120, 6, true, 1);
		short[] part = new short[TICK];
		int worstSteady = maxStep(a, SR / 2, a.length);
		int worstStepped = 0;
		crank(stepped, 120, 6, true, 0.5f);
		for (int t = 0; t < 20; t++) {
			// Jumping between two speeds every tick, as a jittery report would
			stepped.set(t % 2 == 0 ? 60 : 220, 6, true, true, 0.9f);
			stepped.render(part, 0, TICK);
			worstStepped = Math.max(worstStepped, maxStep(part, 0, TICK));
		}
		assertTrue(worstStepped < worstSteady * 1.6 + 500, "stepping the speed jumps " + worstStepped + " against " + worstSteady + " steady");
	}

	private static int maxStep(short[] x, int from, int to) {
		int worst = 0;
		for (int i = Math.max(1, from); i < to; i++)
			worst = Math.max(worst, Math.abs(x[i] - x[i - 1]));
		return worst;
	}

	@Test
	void itIsBoundedAndStartsFromNothing() {
		short[] x = crank(new StarterSynth(5), 150, 8, true, 2);
		assertTrue(peak(x, 0, 16) < 300, "fades in: " + peak(x, 0, 16));
		int loudest = peak(x, 0, x.length);
		assertTrue(loudest > 6000, "something to hear: " + loudest);
		assertTrue(loudest < Short.MAX_VALUE * 0.92, "never at full scale: " + loudest);
	}

	@Test
	void itWindsDownToSilenceAfterLettingGo() {
		StarterSynth synth = new StarterSynth(9);
		crank(synth, 150, 8, true, 1);
		short[] part = new short[TICK];
		short[] tail = new short[TICK * 30];
		for (int t = 0; t < 30; t++) {
			synth.set(150, 8, true, false, 0.9f);
			synth.render(part, 0, TICK);
			System.arraycopy(part, 0, tail, t * TICK, TICK);
		}
		assertTrue(peak(tail, 0, TICK * 4) > 1000, "the wind-down is heard");
		assertTrue(peak(tail, tail.length - TICK, tail.length) < 200, "and ends near silence: " + peak(tail, tail.length - TICK, tail.length));
	}

	@Test
	void garbageInIsSilenceOrSense() {
		StarterSynth synth = new StarterSynth(11);
		synth.set(Float.NaN, -3, true, true, Float.POSITIVE_INFINITY);
		short[] part = new short[TICK];
		synth.render(part, 0, TICK);
		assertEquals(0, peak(part, 0, TICK) > Short.MAX_VALUE * 0.92 ? 1 : 0);
	}

	@Test
	void writePreviews() throws IOException {
		Path dir = Path.of("build/starter-preview");
		Files.createDirectories(dir);
		Object[][] takes = { { "diesel_v8_150rpm", 150f, 8, true }, { "diesel_v6_hand_64rpm", 64f, 6, true },
			{ "petrol_i4_200rpm", 200f, 4, false } };
		for (Object[] take : takes) {
			StarterSynth synth = new StarterSynth(13);
			short[] on = crank(synth, (float) take[1], (int) take[2], (boolean) take[3], 3);
			short[] off = new short[TICK * 30];
			short[] part = new short[TICK];
			for (int t = 0; t < 30; t++) {
				synth.set((float) take[1], (int) take[2], (boolean) take[3], false, 0.9f);
				synth.render(part, 0, TICK);
				System.arraycopy(part, 0, off, t * TICK, TICK);
			}
			short[] all = new short[on.length + off.length];
			System.arraycopy(on, 0, all, 0, on.length);
			System.arraycopy(off, 0, all, on.length, off.length);
			writeWav(dir.resolve(take[0] + ".wav"), all);
		}
	}

	private static void writeWav(Path path, short[] x) throws IOException {
		ByteBuffer b = ByteBuffer.allocate(44 + x.length * 2)
			.order(ByteOrder.LITTLE_ENDIAN);
		b.put("RIFF".getBytes()).putInt(36 + x.length * 2).put("WAVE".getBytes()).put("fmt ".getBytes()).putInt(16)
			.putShort((short) 1).putShort((short) 1).putInt(SR).putInt(SR * 2).putShort((short) 2).putShort((short) 16)
			.put("data".getBytes()).putInt(x.length * 2);
		for (short s : x)
			b.putShort(s);
		Files.write(path, b.array());
	}
}
