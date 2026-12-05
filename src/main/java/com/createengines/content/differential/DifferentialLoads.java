package com.createengines.content.differential;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.LoadedBlocks;
import com.createengines.engine.sim.DifferentialSplit;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a differential reads from its network. Each side's load: every member whose drive came in through one of the two
 * output faces belongs to that side, found by following its rotation sources back to the differential, the last step
 * giving the face. A side's load is the torque it asks of that output, its stress over the output's speed, which is the
 * same whatever share the side turns at, so a change of shares does not change the loads that chose it.
 * <p>
 * And whether its outputs are geared back together, which would make Create break a block as soon as the sides differ.
 */
final class DifferentialLoads {

	/** The farthest a drive is followed back; a longer chain is counted on neither side. */
	private static final int MAX_WALK = 512;
	/** The most blocks looked at for a loop between the outputs; a bigger side is taken as not looping back. */
	private static final int MAX_LOOP_SEARCH = 4096;

	/**
	 * @param left  the torque the negative output face's side asks for (stress per RPM at that face)
	 * @param right the positive face's
	 */
	record Loads(double left, double right, String note) {

		static final Loads NONE = new Loads(0, 0, "no network");
	}

	private DifferentialLoads() {
	}

	static Loads read(DifferentialBlockEntity differential, Direction.Axis outputs) {
		if (differential.getLevel() == null || !differential.hasNetwork())
			return Loads.NONE;
		KineticNetwork network = differential.getOrCreateNetwork();
		if (network == null)
			return Loads.NONE;
		Map<BlockPos, Direction> entries = new HashMap<>();
		double leftStress = 0;
		double rightStress = 0;
		int[] wheels = new int[2];
		int[] air = new int[2];
		int members = 0;
		for (Map.Entry<KineticBlockEntity, Float> member : network.members.entrySet()) {
			KineticBlockEntity be = member.getKey();
			if (be == differential || be.isRemoved() || member.getValue() == null)
				continue;
			Direction face = entry(differential, be, entries);
			if (face == null || face.getAxis() != outputs)
				continue;
			members++;
			double stress = Math.abs(member.getValue()) * Math.abs(be.getTheoreticalSpeed());
			if (!Double.isFinite(stress))
				continue;
			if (OffroadWheel.isMount(be)) {
				// A wheel in the air spins freely and asks for nothing, so an open differential would send it all the speed and
				// strand the wheel that grips. It is held like a fully braked one instead: it creeps and the grounded side drives.
				int side = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
				wheels[side]++;
				if (OffroadWheel.airborne(be)) {
					air[side]++;
					stress = Math.max(stress, DifferentialSplit.brakeStress(15, be.getTheoreticalSpeed()));
				}
				stress += DifferentialSplit.brakeStress(
					be.getLevel().getSignal(be.getBlockPos().above(), Direction.UP), be.getTheoreticalSpeed());
			}
			if (face.getAxisDirection() == Direction.AxisDirection.POSITIVE)
				rightStress += stress;
			else
				leftStress += stress;
		}
		double input = Math.abs(differential.getTheoreticalSpeed());
		DifferentialBlockEntity.Shares shares = differential.shares();
		double left = torque(leftStress, input * shares.left());
		double right = torque(rightStress, input * shares.right());
		String note = String.format(java.util.Locale.ROOT, "load L %.2f R %.2f, wheel mounts L %d (air %d) R %d (air %d), %d members",
			left, right, wheels[0], air[0], wheels[1], air[1], members);
		return new Loads(left, right, note);
	}

	private static double torque(double stress, double speed) {
		return speed > 0 && Double.isFinite(speed) ? stress / speed : 0;
	}

	/** The face a member's drive came in through, or null if it did not come through the differential. */
	private static @Nullable Direction entry(DifferentialBlockEntity differential, KineticBlockEntity member,
											 Map<BlockPos, Direction> entries) {
		BlockPos origin = differential.getBlockPos();
		List<BlockPos> path = new ArrayList<>();
		KineticBlockEntity at = member;
		Direction found = null;
		for (int steps = 0; steps < MAX_WALK && at != null; steps++) {
			BlockPos pos = at.getBlockPos();
			if (entries.containsKey(pos)) {
				found = entries.get(pos);
				break;
			}
			path.add(pos);
			BlockPos source = at.source;
			if (source == null)
				break;
			if (source.equals(origin)) {
				BlockPos d = pos.subtract(origin);
				found = Direction.fromDelta(d.getX(), d.getY(), d.getZ());
				break;
			}
			at = LoadedBlocks.blockEntity(differential.getLevel(), source) instanceof KineticBlockEntity next ? next : null;
		}
		for (BlockPos pos : path)
			entries.put(pos, found);
		return found;
	}

	/**
	 * Whether the block on one output face is connected, by any way round that does not pass through the differential, to
	 * the block on another of its shaft faces. Then the outputs cannot turn at different speeds.
	 */
	static boolean tied(DifferentialBlockEntity differential, Direction input, Direction.Axis outputs) {
		Level level = differential.getLevel();
		if (level == null)
			return false;
		BlockPos origin = differential.getBlockPos();
		Direction start = Direction.fromAxisAndDirection(outputs, Direction.AxisDirection.POSITIVE);
		Set<BlockPos> others = Set.of(origin.relative(start.getOpposite()), origin.relative(input));
		if (!(LoadedBlocks.blockEntity(level, origin.relative(start)) instanceof KineticBlockEntity first)
			|| !RotationPropagator.isConnected(differential, first))
			return false;
		Set<BlockPos> seen = new HashSet<>();
		seen.add(origin);
		seen.add(first.getBlockPos());
		ArrayDeque<KineticBlockEntity> queue = new ArrayDeque<>();
		queue.add(first);
		while (!queue.isEmpty() && seen.size() < MAX_LOOP_SEARCH) {
			KineticBlockEntity at = queue.poll();
			for (BlockPos near : neighbours(at)) {
				if (near.equals(origin) || !(LoadedBlocks.blockEntity(level, near) instanceof KineticBlockEntity next)
					|| !RotationPropagator.isConnected(at, next))
					continue;
				if (others.contains(near))
					return true;
				if (seen.add(near))
					queue.add(next);
			}
		}
		return false;
	}

	/** Where Create looks for a block's kinetic neighbours: the six beside it, and the cogs a block of its kind reaches. */
	private static List<BlockPos> neighbours(KineticBlockEntity be) {
		List<BlockPos> list = new ArrayList<>();
		BlockPos pos = be.getBlockPos();
		for (Direction d : Direction.values())
			list.add(pos.relative(d));
		BlockState state = be.getBlockState();
		if (state.getBlock() instanceof IRotate rotate)
			be.addPropagationLocations(rotate, state, list);
		return list;
	}
}
