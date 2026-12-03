package com.createengines.engine.topology;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.createengines.config.CEConfig;
import com.createengines.content.flywheel.CastFlywheelBlock;
import com.createengines.content.flywheel.DataFlywheelBlock;
import com.createengines.content.flywheel.DualMassFlywheelBlock;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The plain shafts and cogwheels that turn with an engine's crankshaft one to one, and the flywheels on them: the
 * engine's driveline. A flywheel there adds its mass to the engine wherever it sits, and an alternator touching any block
 * of it belongs to the engine, as one touching the crankshaft does.
 * <p>
 * The walk follows the connections Create itself propagates rotation along (see {@link CrankCoupling}), from the
 * crankshaft blocks, and goes on only through Create's shafts and cogwheels (small or large, bare or encased) and
 * flywheels, and only while they turn at exactly the crank's speed, either way. A gearbox, chain drive, belt, clutch or
 * gear-up stops it, and so does any other kind of block: a starter is not reached through it, and only counts on the
 * crankshaft itself.
 */
final class EngineDriveline {

	/** Most kinetic blocks one walk looks through, crankshaft blocks included. */
	static final int MAX_WALK = 64;
	/** How close to exactly one a speed ratio has to be to count. */
	private static final float TOLERANCE = 1e-3f;

	/**
	 * @param carriers  the shafts and cogwheels found, in the order found
	 * @param flywheels the flywheels found, in the order found
	 */
	record Found(Set<BlockPos> carriers, Set<BlockPos> flywheels) {
	}

	private EngineDriveline() {
	}

	/** Whether {@code state} is a plain Create shaft or cogwheel, bare or in any casing. */
	static boolean isCarrier(BlockState state) {
		return AllBlocks.SHAFT.has(state) || AllBlocks.COGWHEEL.has(state) || AllBlocks.LARGE_COGWHEEL.has(state)
			|| state.getBlock() instanceof EncasedShaftBlock || state.getBlock() instanceof EncasedCogwheelBlock;
	}

	/** Whether {@code state} is a flywheel the engine takes the mass of: Create's, or one of this mod's or a pack's. */
	static boolean isFlywheel(BlockState state) {
		return AllBlocks.FLYWHEEL.has(state) || state.getBlock() instanceof CastFlywheelBlock;
	}

	/**
	 * Adds the masses of the flywheel {@code state} at {@code pos} to {@code sums} (joined inertia, isolated inertia,
	 * isolated inertia weighted by resonance), or returns false if it is no flywheel.
	 */
	static boolean addMass(Level level, BlockState state, BlockPos pos, double[] sums) {
		if (AllBlocks.FLYWHEEL.has(state))
			sums[0] += CEConfig.FLYWHEEL_INERTIA.get();
		else if (state.getBlock() instanceof DualMassFlywheelBlock) {
			// The spring-pack dial scales the secondary mass and where it resonates; its middle setting scales by exactly 1
			int setting = level.getBlockEntity(pos) instanceof com.createengines.content.flywheel.CastFlywheelBlockEntity be
				? be.springPackSetting() : com.createengines.engine.sim.SpringPack.DEFAULT_SETTING;
			double secondary = CEConfig.DUAL_MASS_SECONDARY_INERTIA.get() * com.createengines.engine.sim.SpringPack.massFactor(setting);
			sums[0] += CEConfig.DUAL_MASS_PRIMARY_INERTIA.get();
			sums[1] += secondary;
			sums[2] += secondary * com.createengines.engine.sim.SpringPack.resonanceFactor(setting);
		} else if (state.getBlock() instanceof DataFlywheelBlock own) {
			// A flywheel of a pack's or an addon's own: the masses its data map entry names, none if it names none
			com.createengines.engine.FlywheelSpec spec = com.createengines.registry.CEDataMaps.flywheel(own);
			sums[0] += spec.primaryInertia();
			sums[1] += spec.secondaryInertia();
			sums[2] += spec.secondaryInertia();
		} else if (state.getBlock() instanceof CastFlywheelBlock)
			sums[0] += CEConfig.CAST_FLYWHEEL_INERTIA.get();
		else
			return false;
		return true;
	}

	/** The driveline of the crankshaft blocks {@code crank}, which turn at the reference speed. */
	static Found find(Level level, Collection<BlockPos> crank) {
		Set<BlockPos> carriers = new LinkedHashSet<>();
		Set<BlockPos> flywheels = new LinkedHashSet<>();
		Map<BlockPos, Float> ratio = new HashMap<>();
		Deque<KineticBlockEntity> queue = new ArrayDeque<>();
		for (BlockPos pos : crank)
			if (level.getBlockEntity(pos) instanceof KineticBlockEntity be) {
				ratio.put(pos.immutable(), 1f);
				queue.add(be);
			}

		while (!queue.isEmpty() && ratio.size() < MAX_WALK) {
			KineticBlockEntity be = queue.poll();
			float speed = ratio.get(be.getBlockPos());
			if (!CrankCoupling.surroundingsLoaded(level, be.getBlockPos()))
				continue;
			for (KineticBlockEntity next : CrankCoupling.neighbours(be)) {
				BlockPos pos = next.getBlockPos()
					.immutable();
				if (ratio.containsKey(pos))
					continue;
				float to = speed * CrankCoupling.modifier(be, next);
				if (Math.abs(Math.abs(to) - 1) > TOLERANCE)
					continue;
				BlockState state = level.getBlockState(pos);
				if (isCarrier(state))
					carriers.add(pos);
				else if (isFlywheel(state))
					flywheels.add(pos);
				else
					continue;
				ratio.put(pos, to);
				queue.add(next);
			}
		}
		return new Found(carriers, flywheels);
	}
}
