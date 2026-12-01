package com.createengines.engine.topology;

import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.camshaft.CamLobeBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Finds the cam that works a cylinder's valves through pushrods. */
final class LobeBesideBlock {

	private LobeBesideBlock() {
	}

	/** A cam lobe on one of the sides of the cylinder block at {@code pos}, which is bored towards {@code bore}. */
	static @Nullable BlockPos find(Function<BlockPos, BlockState> world, BlockPos pos, Direction bore) {
		for (Direction face : Direction.values()) {
			if (face.getAxis() == bore.getAxis())
				continue;
			BlockState neighbour = world.apply(pos.relative(face));
			if (neighbour.getBlock() instanceof CamLobeBlock
				&& neighbour.getValue(BlockStateProperties.AXIS) != face.getAxis())
				return pos.relative(face)
					.immutable();
		}
		return null;
	}
}
