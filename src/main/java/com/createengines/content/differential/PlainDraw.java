package com.createengines.content.differential;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;

/**
 * One side of a summing differential fed by something that is not an engine: how much its network can spare, and the load
 * the differential puts on it for what it takes ({@link LentStress}), so the output's power comes out of that network.
 */
final class PlainDraw {

	/** Kept off the spare, so that rounding cannot overstress a network drawn to its limit. */
	private static final float MARGIN = 0.999f;

	private final BlockPos source;
	/** The block the load is on, so it can be taken off again. */
	private KineticBlockEntity on;

	PlainDraw(BlockPos source) {
		this.source = source;
	}

	static boolean sameNetwork(KineticBlockEntity one, KineticBlockEntity other) {
		return one != null && other != null && one.hasNetwork() && one.network.equals(other.network);
	}

	/**
	 * What {@code plain}'s network can spare, stress per RPM of its speed: its capacity less what others put on it. 0 where
	 * no load can be put on it, as that would be power from nothing.
	 *
	 * @param sharing the other side's plain input if it is on the same network, whose load is this block's own too
	 */
	float spare(KineticBlockEntity plain, KineticBlockEntity sharing) {
		if (!(plain instanceof LentStress) || !plain.hasNetwork() || plain.getTheoreticalSpeed() == 0)
			return 0;
		var network = plain.getOrCreateNetwork();
		float free = network.calculateCapacity() - network.calculateStress() + own(plain) + own(sharing);
		return Math.max(0, free) * MARGIN / Math.abs(plain.getTheoreticalSpeed());
	}

	/** The stress this block's load on {@code plain} comes to now. */
	private float own(KineticBlockEntity plain) {
		return plain instanceof LentStress lent ? lent.createEngines$lent(source) * Math.abs(plain.getTheoreticalSpeed()) : 0;
	}

	/** Puts {@code load}, stress per RPM, on {@code plain} (null for none), taking it off where it was before. */
	void put(KineticBlockEntity plain, float load) {
		if (on != plain)
			set(on, 0);
		on = plain;
		set(plain, load);
	}

	private void set(KineticBlockEntity kinetic, float load) {
		if (kinetic instanceof LentStress lent && lent.createEngines$lend(source, load) && !kinetic.isRemoved()
			&& kinetic.hasNetwork())
			kinetic.getOrCreateNetwork()
				.updateStress();
	}
}
