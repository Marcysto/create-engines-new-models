package com.createengines.engine.topology;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The speed of every kinetic block joined to a set of blocks, as a multiple of theirs and signed, worked out through Create's own
 * rotation propagation (the walk {@link CrankCoupling} makes) in a level where nothing is ticking: a packed engine's design.
 * A cam turning at half the crank has 0.5; one geared the other way has a negative figure.
 */
public final class GearRatios {

	private GearRatios() {
	}

	/**
	 * @param from  blocks that turn at the reference speed (1)
	 * @param limit most kinetic blocks to look through
	 * @return a ratio for each block reached, {@code from} included; empty if Create's propagation cannot be asked
	 */
	public static Map<BlockPos, Float> from(Level level, Collection<BlockPos> from, int limit) {
		Map<BlockPos, Float> ratio = new HashMap<>();
		Deque<KineticBlockEntity> queue = new ArrayDeque<>();
		for (BlockPos pos : from)
			if (level.getBlockEntity(pos) instanceof KineticBlockEntity be) {
				ratio.put(pos.immutable(), 1f);
				queue.add(be);
			}
		while (!queue.isEmpty() && ratio.size() < limit) {
			KineticBlockEntity be = queue.poll();
			float speed = ratio.get(be.getBlockPos());
			for (KineticBlockEntity next : CrankCoupling.neighbours(be)) {
				BlockPos pos = next.getBlockPos();
				if (ratio.containsKey(pos))
					continue;
				float modifier = CrankCoupling.modifier(be, next);
				if (modifier == 0)
					continue;
				ratio.put(pos.immutable(), speed * modifier);
				queue.add(next);
			}
		}
		return ratio;
	}
}
