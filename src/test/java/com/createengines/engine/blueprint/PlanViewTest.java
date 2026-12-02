package com.createengines.engine.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

class PlanViewTest {

	private static Blueprint.Part part(int x, int y, int z, String block) {
		return new Blueprint.Part(x, y, z, block);
	}

	/** The picture the old drawing made: every part painted lowest first, each over the last. */
	private static Map<List<Integer>, String> painted(List<Blueprint.Part> parts) {
		List<Blueprint.Part> sorted = new ArrayList<>(parts);
		sorted.sort(Comparator.comparingInt(Blueprint.Part::y));
		Map<List<Integer>, String> picture = new HashMap<>();
		for (Blueprint.Part part : sorted)
			picture.put(List.of(part.x(), part.z()), part.block() + "@" + part.y());
		return picture;
	}

	@Test
	void theBoxIsTheBoxOfEveryPart() {
		PlanView view = PlanView.of(List.of(part(-3, 2, 5, "a"), part(4, -1, 0, "b"), part(0, 7, -2, "c")));
		assertEquals(-3, view.minX());
		assertEquals(4, view.maxX());
		assertEquals(-1, view.minY());
		assertEquals(7, view.maxY());
		assertEquals(-2, view.minZ());
		assertEquals(5, view.maxZ());
		assertEquals(8, view.spanX());
		assertEquals(8, view.spanZ());
	}

	@Test
	void aColumnShowsItsHighestPartAndNothingElse() {
		PlanView view = PlanView.of(List.of(part(0, 0, 0, "low"), part(0, 5, 0, "high"), part(0, 2, 0, "middle"), part(1, 0, 0, "side")));
		assertEquals(2, view.seen().size());
		assertTrue(view.seen().stream().anyMatch(p -> p.block().equals("high")));
		assertTrue(view.seen().stream().anyMatch(p -> p.block().equals("side")));
	}

	@Test
	void paintingTheSeenPartsGivesTheSamePictureAsPaintingEveryPart() {
		Random random = new Random(42);
		for (int round = 0; round < 200; round++) {
			Set<List<Integer>> used = new HashSet<>();
			List<Blueprint.Part> parts = new ArrayList<>();
			int count = 1 + random.nextInt(400);
			for (int i = 0; i < count; i++) {
				int x = random.nextInt(12) - 6, y = random.nextInt(9) - 4, z = random.nextInt(12) - 6;
				if (used.add(List.of(x, y, z)))
					parts.add(part(x, y, z, "b" + random.nextInt(5)));
			}
			PlanView view = PlanView.of(parts);
			assertEquals(painted(parts), painted(view.seen()), "round " + round);
			assertTrue(view.seen().size() <= parts.size());
			// Lowest first, so painting in order is painting from the bottom up
			for (int i = 1; i < view.seen().size(); i++)
				assertTrue(view.seen().get(i - 1).y() <= view.seen().get(i).y());
		}
	}

	@Test
	void theLargestBlueprintIsReducedToItsFootprint() {
		List<Blueprint.Part> parts = new ArrayList<>();
		for (int i = 0; i < Blueprint.Limits.MAX_PARTS; i++)
			parts.add(part(i % 16, i / 256, (i / 16) % 16, "create_engines:cylinder"));
		PlanView view = PlanView.of(parts);
		assertEquals(256, view.seen().size());
	}

	@Test
	void negativeAndExtremeCoordinatesDoNotShareAColumn() {
		// x and z are packed into one key: a negative z must not leak into x
		PlanView view = PlanView.of(List.of(part(1, 0, -1, "a"), part(0, 0, -1, "b"), part(-1, 0, -1, "c"), part(-1, 0, 1, "d"),
			part(127, 0, -127, "e"), part(-127, 0, 127, "f")));
		assertEquals(6, view.seen().size());
	}
}
