package com.createengines.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.createengines.engine.FlightRecorder.Sample;

/** The average wear rate a Black Box reads off its tape. */
class FlightRecorderWearRateTest {

	/** One percent of a build's life an hour, as wear a second. */
	private static final float PER_SECOND = 0.01f / 3600;

	private static Sample sample(float rpm, float total, float added) {
		return new Sample(EngineState.RUNNING, rpm, 50, 100, 0.5f, 1, 1, Diagnosis.Cause.NONE, total, 0).withWearAdded(added);
	}

	private static void run(FlightRecorder recorder, float total, int seconds) {
		for (int i = 0; i < seconds; i++)
			recorder.record(sample(128, total, PER_SECOND));
	}

	@Test
	void steadyWearReadsAsItsRateAnHour() {
		FlightRecorder recorder = new FlightRecorder();
		run(recorder, 0.2f, 700);
		assertEquals(1, recorder.readout().wearRate(), 0.001);
	}

	@Test
	void tooShortATapeHasNoRate() {
		FlightRecorder recorder = new FlightRecorder();
		assertEquals(-1, recorder.readout().wearRate());
		run(recorder, 0.2f, WearAverage.LEAST_SECONDS - 1);
		assertEquals(-1, recorder.readout().wearRate());
		run(recorder, 0.2f, 1);
		assertEquals(1, recorder.readout().wearRate(), 0.001);
	}

	@Test
	void secondsWithNoReadingMakeNoRate() {
		FlightRecorder recorder = new FlightRecorder();
		for (int i = 0; i < 60; i++)
			recorder.record(sample(128, 0.2f, -1f));
		assertEquals(-1, recorder.readout().wearRate());
	}

	@Test
	void timeStandingStillIsNotAveragedIn() {
		FlightRecorder recorder = new FlightRecorder();
		run(recorder, 0.2f, 100);
		for (int i = 0; i < 300; i++)
			recorder.record(sample(0, 0.2f, 0));
		assertEquals(1, recorder.readout().wearRate(), 0.001);
	}

	@Test
	void aTotalThatMovesUpAndDownDoesNotChangeTheRate() {
		FlightRecorder recorder = new FlightRecorder();
		// Parts taken out and put back, over and over: the total goes between 5% and 15%
		for (int i = 0; i < 10; i++) {
			run(recorder, 0.05f, 30);
			run(recorder, 0.15f, 30);
		}
		assertEquals(1, recorder.readout().wearRate(), 0.001);
	}

	@Test
	void theRateSurvivesBeingSavedAndRestored() {
		FlightRecorder recorder = new FlightRecorder();
		run(recorder, 0.4f, 200);
		recorder.record(sample(128, 0.4f, -1f));
		FlightRecorder restored = new FlightRecorder();
		restored.restore(recorder.save());
		assertEquals(1, restored.readout().wearRate(), 0.002);
	}

	@Test
	void aTapeFromBeforeTheRateWasKeptHasNone() {
		FlightRecorder recorder = new FlightRecorder();
		run(recorder, 0.4f, 200);
		FlightRecorder.Saved saved = recorder.save();
		FlightRecorder old = new FlightRecorder();
		old.restore(new FlightRecorder.Saved(saved.rpm(), saved.load(), saved.warmth(), saved.states(), saved.changes(),
			saved.faults(), saved.wear()));
		assertEquals(-1, old.readout().wearRate());
	}
}
