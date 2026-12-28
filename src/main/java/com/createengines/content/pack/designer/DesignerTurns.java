package com.createengines.content.pack.designer;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * The ways a block can point, for turning it before it is put down: the way it would have pointed by itself, then each of the
 * others in turn. Both sides work it out, so what the screen shows is what the server places.
 */
public final class DesignerTurns {

	/** What says which way a block points, the first a block has being the one that is turned. */
	private static final List<Property<?>> WAYS = List.of(BlockStateProperties.FACING, BlockStateProperties.HORIZONTAL_FACING,
		BlockStateProperties.FACING_HOPPER, BlockStateProperties.AXIS, BlockStateProperties.HORIZONTAL_AXIS);

	private DesignerTurns() {
	}

	private static @Nullable Property<?> way(BlockState state) {
		for (Property<?> way : WAYS)
			if (state.hasProperty(way))
				return way;
		return null;
	}

	/** How many ways the block can point: 1 for one that looks the same from everywhere. */
	public static int ways(BlockState state) {
		Property<?> way = way(state);
		return way == null ? 1 : way.getPossibleValues()
			.size();
	}

	/** The block turned {@code turns} ways on from how it stands. Any number will do: it goes round. */
	public static BlockState turned(BlockState state, int turns) {
		Property<?> way = way(state);
		BlockState turned = state;
		if (way != null)
			for (int left = Math.floorMod(turns, ways(state)); left > 0; left--)
				turned = turned.cycle(way);
		return turned;
	}

	/** The block pointing the way {@code like} does, if that is one of the same kind; else as it stands. */
	public static BlockState matching(BlockState state, BlockState like) {
		Property<?> way = way(state);
		return way != null && like.is(state.getBlock()) ? pointed(state, way, like) : state;
	}

	private static <T extends Comparable<T>> BlockState pointed(BlockState state, Property<T> way, BlockState like) {
		return state.setValue(way, like.getValue(way));
	}
}
