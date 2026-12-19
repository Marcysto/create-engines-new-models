package com.createengines.engine.sim;

/** Names what a finished cycle came to, from its figures. Shared by {@link CylinderModel} and {@link Chamber}. */
final class CycleOutcome {

	private CycleOutcome() {
	}

	/** Sets {@code current.result} from what the cycle did. */
	static void settle(CycleStats current) {
		if (current.fuelInjected <= 0 && current.oilBled <= 0)
			// A MAF sensor that cut the shot to nothing did so because there was nothing to burn it with
			current.result = current.mafCut > 0 && current.freshAirAtInjection < CylinderModel.MIN_FRESH_AIR ? CycleResult.NO_AIR
				: CycleResult.NO_FUEL;
		else if (current.fuelBurned > 0)
			current.result = CycleResult.FIRED;
		else if (current.freshAirAtInjection < CylinderModel.MIN_FRESH_AIR)
			current.result = CycleResult.NO_AIR;
		else if (current.deadSparks > 0 && current.sparks == 0)
			current.result = CycleResult.NO_SPARK;
		else if (current.flameOut < 0)
			current.result = CycleResult.TOO_LEAN;
		else if (current.flameOut == 2)
			current.result = CycleResult.FOULED;
		else if (current.flameOut > 0)
			current.result = CycleResult.TOO_RICH;
		else
			current.result = CycleResult.NO_IGNITION;
	}
}
