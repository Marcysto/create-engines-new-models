package com.createengines.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Which ticks of a Ponder scene the screenshot set photographs. */
class PonderShotPlanTest {

	@Test
	void aShortSceneIsPhotographedBeforeEachKeyframeAndAtItsEnd() {
		assertEquals(List.of(99, 199, 299), PonderShotPlan.times(List.of(0, 100, 200), 300, 14));
	}

	@Test
	void aSceneWithNoKeyframesStillGetsItsLastFrame() {
		assertEquals(List.of(499), PonderShotPlan.times(List.of(), 500, 14));
	}

	@Test
	void aLongSceneIsThinnedKeepingTheFirstAndLastShots() {
		List<Integer> keys = new ArrayList<>();
		for (int i = 0; i < 30; i++)
			keys.add(i * 50);
		List<Integer> times = PonderShotPlan.times(keys, 1500, 14);
		assertEquals(8, times.size());
		assertEquals(49, times.get(0));
		assertEquals(1499, times.get(times.size() - 1));
		assertTrue(times.stream().sorted().toList().equals(times), "in order");
	}
}
