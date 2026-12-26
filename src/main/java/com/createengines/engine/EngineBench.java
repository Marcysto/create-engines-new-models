package com.createengines.engine;

import com.createengines.engine.sim.BenchRun;
import com.createengines.engine.sim.SustainedRating;

/** The copies of a live engine the benchtop designer runs: to see what heat does to it, and to try it out. */
public final class EngineBench {

	private EngineBench() {
	}

	/** The heat forecast of {@code engine} worked flat out with its shaft at {@code shaftRpm}, as its curve has it. */
	public static SustainedRating soak(EngineController engine, double shaftRpm) {
		return new SustainedRating(engine.sim, shaftRpm / EngineController.speedScale());
	}

	/** {@code engine} free on the bench, held to the speed its network could turn it at. */
	public static BenchRun run(EngineController engine) {
		return new BenchRun(engine.sim, EngineController.engineLimit());
	}
}
