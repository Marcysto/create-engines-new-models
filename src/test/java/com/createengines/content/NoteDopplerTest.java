package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import com.createengines.content.EngineNoteSynth.Params;

/**
 * The Doppler shift: none standing still or moving together, up while closing and down while parting, never past its
 * limit or by more than a step a tick, deaf to a teleport, and the note's clock and aim follow the shifted rate. Pure Java.
 */
class NoteDopplerTest {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;

	@Test
	void nothingMovingIsNoShiftAtAll() {
		NoteDoppler doppler = new NoteDoppler();
		for (int tick = 0; tick < 200; tick++)
			assertEquals(1f, doppler.step(20));
		assertEquals(0, doppler.lag());
	}

	@Test
	void aWalkIsInsideTheDeadZone() {
		NoteDoppler doppler = new NoteDoppler();
		double distance = 30;
		for (int tick = 0; tick < 200; tick++) {
			// Two blocks a second
			distance -= 0.1;
			assertEquals(1f, doppler.step(distance), "tick " + tick);
		}
	}

	@Test
	void closingRaisesThePitchAndPartingLowersIt() {
		NoteDoppler doppler = new NoteDoppler();
		double distance = 200;
		float pitch = 1;
		for (int tick = 0; tick < 60; tick++) {
			// Forty blocks a second toward the listener
			distance -= 2;
			pitch = doppler.step(distance);
		}
		assertEquals(NoteDoppler.shift(-40), pitch, 0.005);
		assertTrue(pitch > 1.1f, "Closing at 40 blocks a second played at " + pitch);
		assertTrue(doppler.lag() < 0, "Closing, the sound should arrive sooner: lag " + doppler.lag());
		for (int tick = 0; tick < 60; tick++) {
			distance += 2;
			pitch = doppler.step(distance);
		}
		assertEquals(NoteDoppler.shift(40), pitch, 0.005);
		assertTrue(pitch < 0.92f, "Parting at 40 blocks a second played at " + pitch);
	}

	@Test
	void aFlybyStaysWithinItsLimitAndMovesNoMoreThanAStepATick() {
		NoteDoppler doppler = new NoteDoppler();
		float before = 1;
		// A craft at 150 blocks a second passing three blocks off the listener
		for (int tick = -100; tick < 100; tick++) {
			double along = tick * 150 / 20.0;
			float pitch = doppler.step(Math.sqrt(along * along + 9));
			assertTrue(pitch >= 1 - NoteDoppler.MOST && pitch <= 1 + NoteDoppler.MOST, "tick " + tick + ": " + pitch);
			assertTrue(Math.abs(pitch - before) <= NoteDoppler.STEP + 1e-6, "tick " + tick + " jumped " + before + " to " + pitch);
			assertTrue(Math.abs(doppler.lag()) <= NoteDoppler.MOST_LAG, "lag " + doppler.lag());
			before = pitch;
		}
	}

	@Test
	void aTeleportIsNotMotion() {
		NoteDoppler doppler = new NoteDoppler();
		doppler.step(10);
		doppler.step(10);
		assertEquals(1f, doppler.step(400));
		assertEquals(1f, doppler.step(400));
	}

	@Test
	void theLagLeaksBackOnceTheyStop() {
		NoteDoppler doppler = new NoteDoppler();
		double distance = 200;
		for (int tick = 0; tick < 40; tick++)
			doppler.step(distance -= 2);
		for (int tick = 0; tick < 400; tick++)
			doppler.step(distance);
		assertEquals(1f, doppler.pitch(), 1e-6);
		assertEquals(0, doppler.lag(), 0.002);
	}

	@Test
	void noReadingOrAWildOneIsNeverAWildPitch() {
		NoteDoppler doppler = new NoteDoppler();
		Random random = new Random(7);
		double[] wild = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -5, 1e300, 0};
		for (int tick = 0; tick < 2000; tick++) {
			double distance = random.nextInt(4) == 0 ? wild[random.nextInt(wild.length)] : random.nextDouble() * 60;
			float pitch = doppler.step(distance);
			assertTrue(Float.isFinite(pitch) && pitch >= 1 - NoteDoppler.MOST && pitch <= 1 + NoteDoppler.MOST, "" + pitch);
			assertTrue(Double.isFinite(doppler.lag()));
		}
		assertEquals(1f, NoteDoppler.shift(Double.NaN));
		assertEquals(1 + NoteDoppler.MOST, NoteDoppler.shift(-1e9), 1e-6);
		assertEquals(1 - NoteDoppler.MOST, NoteDoppler.shift(1e9), 1e-6);
		assertEquals(1f, NoteDoppler.shift(0));
	}

	@Test
	void theClockOfAnUnshiftedVoiceIsUnchanged() {
		EngineNoteClock plain = new EngineNoteClock();
		EngineNoteClock asked = new EngineNoteClock();
		for (int chunk = 0; chunk < 400; chunk++) {
			long sample = EngineNotePcm.samplesBefore(chunk);
			long now = (long) (Math.max(0, chunk - 3) * 0.05e9);
			assertEquals(plain.heardAt(sample, now), asked.heardAt(sample, now, 1));
		}
	}

	@Test
	void theClockFollowsAVoicePlayedFasterOrSlower() {
		for (float pitch : new float[] {0.8f, 1.2f}) {
			EngineNoteClock clock = new EngineNoteClock();
			Random random = new Random(1);
			double worst = 0;
			for (int chunk = 0; chunk < 1200; chunk++) {
				// Played at the pitch, each chunk takes a twentieth of a second over it
				double read = chunk < EngineNoteClock.PRIMED_CHUNKS ? 0 : (chunk - 3) * 0.05 / pitch + random.nextDouble() * 0.017;
				long sample = EngineNotePcm.samplesBefore(chunk);
				double error = Math.abs(clock.heardAt(sample, (long) (read * 1e9), pitch) * 1e-9 - sample / (double) RATE / pitch);
				if (chunk >= 40)
					worst = Math.max(worst, error);
			}
			assertTrue(worst < 0.012, "At pitch " + pitch + " the clock was out by " + worst + " s");
		}
	}

	@Test
	void aLaggedNoteIsAimedWhereTheCamWasThatLongBefore() {
		float rpm = 174;
		EngineNoteSynth synth = new EngineNoteSynth(3);
		synth.set(new Params(rpm, new float[] {0}, 1, 0.5f, 1));
		// Heard a tenth of a second sooner than standing still: aimed where the cam will be a tenth on
		synth.setDoppler(1.1f, -0.1);
		synth.sight(100, 0);
		synth.applyLock(0);
		assertEquals(100 + rpm * 6 * 0.1, synth.cycleDegrees(), 1);
	}

	@Test
	void anUnshiftedNoteIsAimedAsBefore() {
		float rpm = 174;
		EngineNoteSynth synth = new EngineNoteSynth(3);
		synth.set(new Params(rpm, new float[] {0}, 1, 0.5f, 1));
		synth.setDoppler(1, 0);
		synth.setDoppler(Float.NaN, Double.NaN);
		synth.sight(100, 0);
		synth.applyLock(0);
		assertEquals(100, synth.cycleDegrees(), 1);
	}
}
