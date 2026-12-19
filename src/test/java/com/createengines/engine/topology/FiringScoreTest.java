package com.createengines.engine.topology;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.createengines.engine.topology.FiringPlanner.Cylinder;

/** The score kept up to date move by move has to be the score worked out afresh. */
class FiringScoreTest {

	private static final int CYLINDERS = 24;
	private static final int THROWS = 6;

	@Test
	void movingAndUndoingAgreesWithScoringAfresh() {
		List<Cylinder> cylinders = new ArrayList<>();
		int[] leaders = new int[CYLINDERS];
		for (int i = 0; i < CYLINDERS; i++) {
			// Every third cylinder shares the lobe of the one before it, and the first two throws have split pins
			leaders[i] = i % 3 == 2 ? i - 1 : i;
			int crank = i % THROWS;
			cylinders.add(new Cylinder(crank, 90 * (i / THROWS), leaders[i], crank < 2 ? (i % 2 - 0.5) : 0));
		}
		int[] steps = new int[THROWS];
		int[] splits = new int[THROWS];
		boolean[] revolution = new boolean[CYLINDERS];
		FiringScore score = new FiringScore(cylinders, leaders, -1, steps, splits, revolution);
		Random random = new Random(1);
		for (int move = 0; move < 2000; move++) {
			double[] before = score.fireAngles();
			double costBefore = score.cost();
			int kind = random.nextInt(3);
			int index = kind == 2 ? random.nextInt(CYLINDERS / 3) * 3 : random.nextInt(THROWS);
			int[] values = kind == 0 ? steps : splits;
			int old = kind == 2 ? 0 : values[index];
			if (kind == 2) {
				revolution[index] = !revolution[index];
				score.movedRevolution(index);
			} else {
				values[index] = random.nextInt(kind == 0 ? 24 : 72);
				score.movedThrow(index);
			}
			FiringScore fresh = new FiringScore(cylinders, leaders, -1, steps, splits, revolution);
			assertArrayEquals(fresh.fireAngles(), score.fireAngles(), "move " + move);
			assertEquals(fresh.cost(), score.cost(), "move " + move);

			if (random.nextBoolean()) {
				score.undo();
				if (kind == 2)
					revolution[index] = !revolution[index];
				else
					values[index] = old;
				assertArrayEquals(before, score.fireAngles(), "undo " + move);
				assertEquals(costBefore, score.cost(), "undo " + move);
			}
		}
	}
}
