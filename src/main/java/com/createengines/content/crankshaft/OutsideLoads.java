package com.createengines.content.crankshaft;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The loads other blocks put on one crank, stress per RPM, kept by the block that put each one there: two summing
 * differentials on one engine add up rather than the last to speak winning, and each can be let go on its own.
 *
 * @param <S> what names a source (its position)
 */
public final class OutsideLoads<S> {

	private final Map<S, Float> loads = new HashMap<>();
	private float total;

	/** Sets what {@code source} puts on, nothing for 0 (or a figure that is not one); whether the total changed. */
	public boolean put(S source, float load) {
		if (load > 0 && Float.isFinite(load))
			loads.put(source, load);
		else
			loads.remove(source);
		return sum();
	}

	/** Lets go of every source that no longer {@code holds}; whether the total changed. */
	public boolean retain(Predicate<? super S> holds) {
		return loads.keySet()
			.removeIf(holds.negate()) && sum();
	}

	/** What {@code source} has on, 0 for nothing. */
	public float get(S source) {
		return loads.getOrDefault(source, 0f);
	}

	public float total() {
		return total;
	}

	public boolean isEmpty() {
		return loads.isEmpty();
	}

	private boolean sum() {
		float next = 0;
		for (float load : loads.values())
			next += load;
		boolean changed = next != total;
		total = next;
		return changed;
	}
}
