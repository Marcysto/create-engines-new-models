package com.createengines.content.pack;

import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.topology.EngineDriveline;
import com.createengines.content.blueprint.EngineAttachments;
import com.simibubi.create.content.kinetics.base.IRotate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Where a design meets the world (benchtop designer, docs/ROADMAP-3.0.md): its bounding box is the casing, and what reaches the
 * box edge is a port.
 * <ul>
 * <li><b>Fuel inlets.</b> A pipe, pump, valve or tank on the edge, open towards the outside, makes that face a fuel inlet. A
 * design with no such pipe (a blueprint of the engine's own blocks has none) takes fuel on every face, so a pack can always be
 * fuelled: the casing's own inlet. Oil and coolant go in, and used oil comes out, on every face either way.</li>
 * <li><b>The output shaft.</b> A block of the drive line whose shaft sticks out of the box. One at the end of a gear train or a chain
 * is preferred to the crank's own end; its ratio to the crank sets the speed the pack offers. A design with none offers the
 * crank's speed.</li>
 * </ul>
 * Faces are the design's own, which is the world's (a pack is not turned to the way it faces, and {@link PackUnpacker} sets it down
 * unturned).
 *
 * @param inlets the faces that take fuel
 * @param output the block of the drive line the shaft leaves from, or null if none leaves the box
 * @param face   the face of the box that shaft leaves through, or null with {@code output}
 * @param ratio  the output's speed as a multiple of the crank's, signed (1 with no output)
 */
public record PackPorts(Set<Direction> inlets, @Nullable BlockPos output, @Nullable Direction face, float ratio) {

	/**
	 * @param blocks    the design's blocks in the design level
	 * @param ratios    the drive line, as {@code GearRatios} gives it, the crank's segments included
	 * @param crankLine the crank's own segments
	 * @param members   the engine's own blocks: a cam's shaft end at the box edge is not the output
	 */
	public static PackPorts find(Level level, Collection<BlockPos> blocks, Map<BlockPos, Float> ratios, Collection<BlockPos> crankLine,
		Set<BlockPos> members) {
		BlockPos low = null;
		BlockPos high = null;
		for (BlockPos pos : blocks) {
			low = low == null ? pos : new BlockPos(Math.min(low.getX(), pos.getX()), Math.min(low.getY(), pos.getY()),
				Math.min(low.getZ(), pos.getZ()));
			high = high == null ? pos : new BlockPos(Math.max(high.getX(), pos.getX()), Math.max(high.getY(), pos.getY()),
				Math.max(high.getZ(), pos.getZ()));
		}
		if (low == null)
			return new PackPorts(EnumSet.allOf(Direction.class), null, null, 1);
		Edge box = new Edge(low, high);

		Set<Direction> inlets = EnumSet.noneOf(Direction.class);
		for (BlockPos pos : blocks) {
			BlockState state = level.getBlockState(pos);
			if (!EngineAttachments.isFluidSystem(state))
				continue;
			for (Direction side : Direction.values())
				if (box.leaves(pos, side) && EngineAttachments.opensTowards(level, pos, state, side))
					inlets.add(side);
		}
		if (inlets.isEmpty())
			inlets = EnumSet.allOf(Direction.class);

		// A shaft out of the end of the train beats the crank's own end; ties go to the lowest position, so it is the same each time
		BlockPos output = null;
		Direction face = null;
		boolean fromCrank = true;
		Comparator<BlockPos> order = Comparator.comparingLong(BlockPos::asLong);
		for (BlockPos pos : ratios.keySet()) {
			BlockState state = level.getBlockState(pos);
			boolean crank = crankLine.contains(pos);
			if (!(state.getBlock() instanceof IRotate rotate) || !crank && members.contains(pos) && !drives(state, ratios.get(pos)))
				continue;
			for (Direction side : Direction.values()) {
				if (!box.leaves(pos, side) || !rotate.hasShaftTowards(level, pos, state, side))
					continue;
				boolean better = output == null || (fromCrank && !crank) || (fromCrank == crank && order.compare(pos, output) < 0);
				if (better) {
					output = pos.immutable();
					face = side;
					fromCrank = crank;
				}
			}
		}
		return new PackPorts(inlets, output, face, output == null ? 1 : ratios.get(output));
	}

	/**
	 * A member of the engine that is its driveline, not its cam drive: a shaft, cogwheel or flywheel turning with the crank itself.
	 * A pack's shaft leaves through one as it does through the crank.
	 */
	private static boolean drives(BlockState state, float ratio) {
		return Math.abs(Math.abs(ratio) - 1) < 1e-3f && (EngineDriveline.isCarrier(state) || EngineDriveline.isFlywheel(state));
	}

	/** Whether a face is a fuel inlet. Oil and coolant go in on any face ({@link PackedFluidPort}). */
	public boolean takesFuelOn(@Nullable Direction side) {
		return side == null || inlets.contains(side);
	}

	/** The design's bounding box: a block on its edge, looking out of a face, is at a port. */
	private record Edge(BlockPos low, BlockPos high) {

		boolean leaves(BlockPos pos, Direction side) {
			BlockPos next = pos.relative(side);
			return next.getX() < low.getX() || next.getY() < low.getY() || next.getZ() < low.getZ() || next.getX() > high.getX()
				|| next.getY() > high.getY() || next.getZ() > high.getZ();
		}
	}
}
