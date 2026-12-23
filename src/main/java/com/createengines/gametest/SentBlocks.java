package com.createengines.gametest;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Set;

import it.unimi.dsi.fastutil.shorts.ShortSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/**
 * Which blocks the server has marked to be sent to players this tick, read before the end of the tick sends and clears them. It
 * needs no player to be watching, so it counts what a block entity asks to send in a plain test.
 */
final class SentBlocks {

	private SentBlocks() {
	}

	/** The positions the chunks over {@code from} to {@code to} will send as changed. */
	static Set<BlockPos> marked(ServerLevel level, BlockPos from, BlockPos to) {
		try {
			Field field = ChunkHolder.class.getDeclaredField("changedBlocksPerSection");
			field.setAccessible(true);
			Set<BlockPos> marked = new HashSet<>();
			for (int cx = from.getX() >> 4; cx <= to.getX() >> 4; cx++)
				for (int cz = from.getZ() >> 4; cz <= to.getZ() >> 4; cz++) {
					ChunkHolder holder = level.getChunkSource().chunkMap.getVisibleChunkIfPresent(ChunkPos.asLong(cx, cz));
					if (holder == null)
						continue;
					ShortSet[] sections = (ShortSet[]) field.get(holder);
					for (int i = 0; i < sections.length; i++) {
						if (sections[i] == null)
							continue;
						SectionPos section = SectionPos.of(new ChunkPos(cx, cz), level.getSectionYFromSectionIndex(i));
						for (short local : sections[i])
							marked.add(section.relativeToBlockPos(local));
					}
				}
			return marked;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Whether the block at {@code pos} is marked to be sent. */
	static boolean marked(ServerLevel level, BlockPos pos) {
		return marked(level, pos, pos).contains(pos);
	}
}
