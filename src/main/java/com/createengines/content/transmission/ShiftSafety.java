package com.createengines.content.transmission;

import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * When a transmission may shift. A shift takes the box off the network and a scheduled tick puts it back; Create can only
 * detach and re-attach the blocks it can see, so with a neighbour or the source in a chunk that is not loaded (a server
 * unloading around a busy line, or loading it back after a restart) the far side keeps a speed and source from before the
 * shift and the box can come back attached to that stale side. The shift waits until all of them are loaded.
 */
public final class ShiftSafety {

	private ShiftSafety() {
	}

	/**
	 * Whether both blocks beside the box along its axis, and the block it takes its drive from, are in loaded chunks.
	 *
	 * @param source where the box takes its drive from, or null when it has none
	 */
	public static boolean lineLoaded(Predicate<BlockPos> loaded, BlockPos box, Direction.Axis axis, @Nullable BlockPos source) {
		for (Direction.AxisDirection end : Direction.AxisDirection.values())
			if (!loaded.test(box.relative(Direction.fromAxisAndDirection(axis, end))))
				return false;
		return source == null || loaded.test(source);
	}
}
