package com.createengines.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/**
 * A new structure's chunk ticks no block entity until its entity data has loaded, which happens off the server thread, while
 * the game test server ticks as fast as it can: a block a test has placed need not have ticked after any fixed number of
 * ticks. A test that reads what a block entity works out as it ticks starts counting from here.
 */
final class WhenTicking {

	private WhenTicking() {
	}

	/** A sequence that goes on once the chunk at each of {@code positions} ticks its block entities. */
	static GameTestSequence at(GameTestHelper helper, BlockPos... positions) {
		return helper.startSequence()
			.thenWaitUntil(() -> {
				for (BlockPos position : positions)
					helper.assertTrue(ticks(helper.getLevel(), helper.absolutePos(position)),
						"the chunk at " + position.toShortString() + " ticks no block entity yet");
			});
	}

	/** What the game asks of a chunk before it ticks a block entity in it. */
	private static boolean ticks(ServerLevel level, BlockPos pos) {
		return level.shouldTickBlocksAt(pos) && level.getChunkAt(pos)
			.getFullStatus()
			.isOrAfter(FullChunkStatus.BLOCK_TICKING) && level.areEntitiesLoaded(ChunkPos.asLong(pos));
	}
}
