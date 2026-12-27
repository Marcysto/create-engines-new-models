package com.createengines.engine;

import com.createengines.content.alternator.AlternatorBlockEntity;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.topology.EngineLayout;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The alternators a dry engine turned from its batteries must not charge from: they would make back several times what
 * the starter draws. Those are the engine's own and every other on its line, which the starter's carry turns too.
 */
final class CrankedAlternators {

	private CrankedAlternators() {
	}

	/** To be said again every tick the engine is so cranked: a mark lasts no longer than that. */
	static void mark(Level level, EngineLayout layout, CrankshaftBlockEntity primary) {
		for (BlockPos pos : layout.alternators())
			if (LoadedBlocks.blockEntity(level, pos) instanceof AlternatorBlockEntity alternator)
				alternator.markBatteryCranked();
		if (!primary.hasNetwork())
			return;
		for (KineticBlockEntity member : primary.getOrCreateNetwork().members.keySet())
			if (member instanceof AlternatorBlockEntity alternator)
				alternator.markBatteryCranked();
	}
}
