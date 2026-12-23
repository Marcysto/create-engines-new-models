package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The swing of a cycle counts only the steps of that cycle, never what an earlier, longer cycle left in the buffers. */
class SwingTrackerEdgesTest {

	@Test
	void aShorterCycleAfterALongerOneIgnoresTheOldSteps() {
		SwingTracker tracker = new SwingTracker();
		double[] work = {1, 5, -3, 2, 7, -4, 1, 3};
		for (double w : work)
			tracker.add(w, Math.PI / 2);
		// A second cycle of two long steps: excess 3 - 2 = 1 after the first, 0 at the end
		tracker.add(3, 2 * Math.PI);
		tracker.add(1, 2 * Math.PI);
		assertEquals(1, tracker.result(), 1e-9);
	}
}
