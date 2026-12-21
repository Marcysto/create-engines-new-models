package com.createengines.content.refinery;

import java.util.ArrayList;
import java.util.List;

import com.createengines.engine.sim.ColumnShape;
import com.createengines.engine.sim.Tuning;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Catalyst Sections in a column's body, for the routes that need a catalyst bed ({@code "bed": true}). A route runs while one
 * of them still works. In the wear mode the feed that passes wears the most worn bed that still works first, so a stack of beds is
 * used one after another and a spent one can be re-packed while the next carries on.
 */
public final class BedLink {

	/** Feed, mB, that passes a bed for each step of its wear. */
	public static final int FEED_PER_STEP = 16000;

	private int carried;

	/** Whether a bed in the column's body still works. */
	public boolean ready(Level level, ColumnShape.Result shape) {
		if (!shape.formed())
			return false;
		// Asked every tick of a running route, so it stops at the first and makes no list of the body
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int layer = 1; layer <= shape.height(); layer++)
			for (int x = shape.layerX(layer); x < shape.layerX(layer) + shape.width(); x++)
				for (int z = shape.layerZ(layer); z < shape.layerZ(layer) + shape.width(); z++)
					if (level.isLoaded(at.set(x, shape.y() + layer, z)) && CatalystSectionBlock.works(level.getBlockState(at)))
						return true;
		return false;
	}

	/** Feed has passed through: in the wear mode, takes a step of wear off the most worn working bed each {@link #FEED_PER_STEP} mB. */
	public void pass(Level level, ColumnShape.Result shape, int feedUsed) {
		if (!Tuning.wearMode || feedUsed <= 0 || !shape.formed())
			return;
		carried += feedUsed;
		while (carried >= FEED_PER_STEP) {
			carried -= FEED_PER_STEP;
			BlockPos worst = null;
			int most = -1;
			for (BlockPos at : positions(shape)) {
				if (!level.isLoaded(at))
					continue;
				BlockState state = level.getBlockState(at);
				if (CatalystSectionBlock.works(state) && state.getValue(CatalystSectionBlock.WEAR) > most) {
					most = state.getValue(CatalystSectionBlock.WEAR);
					worst = at;
				}
			}
			if (worst == null)
				return;
			level.setBlock(worst, level.getBlockState(worst)
				.setValue(CatalystSectionBlock.WEAR, most + 1), 3);
		}
	}

	private static List<BlockPos> positions(ColumnShape.Result shape) {
		List<BlockPos> out = new ArrayList<>();
		for (int layer = 1; layer <= shape.height(); layer++)
			for (int x = shape.layerX(layer); x < shape.layerX(layer) + shape.width(); x++)
				for (int z = shape.layerZ(layer); z < shape.layerZ(layer) + shape.width(); z++)
					out.add(new BlockPos(x, shape.y() + layer, z));
		return out;
	}
}
