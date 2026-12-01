package com.createengines.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.EnumSet;

import org.junit.jupiter.api.Test;

/** An engine that is stalled, split or broken stands still, and every other state turns the crank. */
class EngineStateTest {

	@Test
	void onlyAnEngineThatIsWholeAndMovingTurns() {
		EnumSet<EngineState> turning = EnumSet.noneOf(EngineState.class);
		Arrays.stream(EngineState.values())
			.filter(EngineState::turning)
			.forEach(turning::add);
		assertEquals(EnumSet.of(EngineState.CRANKING, EngineState.COASTING, EngineState.RUNNING, EngineState.OVERLOADED), turning);
	}
}
