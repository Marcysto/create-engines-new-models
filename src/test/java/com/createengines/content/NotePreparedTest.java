package com.createengines.content;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Random;

import org.junit.jupiter.api.Test;

import com.createengines.content.EngineNoteSynth.Ignition;
import com.createengines.content.EngineNoteSynth.Params;
import com.createengines.content.EngineNoteSynth.Voice;

/**
 * What the game thread works out for a note each tick keeps what the firings alone decide, and never keeps it past a change
 * of them; and the grains are mixed into their ring in straight runs to the same sample as one at a time. Pure Java.
 */
class NotePreparedTest {

	private static Params engine(float[] angles, int[] outlet, float rpm) {
		return new Params(rpm, angles, 1, 0.5f, 1, 0.5f, 0.5f, 0,
			new Voice(outlet, new float[] {0.4f, 0.6f}, Ignition.SPARK, 1, 0));
	}

	private static NotePrepared prepared(float[] angles, int[] outlet, float rpm, NotePrepared before) {
		return NotePrepared.of(NoteInput.clean(engine(angles, outlet, rpm)), before);
	}

	private static void assertAsMadeAfresh(NotePrepared kept, float[] angles, int[] outlet) {
		NotePrepared fresh = prepared(angles, outlet, kept.params()
			.rpm(), null);
		assertArrayEquals(fresh.lope(), kept.lope());
		assertEquals(fresh.timbre(), kept.timbre());
		assertEquals(fresh.closest(), kept.closest());
		assertEquals(fresh.depth(), kept.depth());
		for (int degrees = 0; degrees < 720; degrees += 2) {
			assertEquals(fresh.strokes()
				.exhaust(degrees), kept.strokes()
					.exhaust(degrees));
			assertEquals(fresh.strokes()
				.intake(degrees), kept.strokes()
					.intake(degrees));
			assertEquals(fresh.strokes()
				.compression(degrees), kept.strokes()
					.compression(degrees));
		}
	}

	@Test
	void theSameFiringsKeepTheirStrokesAndWeights() {
		int[] outlet = {0, 1, 1, 0};
		NotePrepared first = prepared(new float[] {0, 90, 270, 540}, outlet, 600, null);
		NotePrepared next = prepared(new float[] {0, 90, 270, 540}, outlet, 900, first);
		assertSame(first.strokes(), next.strokes());
		assertSame(first.lope(), next.lope());
		assertEquals(900, next.params()
			.rpm());
		assertAsMadeAfresh(next, new float[] {0, 90, 270, 540}, outlet);
	}

	@Test
	void newFiringsAreWorkedOutAgain() {
		int[] outlet = {0, 1, 1, 0};
		NotePrepared first = prepared(new float[] {0, 90, 270, 540}, outlet, 600, null);
		float[] moved = {0, 180, 360, 540};
		NotePrepared next = prepared(moved, outlet, 600, first);
		assertNotSame(first.strokes(), next.strokes());
		assertNotSame(first.lope(), next.lope());
		assertAsMadeAfresh(next, moved, outlet);
	}

	@Test
	void aListChangedWhereItLiesIsSeenAsChanged() {
		float[] angles = {0, 180, 360, 540};
		int[] outlet = {0, 0, 0, 0};
		NotePrepared first = prepared(angles, outlet, 600, null);
		angles[1] = 90;
		NotePrepared next = prepared(angles, outlet, 600, first);
		assertNotSame(first.strokes(), next.strokes());
		assertAsMadeAfresh(next, angles, outlet);
	}

	@Test
	void newOutletsKeepTheStrokesAndWeighTheFiringsAgain() {
		float[] angles = {0, 90, 270, 540};
		NotePrepared first = prepared(angles, new int[] {0, 0, 0, 0}, 600, null);
		int[] banked = {0, 1, 1, 0};
		NotePrepared next = prepared(angles, banked, 600, first);
		assertSame(first.strokes(), next.strokes());
		assertNotSame(first.lope(), next.lope());
		assertAsMadeAfresh(next, angles, banked);
	}

	@Test
	void grainsMixedInRunsMatchOneSampleAtATime() {
		Random random = new Random(11);
		GrainBus bus = new GrainBus();
		float[] ring = new float[GrainBus.LONGEST];
		int at = 0;
		for (int strike = 0; strike < 400; strike++) {
			// One in fifty is longer than the ring, and goes round onto itself
			float[] grain = new float[strike % 50 == 49 ? GrainBus.LONGEST + 321 : 1 + random.nextInt(1500)];
			for (int i = 0; i < grain.length; i++)
				grain[i] = random.nextFloat() * 2 - 1;
			float gain = strike % 17 == 0 ? 0 : random.nextFloat() * 200;
			bus.strike(grain, gain);
			if (gain != 0)
				for (int i = 0; i < grain.length; i++)
					ring[(at + i) % ring.length] += grain[i] * gain;
			for (int taken = random.nextInt(700); taken > 0; taken--) {
				assertEquals(Float.floatToRawIntBits(ring[at]), Float.floatToRawIntBits(bus.take()));
				ring[at] = 0;
				at = (at + 1) % ring.length;
			}
		}
	}
}
