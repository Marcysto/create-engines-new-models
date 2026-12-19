package com.createengines.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** A differential's shaft half must stand at the same angle as the plain shaft Create draws beside it. */
class DifferentialShaftTurnTest {

	@Test
	void halfKeepsInLineWithANeighbourAtAShareOfTheSpeed() {
		for (float share : new float[] {0.37f, 0.5f, -1.6f, 1f})
			for (float time = 0; time < 5000; time += 97.3f) {
				float speed = 64 * share;
				double neighbour = Math.toRadians(time * speed * 3f / 10);
				double half = DifferentialGears.turned(time, speed);
				assertEquals(Math.cos(neighbour), Math.cos(half), 1e-3);
				assertEquals(Math.sin(neighbour), Math.sin(half), 1e-3);
			}
	}
}
