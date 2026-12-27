package com.createengines.content.differential;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;

/**
 * One side of a summing differential fed by something that is not an engine: the load the differential puts on it for
 * what it takes ({@link LentStress}), so the output's power comes out of that network ({@link SideSupply} says how much).
 */
final class PlainDraw {

	private final BlockPos source;
	/** The block the load is on, so it can be taken off again. */
	private KineticBlockEntity on;

	PlainDraw(BlockPos source) {
		this.source = source;
	}

	static boolean sameNetwork(KineticBlockEntity one, KineticBlockEntity other) {
		return one != null && other != null && one.hasNetwork() && one.network.equals(other.network);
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
