package com.createengines.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestBatchRunner;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

/**
 * Port only: 1.21's GameTest runner lets go of every forced chunk when a batch ends, and 1.20.1's keeps them, so each
 * batch's engines ran on, and its dropped items lay ticking, under every later test. A budget measured on the whole server
 * thread read all of that: the crowd test read 259 KB a tick in a full run, where its own engines allocate about 37 KB, as
 * on the main build. Without GameTests it never loads.
 */
@Mixin(GameTestBatchRunner.class)
public abstract class GameTestBatchMixin {

	@Shadow
	@Final
	ServerLevel level;

	@Inject(method = "runBatch", at = @At("HEAD"), require = 1)
	private void createengines$letGoOfTheLastBatch(int index, CallbackInfo ci) {
		if (index == 0)
			return;
		for (long chunk : new LongArrayList(level.getForcedChunks())) {
			for (BlockPos pos : new ArrayList<>(level.getChunk(ChunkPos.getX(chunk), ChunkPos.getZ(chunk))
				.getBlockEntities()
				.keySet()))
				level.removeBlockEntity(pos);
			level.setChunkForced(ChunkPos.getX(chunk), ChunkPos.getZ(chunk), false);
		}
		// The GameTest server has no spare time to unload chunks in, so what a batch dropped would go on ticking
		List<Entity> left = new ArrayList<>();
		level.getAllEntities()
			.forEach(left::add);
		left.forEach(Entity::discard);
	}
}
