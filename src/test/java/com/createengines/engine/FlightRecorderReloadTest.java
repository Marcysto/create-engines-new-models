package com.createengines.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.createengines.engine.FlightRecorder.Cause;
import com.createengines.engine.FlightRecorder.Event;
import com.createengines.engine.FlightRecorder.Sample;

/** A tape keeps no fuel figure, so what a reload does to an engine is not blamed on a tank that may be full. */
class FlightRecorderReloadTest {

	private static Sample sample(EngineState state, float fuel) {
		return new Sample(state, state == EngineState.STALLED ? 0 : 100, 2, 4, 0.7f, fuel, 1);
	}

	private static FlightRecorder reloaded() {
		FlightRecorder saved = new FlightRecorder();
		for (int i = 0; i < 5; i++)
			saved.record(sample(EngineState.RUNNING, 30));
		FlightRecorder loaded = new FlightRecorder();
		loaded.restore(saved.save());
		return loaded;
	}

	private static Event firstEvent(FlightRecorder recorder) {
		return recorder.readout()
			.events()
			.get(0);
	}

	@Test
	void anEngineThatCoastsAMomentAsItLoadsIsNotOutOfFuel() {
		FlightRecorder recorder = reloaded();
		recorder.record(sample(EngineState.COASTING, 30));
		assertEquals(EngineState.COASTING, firstEvent(recorder).to());
		assertEquals(Cause.UNKNOWN, firstEvent(recorder).cause());
	}

	@Test
	void norIsOneThatStalls() {
		FlightRecorder recorder = reloaded();
		recorder.record(sample(EngineState.STALLED, 0));
		assertEquals(Cause.UNKNOWN, firstEvent(recorder).cause());
	}

	@Test
	void whatIsSeenAfterTheReloadIsBlamedAsEver() {
		FlightRecorder recorder = reloaded();
		recorder.record(sample(EngineState.RUNNING, 0));
		recorder.record(sample(EngineState.STALLED, 0));
		assertEquals(Cause.NO_FUEL, firstEvent(recorder).cause());
	}
}
