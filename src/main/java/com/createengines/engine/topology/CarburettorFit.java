package com.createengines.engine.topology;

import java.util.List;
import java.util.function.Function;

import com.createengines.content.airflow.CarburetorBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A carburetor in a cylinder's intake mixes its fuel itself, so the head needs no injector: its missing-injector fault is dropped. */
final class CarburettorFit {

	private CarburettorFit() {}

	static int apply(int faults, List<EngineLayout.PortNetwork> ports, int intake, Function<BlockPos, BlockState> state) {
		if (intake >= 0)
			for (BlockPos pos : ports.get(intake)
				.sensors())
				if (state.apply(pos)
					.getBlock() instanceof CarburetorBlock)
					return faults & ~CylinderFault.NO_INJECTOR.bit();
		return faults;
	}
}
