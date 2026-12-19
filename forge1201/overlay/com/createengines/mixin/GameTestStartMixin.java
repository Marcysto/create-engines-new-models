package com.createengines.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The 1.20.1 form of the main build's mixin of the same name: holds a GameTest back until the chunks under it tick block
 * entities, so a test cannot run hundreds of ticks before the blocks it placed have ticked once. 1.20.1's GameTestInfo
 * has no {@code chunksLoaded} and no {@code tick(GameTestRunner)}: a test is held until it has {@code started}, and the
 * hold moves {@code startTick} on, as the main one does, so the wait is none of the test's ticks.
 */
@Mixin(GameTestInfo.class)
public abstract class GameTestStartMixin {

	@Shadow
	@Final
	private ServerLevel level;
	@Shadow
	private BlockPos structureBlockPos;
	@Shadow
	private boolean started;
	@Shadow
	private long startTick;

	@Shadow
	public abstract boolean isDone();

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 1)
	private void createengines$waitForBlockEntities(CallbackInfo ci) {
		// Once the test has begun it is never held again; a missing structure is the game's to report
		if (started || isDone() || structureBlockPos == null
			|| !(level.getBlockEntity(structureBlockPos) instanceof StructureBlockEntity structure))
			return;
		BoundingBox box = StructureUtils.getStructureBoundingBox(structure);
		for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++)
			for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
				long chunk = ChunkPos.asLong(x, z);
				if (!level.shouldTickBlocksAt(chunk) || !level.areEntitiesLoaded(chunk)) {
					startTick++;
					ci.cancel();
					return;
				}
			}
	}
}
