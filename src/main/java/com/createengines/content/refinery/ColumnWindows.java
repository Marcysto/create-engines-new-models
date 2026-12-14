package com.createengines.content.refinery;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToIntFunction;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.sim.ColumnShape;
import com.createengines.engine.sim.WindowTint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * The sight-window colour of fluids that have no {@link WindowTint} (another mod's, or one a script made). A block state
 * cannot name a fluid, so the column's controller sends the two fluids it shows to the client, and the client paints their
 * own colours over the amber of the block state. One of these belongs to each Reboiler and Condenser.
 */
public final class ColumnWindows {

	/** A fluid's colour as ARGB, from its texture and tint. The client sets it when it starts; a server never asks. */
	public static volatile ToIntFunction<Fluid> colourOf = fluid -> WindowTint.AMBER.colour();

	/** The painted windows on this client. Read from the chunk-building threads. */
	private static final Map<BlockPos, Paint> PAINTED = new ConcurrentHashMap<>();

	private record Paint(ColumnWindows owner, int colour) {
	}

	private Fluid feed = Fluids.EMPTY;
	private Fluid product = Fluids.EMPTY;
	private final List<BlockPos> mine = new ArrayList<>();

	/** The colour painted over the window at {@code pos}, or null to leave the block state's own. */
	public static @Nullable Integer paintedAt(BlockPos pos) {
		Paint paint = PAINTED.get(pos);
		return paint == null ? null : paint.colour();
	}

	/** Server: the fluids the lit windows show, empty when dark. True when they changed and the client should be told. */
	boolean show(Fluid feed, Fluid product) {
		if (feed == this.feed && product == this.product)
			return false;
		this.feed = feed;
		this.product = product;
		return true;
	}

	void write(CompoundTag tag) {
		tag.putString("WindowFeed", BuiltInRegistries.FLUID.getKey(feed)
			.toString());
		tag.putString("WindowProduct", BuiltInRegistries.FLUID.getKey(product)
			.toString());
	}

	void read(CompoundTag tag) {
		feed = fluid(tag.getString("WindowFeed"));
		product = fluid(tag.getString("WindowProduct"));
	}

	private static Fluid fluid(String id) {
		ResourceLocation key = id.isEmpty() ? null : ResourceLocation.tryParse(id);
		return key == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(key);
	}

	/** Client: paints this column's windows, the lower half in the feed's colour and the upper half in the product's. */
	void paint(Level level, ColumnShape.Result shape, boolean controller) {
		Map<BlockPos, Paint> next = new java.util.HashMap<>();
		if (controller && shape.formed()) {
			Paint low = paintOf(feed);
			Paint high = paintOf(product);
			for (int layer = 1; layer <= shape.height(); layer++) {
				Paint paint = layer <= (shape.height() + 1) / 2 ? low : high;
				if (paint == null)
					continue;
				for (int x = shape.layerX(layer); x < shape.layerX(layer) + shape.width(); x++)
					for (int z = shape.layerZ(layer); z < shape.layerZ(layer) + shape.width(); z++)
						next.put(new BlockPos(x, shape.y() + layer, z), paint);
			}
		}
		for (BlockPos old : mine)
			if (!next.containsKey(old) && unpaint(old))
				redraw(level, old);
		mine.clear();
		next.forEach((pos, paint) -> {
			mine.add(pos);
			Paint had = PAINTED.put(pos, paint);
			if (had == null || had.colour() != paint.colour())
				redraw(level, pos);
		});
	}

	/** Forgets this column's paint, when its block entity goes. */
	void forget() {
		mine.forEach(this::unpaint);
		mine.clear();
	}

	private boolean unpaint(BlockPos pos) {
		Paint had = PAINTED.get(pos);
		return had != null && had.owner() == this && PAINTED.remove(pos, had);
	}

	private @Nullable Paint paintOf(Fluid fluid) {
		if (fluid == Fluids.EMPTY || RefiningColumns.tintOf(fluid) != WindowTint.AMBER)
			return null;
		return new Paint(this, colourOf.applyAsInt(fluid));
	}

	private static void redraw(Level level, BlockPos pos) {
		if (!level.isLoaded(pos))
			return;
		BlockState state = level.getBlockState(pos);
		level.sendBlockUpdated(pos, state, state, 2);
	}

}
