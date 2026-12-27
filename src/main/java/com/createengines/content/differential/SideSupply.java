package com.createengines.content.differential;

import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;

/**
 * What each side of a summing differential has to give, stress per RPM: what its network is not already using. An engine
 * offers its rating less whatever else draws on its line (its own machines, an alternator, another differential), so
 * nothing is handed out twice. A line carried only by a battery starter has nothing to give, and a side the output is
 * wired back into has nothing of its own ({@link OutputLoop}).
 */
final class SideSupply {

	/** Kept off what is left of a network others draw on, so that rounding cannot overstress one drawn to its limit. */
	private static final float MARGIN = 0.999f;
	/** Stress, SU, that others may seem to draw by rounding alone. */
	private static final float ROUNDING = 0.01f;

	private SideSupply() {
	}

	/**
	 * A side's network as this differential finds it.
	 *
	 * @param free   what it has for this differential, SU, its own draw on it included
	 * @param shared whether anything else draws on it, or a starter's carry is part of its capacity
	 */
	private record Room(float free, boolean shared) {
	}

	/** What sides {@code a} and {@code b} (the crank or shaft at each, or null) can give. */
	static float[] read(SummingDifferentialBlockEntity diff, KineticBlockEntity a, KineticBlockEntity b) {
		float[] offered = {side(diff, a, b), side(diff, b, a)};
		// Two engines on one line that something else draws on too: what is left is for the two of them together
		if (a != b && a instanceof CrankshaftBlockEntity && b instanceof CrankshaftBlockEntity && PlainDraw.sameNetwork(a, b)) {
			Room room = room(diff.getBlockPos(), a, b);
			float asked = offered[0] * speed(a) + offered[1] * speed(b);
			if (room.shared && asked > room.free) {
				float scale = Math.max(0, room.free) * MARGIN / asked;
				offered[0] *= scale;
				offered[1] *= scale;
			}
		}
		return offered;
	}

	private static float side(SummingDifferentialBlockEntity diff, KineticBlockEntity input, KineticBlockEntity other) {
		if (input == null || OutputLoop.closes(input, diff))
			return 0;
		boolean turning = input.hasNetwork() && speed(input) != 0;
		if (input instanceof CrankshaftBlockEntity crank) {
			float rated = crank.publishedCapacity();
			if (!turning)
				return rated;
			Room room = room(diff.getBlockPos(), input, other);
			return room.shared ? Math.min(rated, Math.max(0, room.free) * MARGIN / speed(input)) : rated;
		}
		// No load can be put on anything else, and what cannot be charged for would be power from nothing
		if (!(input instanceof LentStress) || !turning)
			return 0;
		return Math.max(0, room(diff.getBlockPos(), input, other).free) * MARGIN / speed(input);
	}

	private static Room room(BlockPos diff, KineticBlockEntity input, KineticBlockEntity other) {
		KineticNetwork network = input.getOrCreateNetwork();
		float carried = 0;
		for (KineticBlockEntity source : network.sources.keySet())
			if (source instanceof CrankshaftBlockEntity crank && crank.lendsCarry())
				carried += crank.publishedCapacity() * Math.abs(crank.getGeneratedSpeed());
		// The other side's draw is this differential's own too, when it is on the same line
		float own = own(diff, input) + (other != input && PlainDraw.sameNetwork(input, other) ? own(diff, other) : 0);
		float stress = network.calculateStress();
		return new Room(network.calculateCapacity() - carried - stress + own, carried > 0 || stress - own > ROUNDING);
	}

	/** The stress this differential's load on {@code block} comes to now. */
	private static float own(BlockPos diff, KineticBlockEntity block) {
		float load = block instanceof LentStress lent ? lent.createEngines$lent(diff) : 0;
		if (block instanceof CrankshaftBlockEntity crank)
			load += crank.outsideLoadFrom(diff);
		return load * speed(block);
	}

	private static float speed(KineticBlockEntity block) {
		return Math.abs(block.getTheoreticalSpeed());
	}
}
