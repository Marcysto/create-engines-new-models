package com.createengines.engine.topology;

import java.util.List;
import java.util.function.Function;

import com.createengines.content.airflow.CarburetorBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A carburetor in a cylinder's intake mixes its fuel itself, so the head needs no injector: its missing-injector fault is dropped. */
public final class CarburettorFit {

	/** What the carburetor's venturi leaves of the intake's flow: it takes 8%. */
	public static final double FLOW = 0.92;

	private CarburettorFit() {}

	/** Whether a carburetor sits on the intake network at index {@code intake} (none if negative). */
	public static boolean in(List<EngineLayout.PortNetwork> ports, int intake, Function<BlockPos, BlockState> state) {
		if (intake >= 0)
			for (BlockPos pos : ports.get(intake)
				.sensors())
				if (state.apply(pos)
					.getBlock() instanceof CarburetorBlock)
					return true;
		return false;
	}

	static int apply(int faults, List<EngineLayout.PortNetwork> ports, int intake, Function<BlockPos, BlockState> state) {
		return in(ports, intake, state) ? faults & ~CylinderFault.NO_INJECTOR.bit() : faults;
	}
}
