package com.createengines.engine;

import com.createengines.content.airflow.ThrottleBlockEntity;
import com.createengines.content.turbo.TurbochargerBlockEntity;
import com.createengines.engine.sim.CylinderModel;
import com.createengines.engine.sim.FuelSpec;
import com.createengines.engine.sim.TurboWear;
import com.createengines.engine.sim.Turbocharger;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.registry.CEDataMaps;
import com.createengines.registry.CEFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The wear mode's leaking turbo seals on a running engine: oil goes into the air each leaking turbo's compressor feeds, and the
 * compression cylinders on that run burn it as fuel that no rack, governor or sensor meters. What stops it is the air (the intake
 * broken or blocked, or a Throttle shut to its smallest idle stop), the oil running out, or a new turbocharger.
 */
final class SealLeaks {

	private SealLeaks() {
	}

	/** Run every tick, after the throttles have set what each cylinder breathes. */
	static void apply(Level level, EngineController engine) {
		for (int i = 0, n = engine.models.size(); i < n; i++) {
			CylinderModel model = engine.models.get(i);
			if (model != null)
				model.sealLeak = 0;
		}
		for (int t = 0, n = engine.turbos.size(); t < n; t++) {
			EngineLayout.Turbo placed = engine.layout.turbos()
				.get(t);
			if (placed.intake() < 0 || !(LoadedBlocks.blockEntity(level, placed.pos()) instanceof TurbochargerBlockEntity be)
				|| !be.showsSealLeak())
				continue;
			Turbocharger turbo = engine.turbos.get(t);
			double share = TurboWear.leakShare(be.wear(), turbo.boost());
			boolean shut = shut(level, engine, placed.intake());
			// The source fluid: the data map names it, and the flowing one has no fuel entry
			FuelSpec oil = CEDataMaps.fuel(CEFluids.USED_OIL.get()
				.getSource());
			for (int i = 0, m = engine.models.size(); i < m; i++) {
				CylinderModel model = engine.models.get(i);
				if (model == null || engine.layout.cylinders()
					.get(i)
					.intake() != placed.intake())
					continue;
				model.sealLeak += share;
				model.sealOil = engine.oilSupply;
				model.sealFuel = oil;
				if (shut)
					model.intakeFactor = 0;
			}
		}
	}

	/**
	 * Whether a Throttle on this intake is as far shut as its idle stop goes. It never closes all the way (an engine has to idle), but a
	 * runaway is stopped by choking it, so on a leaking engine that last crack counts as shut.
	 */
	private static boolean shut(Level level, EngineController engine, int port) {
		double closed = ThrottleBlockEntity.minIdle() * ThrottleBlockEntity.IDLE_STEP / 100d;
		for (BlockPos pos : engine.layout.ports()
			.get(port)
			.throttles())
			if (LoadedBlocks.blockEntity(level, pos) instanceof ThrottleBlockEntity throttle && throttle.opening() <= closed + 1e-9)
				return true;
		return false;
	}
}
