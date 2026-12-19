package com.createengines.forge.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/** A neighbour's capability. NeoForge caches it; here it is looked up each time, from a loaded chunk only. */
public final class BlockCapabilityCache<T, C> {

	private final Capability<T> capability;
	private final ServerLevel level;
	private final BlockPos pos;
	private final Direction side;

	/** The last present answer and the block entity it came from: asking again each tick would allocate a LazyOptional a time. */
	private BlockEntity held;
	private LazyOptional<T> heldOptional;

	private BlockCapabilityCache(Capability<T> capability, ServerLevel level, BlockPos pos, Direction side) {
		this.capability = capability;
		this.level = level;
		this.pos = pos;
		this.side = side;
	}

	public static <T> BlockCapabilityCache<T, Direction> create(Capability<T> capability, ServerLevel level, BlockPos pos,
		Direction side) {
		return new BlockCapabilityCache<>(capability, level, pos, side);
	}

	public static <T> T get(Level level, Capability<T> capability, BlockPos pos, Direction side) {
		if (!level.isLoaded(pos))
			return null;
		BlockEntity be = level.getBlockEntity(pos);
		return be == null ? null : be.getCapability(capability, side)
			.orElse(null);
	}

	public ServerLevel level() {
		return level;
	}

	public T getCapability() {
		// Not Level.isLoaded: on 1.20.1 it allocates a little on every call
		if (level.getChunkSource()
			.getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null)
			return null;
		BlockEntity be = level.getBlockEntity(pos);
		if (be == null)
			return null;
		if (be != held || heldOptional == null || !heldOptional.isPresent()) {
			LazyOptional<T> found = be.getCapability(capability, side);
			if (!found.isPresent()) {
				held = null;
				heldOptional = null;
				return null;
			}
			held = be;
			heldOptional = found;
		}
		return heldOptional.orElse(null);
	}
}
