package com.createengines.engine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Where an engine really is when its blocks live somewhere else: a packed engine's design level is a far-off cell that no
 * biome, height or pollution belongs to, so the pack names the block it stands in. Everything an engine reads from the world
 * around it (air thickness, the biome's warmth, the air at its intakes, where its exhaust goes) is read here instead. An
 * engine built in the world has no anchor and reads its own position, as always. The anchor also carries the pack's
 * {@link EngineScale}.
 */
public record EngineAnchor(Level level, BlockPos pos, EngineScale scale) {

	/** An anchor with no scaling: the engine is full size. */
	public EngineAnchor(Level level, BlockPos pos) {
		this(level, pos, EngineScale.FULL);
	}
}
