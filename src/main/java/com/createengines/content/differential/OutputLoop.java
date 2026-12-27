package com.createengines.content.differential;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.Direction;

/**
 * Whether what one side of a summing differential could give is that differential's own output come round again: the
 * side is on the output's network, or on a network another summing differential drives from the output's, through as
 * many of them as it takes. A side like that gives nothing: a crank or shaft there would be counted twice, and two
 * differentials feeding each other would each add the other's output to their own for ever.
 */
final class OutputLoop {

	private OutputLoop() {
	}

	/** @param input the crank or shaft at one side, or null for none */
	static boolean closes(KineticBlockEntity input, SummingDifferentialBlockEntity output) {
		if (input == null)
			return false;
		Deque<KineticBlockEntity> open = new ArrayDeque<>();
		Set<Long> seen = new HashSet<>();
		open.add(input);
		while (!open.isEmpty()) {
			KineticBlockEntity next = open.pop();
			if (!next.hasNetwork() || !seen.add(next.network))
				continue;
			// A differential on a network has its output there, so what is at its sides goes into that network
			for (KineticBlockEntity member : next.getOrCreateNetwork().members.keySet()) {
				if (member == output)
					return true;
				if (member instanceof SummingDifferentialBlockEntity other)
					for (Direction.AxisDirection sign : Direction.AxisDirection.values()) {
						KineticBlockEntity behind = other.input(sign);
						if (behind != null)
							open.add(behind);
					}
			}
		}
		return false;
	}
}
