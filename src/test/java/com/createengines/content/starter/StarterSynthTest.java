package com.createengines.content.starter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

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

	@ParameterizedTest
	@EnumSource(StarterVoice.class)
	void strokesComeAtTheEnginesOwnRate(StarterVoice voice) {
		// Once spun up, a V8 cranked at 150 rpm compresses ten times a second, a four five, a diesel or not: the crank
		// slows into each stroke but keeps the starter's speed on average
		for (boolean diesel : new boolean[] { true, false })
			for (int cylinders : new int[] { 8, 4 }) {
				StarterSynth synth = new StarterSynth(1, voice);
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

	@ParameterizedTest
	@EnumSource(StarterVoice.class)
	void eachStrokeIsPlainlyHeardInTheLevel(StarterVoice voice) {
		// The engines the author tried: a diesel V8 on a button, a diesel V6 on a hand crank
		float[][] engines = { { 150, 8 }, { 64, 6 }, { 200, 4 } };
		for (float[] engine : engines) {
			short[] x = crank(new StarterSynth(7, voice), engine[0], (int) engine[1], true, 3);
			double[] env = envelope(x, SR);
			double rate = engine[0] / 60 * engine[1] / 2;
			double at = swingAt(env, rate);
			double off = swingAt(env, rate * 1.37);
			assertTrue(at > 0.35, engine[1] + " cylinders at " + engine[0] + " rpm: loudness swings only " + at + " with each stroke");
			assertTrue(at > 3 * off, "the swing is at the stroke rate (" + at + "), not elsewhere (" + off + ")");
		}
	}

	@ParameterizedTest
	@EnumSource(StarterVoice.class)
	void atTheSpeedsTheGameTurnsEachStrokeIsHeardOnAnySpeaker(StarterVoice voice) {
		// The author heard only the whir in game: at 48 RPM on batteries, or 32 by hand, the rhythm sat below 150 Hz, which
		// most speakers lose, and a steady gear tone filled the range they carry. There, each stroke must rise and fall
		float[][] engines = { { 48, 4 }, { 48, 8 }, { 32, 4 } };
		for (float[] engine : engines) {
			String what = (int) engine[1] + " cylinders at " + (int) engine[0] + " rpm";
			short[] x = crank(new StarterSynth(7, voice), engine[0], (int) engine[1], false, 3);
			double[] all = toDouble(x, SR);
			double[] heard = band(all, 250, 2000);
			double[] windows = rms(heard, SR / 20);
			double loudest = 0, quietest = Double.MAX_VALUE;
			for (double w : windows) {
				loudest = Math.max(loudest, w);
				quietest = Math.min(quietest, w);
			}
			double rise = 20 * Math.log10(loudest / quietest);
			assertTrue(rise > 12, what + ": the audible range rises only " + rise + " dB with each stroke");
			double rate = engine[0] / 60 * engine[1] / 2;
			double[] env = envelope(toShort(heard), 0);
			double at = swingAt(env, rate);
			assertTrue(at > 0.6 && at > 3 * swingAt(env, rate * 1.37), what + ": the audible range swings " + at + " at the stroke rate");
			double share = energy(band(all, 400, 2000)) / energy(all);
			assertTrue(share > 0.08, what + ": only " + share + " of the sound is where a speaker carries it");
		}
	}

	private static double[] toDouble(short[] x, int from) {
		double[] out = new double[x.length - from];
		for (int i = 0; i < out.length; i++)
			out[i] = x[from + i];
		return out;
	}

	private static short[] toShort(double[] x) {
		short[] out = new short[x.length];
		for (int i = 0; i < x.length; i++)
			out[i] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(x[i])));
		return out;
	}

	/** Between {@code low} and {@code high} Hz: two high-pass and two low-pass biquads, so 24 dB an octave either side. */
	private static double[] band(double[] x, double low, double high) {
		double[] y = x.clone();
		for (int pass = 0; pass < 2; pass++) {
			y = biquad(y, low, true);
			y = biquad(y, high, false);
		}
		return y;
	}

	private static double[] biquad(double[] x, double hz, boolean highPass) {
		double w = 2 * Math.PI * hz / SR, alpha = Math.sin(w) / (2 * Math.sqrt(0.5)), cos = Math.cos(w);
		double b1 = highPass ? -(1 + cos) : 1 - cos, b0 = highPass ? (1 + cos) / 2 : (1 - cos) / 2, b2 = b0;
		double a0 = 1 + alpha, a1 = -2 * cos, a2 = 1 - alpha;
		double[] y = new double[x.length];
		double x1 = 0, x2 = 0, y1 = 0, y2 = 0;
		for (int i = 0; i < x.length; i++) {
			double v = (b0 * x[i] + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2) / a0;
			x2 = x1;
			x1 = x[i];
			y2 = y1;
			y1 = v;
			y[i] = v;
		}
		return y;
	}

	private static double[] rms(double[] x, int window) {
		double[] out = new double[x.length / window];
		for (int i = 0; i < out.length; i++) {
			double sum = 0;
			for (int j = 0; j < window; j++)
				sum += x[i * window + j] * x[i * window + j];
			out[i] = Math.sqrt(sum / window);
		}
		return out;
	}

	private static double energy(double[] x) {
		double sum = 0;
		for (double v : x)
			sum += v * v;
		return sum;
	}

	@ParameterizedTest
	@EnumSource(StarterVoice.class)
	void aSpeedReportedInStepsGlidesWithoutAClick(StarterVoice voice) {
		StarterSynth steady = new StarterSynth(3, voice);
		StarterSynth stepped = new StarterSynth(3, voice);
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

	@ParameterizedTest
	@EnumSource(StarterVoice.class)
	void itIsBoundedAndStartsFromNothing(StarterVoice voice) {
		short[] x = crank(new StarterSynth(5, voice), 150, 8, true, 2);
		assertTrue(peak(x, 0, 16) < 300, "fades in: " + peak(x, 0, 16));
		int loudest = peak(x, 0, x.length);
		assertTrue(loudest > 6000, "something to hear: " + loudest);
		assertTrue(loudest < Short.MAX_VALUE * 0.92, "never at full scale: " + loudest);
	}

	@ParameterizedTest
	@EnumSource(StarterVoice.class)
	void itWindsDownToSilenceAfterLettingGo(StarterVoice voice) {
		StarterSynth synth = new StarterSynth(9, voice);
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

	/** After {@code crank}, what is heard once it lets go of an engine that caught, or did not. */
	private static short[] letGo(StarterSynth synth, boolean caught) {
		crank(synth, 48, 4, false, 2);
		short[] part = new short[TICK];
		short[] tail = new short[TICK * 16];
		for (int t = 0; t < 16; t++) {
			synth.setCaught(caught);
			synth.set(48, 4, false, false, 0.9f);
			synth.render(part, 0, TICK);
			System.arraycopy(part, 0, tail, t * TICK, TICK);
		}
		return tail;
	}

	@ParameterizedTest
	@EnumSource(StarterVoice.class)
	void anEngineThatDidNotCatchRocksOnItsCompression(StarterVoice voice) {
		short[] stalled = letGo(new StarterSynth(17, voice), false);
		short[] running = letGo(new StarterSynth(17, voice), true);
		// Ticks 2 and 5: the first two rocks, at 0.12 and 0.27 s, the second fainter
		int first = peak(stalled, TICK * 2, TICK * 4), second = peak(stalled, TICK * 5, TICK * 7);
		assertTrue(first > 5000 && second > 1000, "the rocks are heard: " + first + ", " + second);
		assertTrue(second < 0.8 * first, "and die away: " + first + ", " + second);
		assertTrue(peak(stalled, TICK * 4 + TICK / 2, TICK * 5) < 0.2 * first, "with quiet between them");
		assertTrue(peak(running, TICK * 2, TICK * 16) < 0.1 * first, "a running engine does not rock");
	}

	private static final float[][] CRANKED = { { 32, 4 }, { 48, 4 }, { 48, 8 }, { 48, 1 }, { 150, 8 }, { 250, 4 } };

	/** The share of a voice's sound between {@code low} and {@code high} Hz, cranking one of {@link #CRANKED}. */
	private static double share(StarterVoice voice, float[] engine, boolean diesel, double low, double high) {
		double[] all = toDouble(crank(new StarterSynth(7, voice), engine[0], (int) engine[1], diesel, 3), SR / 2);
		return energy(band(all, low, high)) / energy(all);
	}

	@Test
	void eachVoiceKeepsTheToneTheAuthorPicked() {
		// Set level with recordings, more than 0.45 of it from 400 Hz to 2.5 kHz, the voice was "super annoying" in game. The
		// author picked these two by ear (2026-12-26): a duller gear, and for the heavy starter a round motor with little gear in it
		for (float[] engine : CRANKED)
			for (boolean diesel : new boolean[] { false, true }) {
				String what = (int) engine[1] + " cylinders at " + (int) engine[0] + " rpm, diesel " + diesel;
				double gear = share(StarterVoice.GEAR, engine, diesel, 400, 2500);
				double motor = share(StarterVoice.MOTOR, engine, diesel, 400, 2500);
				assertTrue(gear > 0.27, what + ": the gear is " + gear);
				assertTrue(gear > 1.5 * motor, what + ": the heavy starter has as much gear in it, " + motor + " against " + gear);
				double hum = share(StarterVoice.GEAR, engine, diesel, 30, 200);
				assertTrue(hum < 0.35, what + ": the hum is " + hum);
				double carried = share(StarterVoice.MOTOR, engine, diesel, 250, 2000);
				assertTrue(carried > 0.17, what + ": only " + carried + " of the heavy starter is where a speaker carries it");
			}
	}

	@ParameterizedTest
	@EnumSource(StarterVoice.class)
	void itDoesNotGrate(StarterVoice voice) {
		// Where the ear is sharpest: the voice that grated had over half its sound here
		double most = voice == StarterVoice.GEAR ? 0.08 : 0.04;
		for (float[] engine : CRANKED)
			for (boolean diesel : new boolean[] { false, true }) {
				double harsh = share(voice, engine, diesel, 1000, 4000);
				assertTrue(harsh < most, (int) engine[1] + " cylinders at " + (int) engine[0] + " rpm, diesel " + diesel + ": " + harsh);
			}
	}

	@ParameterizedTest
	@EnumSource(StarterVoice.class)
	void itNeverFallsSilentBetweenStrokes(StarterVoice voice) {
		// The recordings fall 8 to 12 dB between strokes, and never away to nothing
		for (float[] engine : new float[][] { { 32, 4 }, { 48, 8 }, { 250, 4 } }) {
			double[] windows = rms(toDouble(crank(new StarterSynth(7, voice), engine[0], (int) engine[1], false, 3), SR), SR / 50);
			double loudest = 0, quietest = Double.MAX_VALUE;
			for (double w : windows) {
				loudest = Math.max(loudest, w);
				quietest = Math.min(quietest, w);
			}
			assertTrue(20 * Math.log10(loudest / quietest) < 25, "falls " + 20 * Math.log10(loudest / quietest) + " dB");
		}
	}

	@ParameterizedTest
	@EnumSource(StarterVoice.class)
	void noEngineBringsItNearFullScale(StarterVoice voice) {
		// The old voice reached 0.98 of it on a straight six diesel
		for (int seed = 1; seed < 6; seed++)
			for (int cylinders : new int[] { 1, 4, 6, 12, 32 })
				for (float rpm : new float[] { 16, 48, 256, 600 }) {
					short[] x = crank(new StarterSynth(seed * 7919, voice), rpm, cylinders, seed % 2 == 0, 2);
					assertTrue(peak(x, 0, x.length) < Short.MAX_VALUE * 0.9, cylinders + " at " + rpm + ": " + peak(x, 0, x.length));
				}
	}

	@ParameterizedTest
	@EnumSource(StarterVoice.class)
	void tenMinutesOfWildOrdersLeaveItSounding(StarterVoice voice) {
		StarterSynth synth = new StarterSynth(23, voice);
		java.util.Random random = new java.util.Random(3);
		short[] part = new short[TICK];
		float[] speeds = { 0, -48, 48, 1e30f, Float.NaN, Float.NEGATIVE_INFINITY, 256 };
		for (int t = 0; t < 12_000; t++) {
			synth.setCaught(random.nextBoolean());
			synth.set(speeds[random.nextInt(speeds.length)], random.nextInt(80) - 20, random.nextBoolean(), random.nextInt(3) > 0,
				random.nextInt(9) == 0 ? Float.NaN : random.nextFloat() * 2 - 0.5f);
			synth.render(part, 0, TICK);
			assertTrue(peak(part, 0, TICK) < Short.MAX_VALUE * 0.92, "at tick " + t + ": " + peak(part, 0, TICK));
		}
		short[] after = crank(synth, 48, 4, false, 1);
		assertTrue(peak(after, after.length / 2, after.length) > 6000, "still heard afterwards");
	}

	@ParameterizedTest
	@EnumSource(StarterVoice.class)
	void garbageInIsSilenceOrSense(StarterVoice voice) {
		StarterSynth synth = new StarterSynth(11, voice);
		synth.set(Float.NaN, -3, true, true, Float.POSITIVE_INFINITY);
		short[] part = new short[TICK];
		synth.render(part, 0, TICK);
		assertEquals(0, peak(part, 0, TICK) > Short.MAX_VALUE * 0.92 ? 1 : 0);
	}

	@ParameterizedTest
	@EnumSource(StarterVoice.class)
	void writePreviews(StarterVoice voice) throws IOException {
		Path dir = Path.of("build/starter-preview");
		Files.createDirectories(dir);
		Object[][] takes = { { "diesel_v8_150rpm", 150f, 8, true }, { "diesel_v6_hand_64rpm", 64f, 6, true },
			{ "petrol_i4_200rpm", 200f, 4, false }, { "battery_i4_48rpm", 48f, 4, false }, { "battery_v8_48rpm", 48f, 8, false },
			{ "hand_i4_32rpm", 32f, 4, false } };
		for (Object[] take : takes) {
			StarterSynth synth = new StarterSynth(13, voice);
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
			writeWav(dir.resolve(voice.name()
				.toLowerCase(java.util.Locale.ROOT) + "_" + take[0] + ".wav"), all);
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
