package com.createengines.content.pack.designer;

import java.util.List;

import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;

import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Tanks, vaults and other blocks that stand as one on the designer. In the world they join as they are placed or on their next
 * tick, and a design level has neither.
 */
final class DesignerMultiblocks {

	private DesignerMultiblocks() {
	}

	/** Joins whatever of {@code blocks} can stand as one, what they hold going with them. */
	static void join(SchematicLevel design, List<BlockPos> blocks) {
		for (BlockPos at : blocks) {
			BlockEntity entity = design.getBlockEntity(at);
			if (entity instanceof IMultiBlockEntityContainer part && part.isController())
				form((BlockEntity & IMultiBlockEntityContainer) entity);
		}
	}

	private static <T extends BlockEntity & IMultiBlockEntityContainer> void form(T controller) {
		ConnectivityHandler.formMulti(controller);
	}

	/**
	 * Before the block at {@code at} is broken. A design level cannot take a block entity away by itself, so the one that is going
	 * is marked as gone: its multiblock then splits without it, and none of the fluid is left to it.
	 */
	static void leaving(SchematicLevel design, BlockPos at) {
		if (design.getBlockEntity(at) instanceof IMultiBlockEntityContainer part)
			((BlockEntity) part).setRemoved();
	}
}
