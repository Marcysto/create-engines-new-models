package com.createengines.content.refinery;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.createengines.content.condenser.CompressionCondenserBlockEntity;
import com.createengines.engine.sim.ColumnShape;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * The Compression Condensers set against a refining column, for the routes that need compression ({@code "compression": true}
 * in the recipe). A condenser counts if it touches any block of the column. Looked for now and then, not every tick, and
 * kept by the column's controller.
 */
final class CondenserLink {

	/** How often, in ticks, the column's surroundings are looked at again. */
	private static final int INTERVAL = 20;

	private final List<CompressionCondenserBlockEntity> found = new ArrayList<>();
	private int since = INTERVAL;

	/**
	 * One tick of the link for a route that needs compression: asks every condenser at the column to load its shaft while there is
	 * gas to condense, and says whether one of them is turning fast enough to do it.
	 *
	 * @param wanted whether there is feed and room for product, so compressing would make something
	 */
	boolean compress(Level level, ColumnShape.Result shape, boolean wanted) {
		if (++since >= INTERVAL) {
			since = 0;
			look(level, shape);
		}
		boolean ready = false;
		for (int i = found.size() - 1; i >= 0; i--) {
			CompressionCondenserBlockEntity unit = found.get(i);
			if (unit.isRemoved()) {
				found.remove(i);
				continue;
			}
			if (wanted)
				unit.demand();
			ready |= unit.ready();
		}
		return ready;
	}

	/** Forgets what was found, for a column that is rebuilt. */
	void reset() {
		found.clear();
		since = INTERVAL;
	}

	private void look(Level level, ColumnShape.Result shape) {
		found.clear();
		if (!shape.formed())
			return;
		Set<BlockPos> inside = new LinkedHashSet<>();
		for (int layer = 0; layer <= shape.height() + 1; layer++)
			for (int x = shape.layerX(layer); x < shape.layerX(layer) + shape.width(); x++)
				for (int z = shape.layerZ(layer); z < shape.layerZ(layer) + shape.width(); z++)
					inside.add(new BlockPos(x, shape.y() + layer, z));
		Set<BlockPos> beside = new LinkedHashSet<>();
		for (BlockPos pos : inside)
			for (Direction side : Direction.values()) {
				BlockPos next = pos.relative(side);
				if (!inside.contains(next))
					beside.add(next);
			}
		for (BlockPos pos : beside)
			if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof CompressionCondenserBlockEntity unit)
				found.add(unit);
	}
}
