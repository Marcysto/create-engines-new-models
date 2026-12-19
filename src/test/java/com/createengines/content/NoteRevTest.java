package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Revving has to be heard as pitch and not only as the same sound coming faster, by enough to be plain and not so much
 * that it sounds like one recording sped up (the author, 2026-11-27), and by the same amount whatever speed limit the
 * world has (2026-11-28). Pure synth, no Minecraft.
 */
class NoteRevTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	private static double semitones(float from, float to, float top) {
		return 12 * Math.log(NoteRev.of(to, top) / NoteRev.of(from, top)) / Math.log(2);
	}

	@Test
	void theRiseFromASlowIdleToTheLimitIsPlainButNoSpedUpRecording() {
		double rise = semitones(80, 256, 256);
		assertTrue(rise > 5 && rise < 8, "semitones from 80 to 256 RPM: " + rise);
	}

	@Test
	void theSameShareOfTheLimitSoundsTheSameWhateverTheLimit() {
		for (float top : new float[] {64, 512, 1024, 2048, 4096})
			for (float rpm = 8; rpm <= 256; rpm += 8)
				assertEquals(NoteRev.of(rpm, 256), NoteRev.of(rpm * top / 256, top), 1e-6, rpm + " scaled to " + top);
		assertEquals(semitones(64, 256, 256), semitones(512, 2048, 2048), 1e-6);
	}

	@Test
	void thePitchOnlyEverRisesWithTheRevsAndNeverInAJump() {
		for (float top : new float[] {256, 2048}) {
			float before = NoteRev.of(0, top);
			for (float rpm = 1; rpm <= 2 * top; rpm++) {
				float now = NoteRev.of(rpm, top);
				assertTrue(now >= before, "falls at " + rpm);
				assertTrue(rpm <= NoteRev.LOWEST_SHARE * top || now / before < 1.015f, "jumps at " + rpm);
				before = now;
			}
		}
	}

	@Test
	void atTheLimitAndPastItTheVoiceIsAsBuiltAndAnythingUnusableLeavesItSo() {
		for (float rpm : new float[] {256, 5000, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY})
			assertEquals(1, NoteRev.of(rpm, 256), "at " + rpm);
		assertEquals(NoteRev.of(64, 256), NoteRev.of(0, 256), "and it stops falling");
		assertEquals(NoteRev.of(0, 256), NoteRev.of(-5, 256));
		for (float top : new float[] {0, -1, Float.NaN, Float.POSITIVE_INFINITY})
			assertEquals(NoteRev.of(128, 256), NoteRev.of(128, top), "limit " + top);
	}

	@Test
	void aPipeBentLowerRingsLowerAndComesBack() {
		ExhaustPipe pipe = new ExhaustPipe();
		pipe.tune(120);
		int built = crossings(pipe);
		pipe.bend(0.65f);
		assertEquals(78, pipe.note(), 0.01);
		int low = crossings(pipe);
		assertTrue(low < 0.8 * built, "crossings bent " + low + ", as built " + built);
		pipe.bend(1);
		assertEquals(120, pipe.note(), 0.01);
		assertEquals(built, crossings(pipe), 2);
	}

	/** How often a struck pipe's ring under about 300 Hz changes sign in a quarter of a second of strikes. */
	private static int crossings(ExhaustPipe pipe) {
		pipe.clear();
		// Settles the glide first, then strikes it
		for (int i = 0; i < RATE / 10; i++)
			pipe.next(0);
		pipe.clear();
		double pole = Math.exp(-2 * Math.PI * 300 / RATE);
		double one = 0;
		double two = 0;
		int count = 0;
		boolean positive = false;
		for (int i = 0; i < RATE / 4; i++) {
			one = pole * one + (1 - pole) * pipe.next(i % 800 == 0 ? 100 : 0);
			two = pole * two + (1 - pole) * one;
			if (two > 0 != positive) {
				positive = !positive;
				count++;
			}
		}
		return count;
	}

	/** Where a four's first pipe rings after a second at {@code rpm}, the synthesizer having been somewhere else before. */
	private static double ringing(EngineNoteSynth synth, float rpm) {
		synth.set(new EngineNoteSynth.Params(rpm, new float[] {0, 180, 360, 540}, 1, 0.5f, 1));
		for (int i = 0; i < 2 * RATE; i++)
			synth.next();
		return synth.pipeNote(0);
	}

	@Test
	void aRunningEnginesPipesRiseAndFallWithItsRevs() {
		EngineNoteSynth synth = new EngineNoteSynth(7);
		double idle = ringing(synth, 80);
		double limit = ringing(synth, 256);
		assertEquals(NoteRev.of(256, 256) / NoteRev.of(80, 256), limit / idle, 0.005);
		assertEquals(idle, ringing(synth, 80), 0.005 * idle);
	}

	/** Where the first pipe rings after a second with the firings at {@code firing} RPM and the voice at {@code voice}. */
	private static double ringingVoiced(float firing, float voice) {
		EngineNoteSynth synth = new EngineNoteSynth(7);
		synth.set(new EngineNoteSynth.Params(firing, new float[] {0, 180, 360, 540}, 1, 0.5f, 1, 0.5f, 0.5f, 0,
			EngineNoteSynth.Voice.PLAIN, voice));
		for (int i = 0; i < 2 * RATE; i++)
			synth.next();
		return synth.pipeNote(0);
	}

	@Test
	void theVoiceRisesWithItsOwnSpeedAndNotWithTheFiringsSteppedOne() {
		// The firings keep the drawn crank's speed, which moves in steps; the pitch follows the engine's smooth one
		assertEquals(ringingVoiced(100, 150), ringingVoiced(180, 150), 0.001 * ringingVoiced(100, 150));
		assertTrue(ringingVoiced(150, 100) < 0.97 * ringingVoiced(150, 200));
	}

	@Test
	void aRunningEnginesPipesFollowTheWorldsLimit() {
		double usual = ringing(new EngineNoteSynth(7), 64);
		EngineNoteSynth raised = new EngineNoteSynth(7);
		raised.setTopRpm(2048);
		assertEquals(usual, ringing(raised, 512), 0.005 * usual);
	}
}
