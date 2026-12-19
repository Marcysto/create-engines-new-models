package com.createengines.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * The main build's {@code LoadedEdgeGameTests.ticking}, for the classes that wait on it: that class itself is not carried,
 * since it is about Sable, which has no 1.20.1 build.
 */
final class ChunkTicking {

	private ChunkTicking() {
	}

	static boolean ticking(ServerLevel level, BlockPos pos) {
		LevelChunk chunk = level.getChunkSource()
			.getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
		return chunk != null
			&& chunk.getFullStatus()
				.isOrAfter(FullChunkStatus.BLOCK_TICKING)
			&& level.areEntitiesLoaded(ChunkPos.asLong(pos));
	}
}
