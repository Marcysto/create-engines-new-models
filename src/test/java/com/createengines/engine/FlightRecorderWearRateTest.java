package com.createengines.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.createengines.engine.FlightRecorder.Sample;
import com.createengines.engine.sim.WearFailures;

/** The average wear rate a Black Box reads off its tape. */
class FlightRecorderWearRateTest {

	/** One percent of a build's life an hour, as wear a second. */
	private static final float PER_SECOND = 0.01f / 3600;

	private static Sample sample(float rpm, float wear, long failures) {
		return new Sample(EngineState.RUNNING, rpm, 50, 100, 0.5f, 1, 1, Diagnosis.Cause.NONE, wear, failures);
	}

	/** Records {@code seconds} of steady wear from {@code from}, at one percent an hour, and returns where it ended. */
	private static float run(FlightRecorder recorder, float rpm, float from, int seconds) {
		float wear = from;
		for (int i = 0; i < seconds; i++) {
			wear = from + i * PER_SECOND;
			recorder.record(sample(rpm, wear, 0));
		}
		return wear;
	}

	@Test
	void steadyWearReadsAsItsRateAnHour() {
		FlightRecorder recorder = new FlightRecorder();
		run(recorder, 128, 0.2f, 700);
		assertEquals(1, recorder.readout().wearRate(), 0.02);
	}

	@Test
	void tooShortATapeHasNoRate() {
		FlightRecorder recorder = new FlightRecorder();
		assertEquals(-1, recorder.readout().wearRate());
		run(recorder, 128, 0.2f, WearAverage.LEAST_SECONDS);
		assertEquals(-1, recorder.readout().wearRate(), "nine seconds between ten samples is not enough");
		recorder.record(sample(128, 0.2f + WearAverage.LEAST_SECONDS * PER_SECOND, 0));
		assertEquals(1, recorder.readout().wearRate(), 0.05);
	}

	@Test
	void noWearTotalMeansNoRate() {
		FlightRecorder recorder = new FlightRecorder();
		for (int i = 0; i < 60; i++)
			recorder.record(sample(128, -1f, 0));
		assertEquals(-1, recorder.readout().wearRate());
	}

	@Test
	void timeStandingStillIsNotAveragedIn() {
		FlightRecorder recorder = new FlightRecorder();
		float end = run(recorder, 128, 0.2f, 100);
		for (int i = 0; i < 300; i++)
			recorder.record(sample(0, end, 0));
		assertEquals(1, recorder.readout().wearRate(), 0.02);
	}

	@Test
	void aRepairAndAFailureAreNotCountedAsRate() {
		FlightRecorder recorder = new FlightRecorder();
		run(recorder, 128, 0.4f, 100);
		// Repaired: the total falls
		run(recorder, 128, 0.1f, 100);
		// A part fails: the total jumps with the failure
		long failed = WearFailures.pack(1, 0, 0, 0, 0, 0);
		recorder.record(sample(128, 0.6f, failed));
		assertEquals(1, recorder.readout().wearRate(), 0.02);
	}

	@Test
	void theRateSurvivesBeingSavedAndRestored() {
		FlightRecorder recorder = new FlightRecorder();
		run(recorder, 128, 0.4f, 200);
		recorder.record(sample(128, 0.9f, WearFailures.pack(0, 1, 0, 0, 0, 0)));
		FlightRecorder restored = new FlightRecorder();
		restored.restore(recorder.save());
		assertEquals(recorder.readout()
			.wearRate(), restored.readout()
				.wearRate(), 0.001);
		assertEquals(1, restored.readout()
			.wearRate(), 0.02);
	}

	@Test
	void aTapeFromBeforeTheRateWasKeptHasNone() {
		FlightRecorder recorder = new FlightRecorder();
		run(recorder, 128, 0.4f, 200);
		FlightRecorder.Saved saved = recorder.save();
		FlightRecorder old = new FlightRecorder();
		old.restore(new FlightRecorder.Saved(saved.rpm(), saved.load(), saved.warmth(), saved.states(), saved.changes(),
			saved.faults(), saved.wear()));
		assertEquals(-1, old.readout()
			.wearRate());
	}
}
