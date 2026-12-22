package com.createengines.engine;

/**
 * What the tests read from an engine's simulation that the controller does not offer: kept out of {@link EngineController},
 * which is at its size cap.
 */
public final class EngineAirProbe {

	private EngineAirProbe() {
	}

	/** How thick the air the engine breathes is right now (1 at sea level), as the world around it says. */
	public static double ambientDensity(EngineController controller) {
		return controller.sim.ambientDensity();
	}
}
