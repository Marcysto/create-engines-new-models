package com.createengines.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.StructureBlockEntity;

/**
 * Holds a GameTest back until the chunks under it tick block entities. The game starts one as soon as its chunks count as
 * entity ticking, but a block entity there waits for the chunk's entity data too, which loads off the server thread. A test
 * server ticks as fast as it can, so a test could run hundreds of ticks, or all of them, before the blocks it placed had
 * ticked once. Only GameTests are touched: nothing else ever makes a {@link GameTestInfo}.
 */
@Mixin(GameTestInfo.class)
public abstract class GameTestStartMixin {

	@Shadow
	@Final
	private ServerLevel level;
	@Shadow
	private StructureBlockEntity structureBlockEntity;
	@Shadow
	private boolean chunksLoaded;
	@Shadow
	private long startTick;

	@Shadow
	public abstract boolean isDone();

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 1)
	private void createengines$waitForBlockEntities(GameTestRunner runner, CallbackInfo ci) {
		// Once the game has let the test begin it is never held again; a missing structure is the game's to report
		if (chunksLoaded || isDone() || structureBlockEntity == null)
			return;
		boolean ready = StructureUtils.getStructureBoundingBox(structureBlockEntity)
			.intersectingChunks()
			.allMatch(chunk -> level.shouldTickBlocksAt(chunk.toLong()) && level.areEntitiesLoaded(chunk.toLong()));
		if (!ready) {
			// The test's ticks are counted from this, so the wait is none of them
			startTick++;
			ci.cancel();
		}
	}
}
