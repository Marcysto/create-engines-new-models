package com.createengines.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.createengines.api.FiringStep;
import com.createengines.engine.sim.CylinderModel;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineLayout.Cylinder;

import net.minecraft.core.BlockPos;

/**
 * A running engine's firing order with each firing's cylinder named, for whatever draws it: the API, computers, scripts and
 * the Display Link. Built on demand on the server from the cylinders themselves; the angles are the ones
 * {@link EngineSummary#firingAngles} lists, which carry no cylinder.
 */
public final class FiringReadout {

	private static final Comparator<FiringStep> IN_ORDER =
		Comparator.<FiringStep>comparingDouble(FiringStep::angle).thenComparingInt(FiringStep::cylinder);

	private FiringReadout() {
	}

	static List<FiringStep> of(EngineController engine, boolean turning) {
		EngineLayout layout = engine.layout;
		Places places = Places.of(layout);
		List<FiringStep> steps = new ArrayList<>();
		int number = 0;
		for (int i = 0; i < layout.cylinders()
			.size(); i++) {
			Cylinder placed = layout.cylinders()
				.get(i);
			// A rotor's three chambers are one housing firing, so only its first is counted
			if (placed.rotary() && placed.chamber() != 0)
				continue;
			number++;
			CylinderModel model = engine.models.get(i);
			if (model == null)
				continue;
			boolean fired = turning && model.lastCycle().result.fired();
			int line = places.line(placed.throwPos());
			int crankThrow = places.crankThrow(placed.throwPos());
			if (placed.rotary()) {
				double angle = engine.sim.direction() * placed.tdcAngle() + 180;
				double first = ((angle % 360) + 360) % 360;
				steps.add(new FiringStep(FiringWords.tenths(first), number, line, crankThrow, "rotor", true, fired));
				steps.add(new FiringStep(FiringWords.tenths(first + 360), number, line, crankThrow, "rotor", true, fired));
				continue;
			}
			if (model.isTimed()) {
				double angle = model.firingRotorAngle();
				String bank = bank(placed.throwPos(), placed.pos());
				steps.add(new FiringStep(FiringWords.tenths(angle), number, line, crankThrow, bank, false, fired));
				if (model.twoStroke())
					steps.add(new FiringStep(FiringWords.tenths(angle + 360), number, line, crankThrow, bank, false, fired));
			}
		}
		steps.sort(IN_ORDER);
		return List.copyOf(steps);
	}

	private static String bank(BlockPos crank, BlockPos cylinder) {
		return FiringWords.bank(cylinder.getX() - crank.getX(), cylinder.getY() - crank.getY(), cylinder.getZ() - crank.getZ());
	}

	/** The crank line and the throw along it of each block that carries cylinders, both counted from 1. */
	private record Places(List<BlockPos> blocks, List<int[]> numbers) {

		static Places of(EngineLayout layout) {
			Set<BlockPos> carrying = new HashSet<>();
			for (Cylinder cylinder : layout.cylinders())
				carrying.add(cylinder.throwPos());
			boolean[] starts = CrankLines.lineStarts(layout);
			List<BlockPos> blocks = new ArrayList<>();
			List<int[]> numbers = new ArrayList<>();
			int line = 1;
			int crankThrow = 0;
			for (int i = 0; i < layout.segments()
				.size(); i++) {
				EngineLayout.Segment segment = layout.segments()
					.get(i);
				if (starts[i]) {
					line++;
					crankThrow = 0;
				}
				// A throw with nothing on it still counts: the throws after it keep their place along the crank
				if (segment.isThrow() || carrying.contains(segment.pos()))
					crankThrow++;
				blocks.add(segment.pos());
				numbers.add(new int[] { line, crankThrow });
			}
			return new Places(blocks, numbers);
		}

		int line(BlockPos throwPos) {
			return find(throwPos)[0];
		}

		int crankThrow(BlockPos throwPos) {
			return find(throwPos)[1];
		}

		private int[] find(BlockPos throwPos) {
			int at = blocks.indexOf(throwPos);
			return at < 0 ? new int[] { 1, 1 } : numbers.get(at);
		}
	}
}
