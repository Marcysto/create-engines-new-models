package com.createengines.engine;

import java.util.List;

import com.createengines.engine.sim.Torsion;
import com.createengines.engine.topology.EngineLayout;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * An engine's crank blocks as lines, for {@link Torsion}. The scanner lists them line by line, and a line is unbroken, so a
 * block that is not the next one along the axis from the one before it begins a new line.
 */
final class CrankLines {

	/** How many throws sit on each of the engine's crank lines. */
	static int[] throwsPerLine(EngineLayout layout) {
		return Torsion.throwsPerLine(throwFlags(layout), lineStarts(layout));
	}

	/** What each line's throws count for towards flex, by their kinds. */
	static double[] weights(EngineLayout layout) {
		List<EngineLayout.Segment> segments = layout.segments();
		double[] flex = new double[segments.size()];
		for (int i = 0; i < flex.length; i++)
			flex[i] = segments.get(i)
				.type().flex;
		return Torsion.weightPerLine(throwFlags(layout), lineStarts(layout), flex);
	}

	/** What the kind of the throw at {@code throwPos} adds to a cylinder's friction; nothing for a rotor's eccentric. */
	static double friction(EngineLayout layout, BlockPos throwPos) {
		for (EngineLayout.Segment segment : layout.segments())
			if (segment.pos()
				.equals(throwPos))
				return segment.type().friction;
		return 0;
	}

	/** Gives a cylinder what the kind of its throw adds: friction, and the ripple the counterweights cancel. */
	static void fit(com.createengines.engine.sim.CylinderModel model, EngineLayout layout, BlockPos throwPos) {
		model.throwFriction = friction(layout, throwPos);
		model.throwRippleCut = rippleCut(layout, throwPos);
	}

	/** The share of its cylinder's ripple the counterweights of the throw at {@code throwPos} cancel; nothing for a rotor's eccentric. */
	static double rippleCut(EngineLayout layout, BlockPos throwPos) {
		for (EngineLayout.Segment segment : layout.segments())
			if (segment.pos()
				.equals(throwPos))
				return segment.type().rippleCut;
		return 0;
	}

	private static boolean[] throwFlags(EngineLayout layout) {
		List<EngineLayout.Segment> segments = layout.segments();
		boolean[] isThrow = new boolean[segments.size()];
		for (int i = 0; i < isThrow.length; i++)
			isThrow[i] = segments.get(i)
				.isThrow();
		return isThrow;
	}

	private static boolean[] lineStarts(EngineLayout layout) {
		List<EngineLayout.Segment> segments = layout.segments();
		boolean[] startsLine = new boolean[segments.size()];
		Direction up = Direction.fromAxisAndDirection(layout.axis(), Direction.AxisDirection.POSITIVE);
		for (int i = 1; i < startsLine.length; i++) {
			BlockPos before = segments.get(i - 1)
				.pos();
			BlockPos here = segments.get(i)
				.pos();
			startsLine[i] = !before.relative(up)
				.equals(here) && !before.relative(up.getOpposite())
					.equals(here);
		}
		return startsLine;
	}

	private CrankLines() {
	}
}
