package com.createengines.engine;

import java.util.List;

import com.createengines.content.airflow.ExhaustManifoldBlock;
import com.createengines.content.airflow.HiFlowManifoldBlockEntity;
import com.createengines.content.airflow.PlainManifoldBlock;
import com.createengines.content.airflow.PortKind;
import com.createengines.engine.sim.CylinderModel;
import com.createengines.engine.sim.EngineSimulation;
import com.createengines.engine.sim.ManifoldHeat;
import com.createengines.engine.sim.PipeBore;
import com.createengines.engine.topology.EngineLayout;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * What an engine's plain pipes show (2.8): the faint glow of an exhaust run carrying more heat than its pipes take
 * ({@link ManifoldHeat}), and on a Hi-flow pipe's goggles how wide its run is, which side holds the engine back and how hot
 * the run is. Only looks: nothing here feeds back into the engine.
 */
final class ManifoldReadings {

	/** The two sides count as even within this share of each other. */
	static final double EVEN = 0.02;

	private final EngineController engine;
	/** Per port: the heat a second per head its exhaust carries, smoothed. */
	private double[] heat;
	/** Per port: whether its thin and its wide pipes glow now, or -1 before the first look. */
	private byte[] thinHot;
	private byte[] wideHot;

	ManifoldReadings(EngineController engine) {
		this.engine = engine;
	}

	void read(Level level) {
		List<EngineLayout.PortNetwork> ports = engine.layout.ports();
		if (heat == null) {
			heat = new double[ports.size()];
			thinHot = new byte[ports.size()];
			wideHot = new byte[ports.size()];
			java.util.Arrays.fill(thinHot, (byte) -1);
			java.util.Arrays.fill(wideHot, (byte) -1);
		}
		boolean running = !engine.sim.isStopped();
		for (int port = 0; port < ports.size(); port++) {
			EngineLayout.PortNetwork network = ports.get(port);
			if (network.pipes()
				.isEmpty())
				continue;
			boolean exhaust = network.kind() == PortKind.EXHAUST;
			if (exhaust) {
				double perHead = running ? exhaustHeat(port) / EngineSimulation.TICK / Math.max(1, network.heads()) : 0;
				heat[port] += (perHead - heat[port]) * ManifoldHeat.SMOOTHING;
				boolean thin = ManifoldHeat.hot(heat[port], false, thinHot[port] == 1);
				boolean wide = ManifoldHeat.hot(heat[port], true, wideHot[port] == 1);
				if (thinHot[port] != (thin ? 1 : 0) || wideHot[port] != (wide ? 1 : 0)) {
					thinHot[port] = (byte) (thin ? 1 : 0);
					wideHot[port] = (byte) (wide ? 1 : 0);
					for (BlockPos pos : network.pipes())
						ExhaustManifoldBlock.setHot(level, pos, isWide(level, pos) ? wide : thin);
				}
			}
			PipeBore bore = network.bore();
			if (!bore.wide())
				continue;
			HiFlowManifoldBlockEntity.Reading reading = new HiFlowManifoldBlockEntity.Reading(
				(int) Math.round((bore.capacity() - 1) * 100), (int) Math.round(bore.lowSpeedLoss() * 100), limitingSide(port, exhaust),
				exhaust ? (int) Math.round(ManifoldHeat.load(heat[port], true) * 100) : -1);
			for (BlockPos pos : network.pipes())
				if (LoadedBlocks.blockEntity(level, pos) instanceof HiFlowManifoldBlockEntity be)
					be.reading(reading);
		}
	}

	/** Puts out the glow on every exhaust pipe of an engine that is no longer being run. */
	void cool(Level level) {
		if (heat == null)
			return;
		List<EngineLayout.PortNetwork> ports = engine.layout.ports();
		for (int port = 0; port < ports.size(); port++) {
			heat[port] = 0;
			if (thinHot[port] == 0 && wideHot[port] == 0)
				continue;
			thinHot[port] = 0;
			wideHot[port] = 0;
			for (BlockPos pos : ports.get(port)
				.pipes())
				ExhaustManifoldBlock.setHot(level, pos, false);
		}
	}

	private double exhaustHeat(int port) {
		double sum = 0;
		for (int i = 0; i < engine.models.size(); i++) {
			CylinderModel model = engine.models.get(i);
			if (model != null && engine.layout.cylinders()
				.get(i)
				.exhaust() == port)
				sum += model.exhaustHeatLastTick();
		}
		return sum;
	}

	/** Whether this run or the other side of the cylinders it serves has the less room to breathe, before any throttle. */
	private int limitingSide(int port, boolean exhaust) {
		double ratio = 0;
		int counted = 0;
		for (EngineLayout.Cylinder cylinder : engine.layout.cylinders()) {
			int mine = exhaust ? cylinder.exhaust() : cylinder.intake();
			int other = exhaust ? cylinder.intake() : cylinder.exhaust();
			if (mine != port || other < 0)
				continue;
			ratio += ratio(engine.flow(port), engine.flow(other));
			counted++;
		}
		return side(counted == 0 ? 1 : ratio / counted);
	}

	/** This run's room over the other side's; a side with no room at all (every opening blocked) is the one holding back. */
	private static double ratio(double mine, double other) {
		if (other > 0)
			return mine / other;
		return mine > 0 ? 2 : 1;
	}

	/** The limiting side from this run's room over the other side's. */
	static int side(double ratio) {
		if (ratio < 1 - EVEN)
			return HiFlowManifoldBlockEntity.THIS_SIDE;
		if (ratio > 1 + EVEN)
			return HiFlowManifoldBlockEntity.OTHER_SIDE;
		return HiFlowManifoldBlockEntity.BALANCED;
	}

	private static boolean isWide(Level level, BlockPos pos) {
		return level.isLoaded(pos) && level.getBlockState(pos)
			.getBlock() instanceof PlainManifoldBlock pipe && pipe.wide();
	}
}
