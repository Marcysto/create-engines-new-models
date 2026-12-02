package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.content.EngineNoteSynth.Voice;
import com.createengines.engine.EngineSound;

/** The compression brake's bark in the engine note: heard over a coasting engine, quieted by a muffler, never clipping. */
class BrakeBarkTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;
	/** What a coasting engine burns of its note. */
	private static final float COASTING = 0.22f;

	private static Params coasting(float rpm, int cylinders, float brake, float muffle) {
		float[] angles = new float[cylinders];
		for (int i = 0; i < cylinders; i++)
			angles[i] = i * 720f / cylinders;
		float[] muffles = {muffle, muffle, muffle, muffle};
		Voice voice = new Voice(new int[cylinders], new float[] {0.5f, 0.5f, 0.5f, 0.5f}, Ignition.COMPRESSION, 0, 0,
			muffles, false, brake);
		return new Params(rpm, angles, 1, 0, COASTING, 0.5f, 0.3f, 0, voice);
	}

	/** Three seconds of a note that has settled for a second. */
	private static float[] render(Params params) {
		EngineNoteSynth synth = new EngineNoteSynth(7);
		synth.set(params);
		for (int i = 0; i < RATE; i++)
			synth.next();
		float[] out = new float[3 * RATE];
		for (int i = 0; i < out.length; i++)
			out[i] = synth.next();
		return out;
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

	@Test
	void aBrakedEngineBarksOverItsCoast() {
		for (float rpm : new float[] {60, 150, 400}) {
			double quiet = rms(render(coasting(rpm, 6, 0, 0)));
			double half = rms(render(coasting(rpm, 6, 0.5f, 0)));
			double full = rms(render(coasting(rpm, 6, 1, 0)));
			System.out.printf("[bark] %.0f RPM: coasting %.4f, half %.4f, full %.4f, peak %.3f%n", rpm, quiet, half, full,
				peak(render(coasting(rpm, 6, 1, 0))));
			assertTrue(full > quiet * 1.5, "at " + rpm + " RPM the bark should stand well over the coast: " + full + " against " + quiet);
			assertTrue(half > quiet && half < full, "a half brake sits between: " + quiet + ", " + half + ", " + full);
		}
	}

	@Test
	void aMufflerQuietsTheBark() {
		double open = rms(render(coasting(150, 6, 1, 0)));
		double muffled = rms(render(coasting(150, 6, 1, 1)));
		assertTrue(muffled < open * 0.8, "muffled " + muffled + " against open " + open);
	}

	@Test
	void theBarkNeverPassesTheNotesCeiling() {
		for (float rpm : new float[] {20, 150, 1000, 4000})
			for (int cylinders : new int[] {1, 12, 64}) {
				float[] out = render(coasting(rpm, cylinders, 1, 0));
				double most = peak(out);
				assertTrue(Double.isFinite(most) && most <= 1, cylinders + " cylinders at " + rpm + " RPM peaked at " + most);
			}
	}

	/** With no brake on, the note is the same to the sample as one that has never heard of a brake. */
	@Test
	void noBrakeLeavesTheNoteAsItWas() {
		Params with = coasting(150, 6, 0, 0);
		Voice voice = with.voice();
		Params without = new Params(with.rpm(), with.firingAngles(), 1, 0, COASTING, 0.5f, 0.3f, 0,
			new Voice(voice.outlet(), voice.pipeLength(), voice.ignition(), voice.precision(), voice.enclosure(), voice.muffle(), false));
		assertArrayEquals(render(without), render(with));
	}

	@Test
	void theSyncedShapeCarriesTheBrake() {
		EngineSound plain = new EngineSound(new int[] {0}, new float[] {0.5f}, true, 0, 0, new float[0], false);
		EngineSound braking = plain.braking(0.4f);
		assertTrue(braking.brake() == 0.4f && !braking.sameAs(plain), "a brake coming on is a change");
		assertTrue(plain.braking(0) == plain, "no brake changes nothing");
		assertTrue(!plain.braking(0.01f).sameAs(plain), "however lightly it comes on");
		assertTrue(plain.braking(Float.NaN).brake() == 0 && plain.braking(9).brake() == 1, "held in range");
		assertTrue(Voice.of(braking).brake() == 0.4f, "the note is told");
	}
}
