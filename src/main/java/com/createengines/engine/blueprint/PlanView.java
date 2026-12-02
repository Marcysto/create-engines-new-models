package com.createengines.engine.blueprint;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A blueprint seen from above, worked out once: the box it fills and, for each column, the part that is seen (the highest).
 * The drafting sheet and the framed drawing paint the plan from the lowest block up, each over the last, so only the top of a
 * column ever shows; drawing the rest was wasted work, repeated every frame by every frame on a wall. Painting {@link #seen} in
 * order gives the same picture as painting every part in height order. Plain Java, so it is tested without a game.
 *
 * @param minX  lowest x of any part
 * @param maxX  highest x
 * @param minY  lowest y
 * @param maxY  highest y
 * @param minZ  lowest z
 * @param maxZ  highest z
 * @param seen  one part per column, lowest first
 */
public record PlanView(int minX, int maxX, int minY, int maxY, int minZ, int maxZ, List<Blueprint.Part> seen) {

	/** The plan of the blueprint's parts. A blueprint always has at least one part. */
	public static PlanView of(List<Blueprint.Part> parts) {
		int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
		int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
		Map<Long, Blueprint.Part> top = new HashMap<>();
		for (Blueprint.Part part : parts) {
			minX = Math.min(minX, part.x());
			maxX = Math.max(maxX, part.x());
			minY = Math.min(minY, part.y());
			maxY = Math.max(maxY, part.y());
			minZ = Math.min(minZ, part.z());
			maxZ = Math.max(maxZ, part.z());
			top.merge(((long) part.x() << 32) ^ (part.z() & 0xFFFFFFFFL), part, (a, b) -> b.y() >= a.y() ? b : a);
		}
		List<Blueprint.Part> seen = new ArrayList<>(top.values());
		// Lowest first, then by place, so the order never depends on the map
		seen.sort(Comparator.comparingInt(Blueprint.Part::y)
			.thenComparingInt(Blueprint.Part::z)
			.thenComparingInt(Blueprint.Part::x));
		return new PlanView(minX, maxX, minY, maxY, minZ, maxZ, List.copyOf(seen));
	}

	/** Blocks across, east to west. */
	public int spanX() {
		return maxX - minX + 1;
	}

	/** Blocks down the sheet, north to south. */
	public int spanZ() {
		return maxZ - minZ + 1;
	}
}
