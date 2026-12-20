package com.createengines.content.differential;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.createengines.compat.sable.SableCompat;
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
	 * @param left  the torque output A's side asks for (stress per RPM at that face)
	 * @param right output B's
	 * @param mounts the Offroad wheel mounts on either side, for the differential to watch between looks
	 * @param groundLeft  how fast the wheels on output A's side roll along the ground, blocks a second, or NaN when not known (no
	 *                    moving structure, or a wheel in the air or braked, which the loads must decide)
	 * @param groundRight output B's
	 */
	record Loads(double left, double right, List<KineticBlockEntity> mounts, double groundLeft, double groundRight) {

		static final Loads NONE = new Loads(0, 0, List.of(), Double.NaN, Double.NaN);
	}

	/** How far a wheel sits beyond its mount, blocks: the tyre's plane, which is where the ground speed is taken. */
	private static final double WHEEL_REACH = 0.75;

	private DifferentialLoads() {
	}

	static Loads read(DifferentialBlockEntity differential) {
		if (differential.getLevel() == null || !differential.hasNetwork())
			return Loads.NONE;
		KineticNetwork network = differential.getOrCreateNetwork();
		if (network == null)
			return Loads.NONE;
		Map<BlockPos, Direction> entries = new HashMap<>();
		double leftStress = 0;
		double rightStress = 0;
		List<KineticBlockEntity> mounts = new ArrayList<>();
		double leftGround = 0;
		double rightGround = 0;
		int leftWheels = 0;
		int rightWheels = 0;
		boolean groundKnown = true;
		for (Map.Entry<KineticBlockEntity, Float> member : network.members.entrySet()) {
			KineticBlockEntity be = member.getKey();
			if (be == differential || be.isRemoved() || member.getValue() == null)
				continue;
			Direction face = entry(differential, be, entries);
			if (face != differential.outputA() && face != differential.outputB())
				continue;
			double stress = Math.abs(member.getValue()) * Math.abs(be.getTheoreticalSpeed());
			if (!Double.isFinite(stress))
				continue;
			if (OffroadWheel.isMount(be)) {
				mounts.add(be);
				// Held back or hanging, a wheel does not roll with the ground, so the loads decide for the whole axle
				double rolling = be.getLevel().getSignal(be.getBlockPos().above(), Direction.UP) > 0 || OffroadWheel.airborne(be)
					? Double.NaN
					: SableCompat.rollSpeed(be, face, OffroadWheel.yaw(be), WHEEL_REACH);
				if (Double.isNaN(rolling))
					groundKnown = false;
				else if (face == differential.outputB()) {
					rightGround += rolling;
					rightWheels++;
				} else {
					leftGround += rolling;
					leftWheels++;
				}
				// A wheel in the air spins freely and asks for nothing, so an open differential would send it all the speed and
				// strand the wheel that grips. It is held down hard instead: it creeps and the grounded side drives.
				if (OffroadWheel.airborne(be)) {
					stress = DifferentialSplit.airborneStress(stress, be.getTheoreticalSpeed());
				}
				stress += DifferentialSplit.brakeStress(
					be.getLevel().getSignal(be.getBlockPos().above(), Direction.UP), be.getTheoreticalSpeed());
			}
			if (face == differential.outputB())
				rightStress += stress;
			else
				leftStress += stress;
		}
		double input = Math.abs(differential.getTheoreticalSpeed());
		DifferentialBlockEntity.Shares shares = differential.shares();
		double left = torque(leftStress, input * shares.left());
		double right = torque(rightStress, input * shares.right());
		boolean ground = groundKnown && leftWheels > 0 && rightWheels > 0;
		return new Loads(left, right, mounts, ground ? leftGround / leftWheels : Double.NaN,
			ground ? rightGround / rightWheels : Double.NaN);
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
	 * the block on another of its shaft faces. Then the outputs cannot turn at shares of their own: each is fixed to the
	 * other, or to the input.
	 */
	static boolean tied(DifferentialBlockEntity differential) {
		BlockPos origin = differential.getBlockPos();
		BlockPos input = origin.relative(differential.input());
		return reaches(differential, differential.outputB(), Set.of(origin.relative(differential.outputA()), input))
			|| reaches(differential, differential.outputA(), Set.of(input));
	}

	/** Whether the drive from one face of the differential gets round to any of {@code others}. */
	private static boolean reaches(DifferentialBlockEntity differential, Direction start, Set<BlockPos> others) {
		Level level = differential.getLevel();
		if (level == null)
			return false;
		BlockPos origin = differential.getBlockPos();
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
