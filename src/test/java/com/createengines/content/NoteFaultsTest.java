package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.engine.FaultBeat;

/** Faults are heard at their own place in the cycle, apart from the note, and a sound engine's note is left as it was. */
class NoteFaultsTest {

	/** 1200 RPM: a cycle is 3200 samples. */
	private static final float RPM = 1200;
	private static final int CYCLE_SAMPLES = 3200;

	private static EngineNoteSynth running(int[] faults) {
		EngineNoteSynth synth = new EngineNoteSynth(5);
		synth.setFaults(faults);
		synth.set(new Params(RPM, new float[] {0, 180, 360, 540}, 1, 0.5f, 1));
		return synth;
	}

	/** The faults' samples over a cycle, after the note has had long to settle. */
	private static float[] settledCycle(EngineNoteSynth synth) {
		for (int i = 0; i < CYCLE_SAMPLES * 20; i++)
			synth.next();
		// Up to the top of the cycle
		while (synth.cycleDegrees() > 3)
			synth.next();
		float[] heard = new float[CYCLE_SAMPLES];
		for (int i = 0; i < heard.length; i++) {
			synth.next();
			heard[i] = synth.fault();
		}
		return heard;
	}

	/** The loudest sample between two crank angles. */
	private static float loudest(float[] cycle, double from, double to) {
		float most = 0;
		for (int i = (int) (from / 720 * cycle.length); i < (int) (to / 720 * cycle.length); i++)
			most = Math.max(most, Math.abs(cycle[i]));
		return most;
	}

	@Test
	void aFaultDoesNotChangeTheNoteItself() {
		EngineNoteSynth sound = running(new int[0]);
		EngineNoteSynth worn = running(new int[] {FaultBeat.pack(180, FaultBeat.Kind.ROD, 10),
			FaultBeat.pack(360, FaultBeat.Kind.GASKET, 10)});
		for (int i = 0; i < CYCLE_SAMPLES * 10; i++)
			assertEquals(sound.next(), worn.next(), 0f, "sample " + i);
		assertEquals(0f, sound.fault());
	}

	@Test
	void eachFaultIsHeardAtItsOwnAngle() {
		for (FaultBeat.Kind kind : new FaultBeat.Kind[] {FaultBeat.Kind.ROD, FaultBeat.Kind.GASKET}) {
			float[] cycle = settledCycle(running(new int[] {FaultBeat.pack(360, kind, 10)}));
			float after = loudest(cycle, 355, 420);
			assertTrue(after > 0.08f, kind + " is heard after its angle: " + after);
			assertTrue(loudest(cycle, 270, 350) < after / 10, kind + " has died before its next time round");
		}
	}

	@Test
	void aKnockPingsOnAShareOfItsFirings() {
		assertEquals(0, pings(0), "never at no chance");
		assertEquals(200, pings(10), "every time at a sure one");
		int some = pings(3);
		assertTrue(some > 30 && some < 90, "about three in ten: " + some);
	}

	/** How many of 200 cycles ping. */
	private static int pings(int level) {
		NoteFaults faults = new NoteFaults(9);
		faults.take(new int[] {FaultBeat.pack(100, FaultBeat.Kind.KNOCK, level)}, 0);
		int heard = 0;
		for (int cycle = 0; cycle < 200; cycle++) {
			faults.turned();
			faults.strikeDue(200, 1, 0.5f);
			boolean any = false;
			for (int i = 0; i < 1600; i++)
				any |= faults.next() != 0;
			if (any)
				heard++;
		}
		return heard;
	}

	@Test
	void aRodKnocksLouderWithLoadAndWithWear() {
		float light = rodPeak(3, 0);
		assertTrue(rodPeak(3, 1) > light * 1.3f);
		assertTrue(rodPeak(10, 0) > light * 1.3f);
	}

	private static float rodPeak(int level, float load) {
		NoteFaults faults = new NoteFaults(9);
		faults.take(new int[] {FaultBeat.pack(10, FaultBeat.Kind.ROD, level)}, 0);
		faults.strikeDue(20, 1, load);
		float most = 0;
		for (int i = 0; i < 1600; i++)
			most = Math.max(most, Math.abs(faults.next()));
		return most;
	}

	@Test
	void theSameListSentAgainKeepsItsPlace() {
		NoteFaults faults = new NoteFaults(9);
		int[] beats = {FaultBeat.pack(100, FaultBeat.Kind.ROD, 10)};
		faults.take(beats, 0);
		// Synced again after the cycle passed the angle but before it was struck
		faults.take(beats.clone(), 101);
		faults.strikeDue(101, 1, 1);
		assertTrue(!faults.idle(), "the beat still waiting is struck");
	}

	@Test
	void nothingWornIsNothingAtAll() {
		float[] cycle = settledCycle(running(new int[0]));
		assertArrayEquals(new float[cycle.length], cycle);
	}

	@Test
	void theMixTurnsAFaultDownOnlyByItsOwnShare() {
		int[] faults = {FaultBeat.pack(360, FaultBeat.Kind.GASKET, 10)};
		short[] out = new short[CYCLE_SAMPLES * 4];
		EngineNoteMix settled = new EngineNoteMix(running(faults));
		settled.setGain(0);
		settled.setFaultGain(1);
		settled.render(out, 0, out.length);
		int most = 0;
		for (short sample : out)
			most = Math.max(most, Math.abs(sample));
		assertTrue(most > 2000, "heard with the note turned right down: " + most);
	}

	@Test
	void aBeatIsPackedAndReadBack() {
		int beat = FaultBeat.pack(540.4, FaultBeat.Kind.GASKET, 7);
		assertEquals(540.4f, FaultBeat.angle(beat), 0.05f);
		assertEquals(FaultBeat.Kind.GASKET, FaultBeat.kind(beat));
		assertEquals(0.7f, FaultBeat.level(beat), 1e-6f);
		assertEquals(10f, FaultBeat.angle(FaultBeat.pack(730, FaultBeat.Kind.ROD, 99)), 0.05f);
		assertEquals(1f, FaultBeat.level(FaultBeat.pack(0, FaultBeat.Kind.ROD, 99)), 0f);
		// Whatever was synced reads as something in range
		for (int junk : new int[] {-1, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
			assertTrue(FaultBeat.angle(junk) >= 0 && FaultBeat.angle(junk) < 720);
			assertTrue(FaultBeat.level(junk) >= 0 && FaultBeat.level(junk) <= 1);
		}
	}
}
