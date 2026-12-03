package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.content.EngineNoteSynth.Voice;
import com.createengines.engine.EngineSound;

/**
 * What the brakes add to the engine note: a compression release harder-edged than any firing, an exhaust brake that
 * rushes, claps shut and lets go, both quieted by a muffler, neither passing the note's ceiling, and nothing at all where
 * no brake is on.
 */
class NoteBrakesTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;
	/** What a coasting engine burns of its note. */
	private static final float COASTING = 0.22f;

	private static float[] angles(int firings) {
		float[] angles = new float[firings];
		for (int i = 0; i < firings; i++)
			angles[i] = i * 720f / firings;
		return angles;
	}

	/** A coasting two-rotor engine's kind of note, its outlets' blades this far shut. */
	private static Params rotary(float rpm, int firings, float muffle, float... chokes) {
		Voice voice = new Voice(new int[firings], new float[] {0.5f}, Ignition.SPARK, 0.7f, 0, new float[] {muffle}, true, 0,
			chokes);
		return new Params(rpm, angles(firings), 1, 0, COASTING, 0.5f, 0.3f, 0, voice);
	}

	private static Params diesel(float rpm, float brake, float load, float combustion) {
		Voice voice = new Voice(new int[6], new float[] {0.5f}, Ignition.COMPRESSION, 0.7f, 0, new float[] {0}, false, brake);
		return new Params(rpm, angles(6), 1, load, combustion, 0.5f, 0.3f + 0.35f * load, 0, voice);
	}

	private static float[] take(EngineNoteSynth synth, double seconds) {
		float[] out = new float[(int) (seconds * RATE)];
		for (int i = 0; i < out.length; i++)
			out[i] = synth.next();
		return out;
	}

	private static EngineNoteSynth settled(Params params) {
		EngineNoteSynth synth = new EngineNoteSynth(7);
		synth.set(params);
		take(synth, 1);
		return synth;
	}

	private static float[] render(Params params) {
		return take(settled(params), 3);
	}

	private static double rms(float[] samples) {
		double sum = 0;
		for (float sample : samples)
			sum += sample * sample;
		return Math.sqrt(sum / samples.length);
	}

	private static double peak(float[] samples) {
		double most = 0;
		for (float sample : samples)
			most = Math.max(most, Math.abs(sample));
		return most;
	}

	/** How much of a clip is up above about 800 Hz, as a share of its whole level: two high-passes in a row. */
	private static double edge(float[] samples) {
		float amount = (float) (1 - Math.exp(-2 * Math.PI * 800 / RATE));
		float one = 0;
		float two = 0;
		float[] high = new float[samples.length];
		for (int i = 0; i < samples.length; i++) {
			one += amount * (samples[i] - one);
			float first = samples[i] - one;
			two += amount * (first - two);
			high[i] = first - two;
		}
		return rms(high) / rms(samples);
	}

	/** A release is no firing: it is clearly sharper than the same engine pulling as hard as it can, and at least as loud. */
	@Test
	void aReleaseIsHarderEdgedThanAFiring() {
		for (float rpm : new float[] {64, 128, 256}) {
			float[] braked = render(diesel(rpm, 1, 0, COASTING));
			float[] pulling = render(diesel(rpm, 0, 0.9f, 1));
			System.out.printf("[release] %.0f RPM: edge %.3f against %.3f, level %.3f against %.3f%n", rpm, edge(braked),
				edge(pulling), rms(braked), rms(pulling));
			assertTrue(edge(braked) > edge(pulling) * 1.35, "at " + rpm + " RPM a release should be clearly sharper");
			assertTrue(rms(braked) > rms(pulling) * 0.9, "at " + rpm + " RPM a braking engine should be heard like a working one");
		}
	}

	@Test
	void aShutBladeIsHeard() {
		for (float rpm : new float[] {64, 128, 256}) {
			float[] open = render(rotary(rpm, 4, 0));
			float[] half = render(rotary(rpm, 4, 0, 0.5f));
			float[] shut = render(rotary(rpm, 4, 0, 1));
			System.out.printf("[blade] %.0f RPM: open %.4f, half %.4f, shut %.4f; edge %.3f against %.3f%n", rpm, rms(open),
				rms(half), rms(shut), edge(shut), edge(open));
			assertTrue(rms(shut) > rms(open) * 1.4, "at " + rpm + " RPM the shut blade should stand over the coast");
			assertTrue(rms(half) > rms(open) && rms(half) < rms(shut), "half shut sits between");
			assertTrue(edge(shut) > edge(open), "what rushes past the blade is higher than the coasting pipe");
			assertTrue(rms(shut) < rms(render(diesel(rpm, 0, 0.9f, 1))), "it is a rush, quieter than an engine at work");
		}
	}

	@Test
	void aMufflerQuietsTheBlade() {
		double open = rms(render(rotary(128, 4, 0, 1)));
		double muffled = rms(render(rotary(128, 4, 1, 1)));
		assertTrue(muffled < open * 0.5, "muffled " + muffled + " against open " + open);
	}

	/** The blade is heard to shut and to open, each louder for a moment than the brake held on. */
	@Test
	void theBladeClapsShutAndLetsGo() {
		EngineNoteSynth synth = settled(rotary(128, 4, 0));
		double coast = peak(take(synth, 1));
		synth.set(rotary(128, 4, 0, 1));
		double clap = peak(take(synth, 0.05));
		take(synth, 1);
		double held = rms(take(synth, 1));
		synth.set(rotary(128, 4, 0));
		double let = rms(take(synth, 0.1));
		take(synth, 1);
		double after = rms(take(synth, 1));
		System.out.printf("[clap] coast peak %.3f, clap %.3f; held %.4f, let go %.4f, after %.4f%n", coast, clap, held, let,
			after);
		assertTrue(clap > coast * 1.5, "the clap should stand over the coast: " + clap + " against " + coast);
		assertTrue(let > held * 1.5, "what is let go should rush louder than the brake held: " + let + " against " + held);
		assertTrue(after < held * 0.75, "and be over: " + after + " against " + held);
	}

	/** An engine walked up to with its brake already on is heard braking, with no clap for a blade that did not move. */
	@Test
	void aBladeAlreadyShutDoesNotClap() {
		EngineNoteSynth synth = new EngineNoteSynth(7);
		synth.set(rotary(128, 4, 0, 1));
		double first = peak(take(synth, 0.05));
		take(synth, 1);
		double held = peak(take(synth, 1));
		assertTrue(first <= held * 1.1, "no clap at the start: " + first + " against " + held);
	}

	/** Only a turning engine is heard to work its blade. */
	@Test
	void aStillEnginesBladeIsSilent() {
		EngineNoteSynth synth = new EngineNoteSynth(7);
		synth.set(Params.SILENT);
		take(synth, 0.5);
		synth.set(new Params(0, new float[0], 1, 0, 0, 0.5f, 0.3f, 0,
			new Voice(new int[0], new float[0], Ignition.SPARK, 1, 0, new float[0], true, 0, new float[] {1})));
		assertEquals(0, peak(take(synth, 0.5)));
		assertTrue(synth.isSilent());
	}

	@Test
	void aBrakedEngineThatStopsGoesQuiet() {
		for (Params braked : new Params[] {rotary(128, 4, 0, 1), diesel(128, 1, 0, COASTING)}) {
			EngineNoteSynth synth = settled(braked);
			synth.set(new Params(0, braked.firingAngles(), 1, 0, 0, 0.5f, 0.3f, 0, braked.voice()));
			take(synth, 8);
			assertTrue(synth.isSilent(), "everything should have rung out");
			assertTrue(peak(take(synth, 0.1)) < 0.001);
		}
	}

	@Test
	void theBladeNeverPassesTheNotesCeiling() {
		for (float rpm : new float[] {20, 150, 1000, 4000})
			for (int firings : new int[] {2, 6, 64}) {
				EngineNoteSynth synth = new EngineNoteSynth(3);
				synth.set(rotary(rpm, firings, 0));
				take(synth, 0.5);
				// Worked as a fast redstone clock would work it
				for (int turn = 0; turn < 8; turn++) {
					synth.set(rotary(rpm, firings, 0, turn % 2 == 0 ? 1 : 0));
					double most = peak(take(synth, 0.25));
					assertTrue(Double.isFinite(most) && most <= 1, firings + " firings at " + rpm + " RPM peaked at " + most);
				}
			}
	}

	/** With every blade open, the note is the same to the sample as one that has never heard of a blade. */
	@Test
	void openBladesLeaveTheNoteAsItWas() {
		assertArrayEquals(render(rotary(128, 4, 0)), render(rotary(128, 4, 0, 0, 0, 0, 0)));
	}

	@Test
	void theSyncedShapeCarriesTheBlades() {
		EngineSound plain = new EngineSound(new int[] {0, 1}, new float[] {0.5f, 0.5f}, false, 0, 0, new float[0], true);
		EngineSound shut = plain.choked(new float[] {1, 0.4f});
		assertFalse(shut.sameAs(plain), "a blade shutting is a change");
		assertSame(plain, plain.choked(new float[] {0, 0}), "open blades change nothing");
		assertFalse(plain.choked(new float[] {0.07f}).sameAs(plain), "the lightest signal is a change");
		assertArrayEquals(shut.chokes(), plain.chokedHundredths(shut.chokeHundredths()).chokes());
		assertArrayEquals(new float[] {0, 1, 0, 0}, plain.choked(new float[] {Float.NaN, 9, -1, 0, 1, 1}).chokes(),
			"held in range");
		assertArrayEquals(shut.chokes(), shut.asRotary(false).braking(0.5f).chokes(), "other changes keep it");
		assertFalse(new EngineSound(new int[0], new float[0], false, 1, 0).choked(new float[] {1}).plain());
		assertArrayEquals(shut.chokes(), Voice.of(shut).choke(), "the note is told");
	}
}
