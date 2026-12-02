package com.createengines.content.condenser;

import com.createengines.content.PartShapes;
import com.createengines.registry.CEBlockEntities;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A compressor that turns a gas into a liquid. A shaft runs through it, and set against a refining column it lets a route that
 * needs compression run, at the cost of stress on that shaft while it works. It has no tank of its own: the column hands it the
 * gas and takes the liquid.
 */
public class CompressionCondenserBlock extends RotatedPillarKineticBlock implements IBE<CompressionCondenserBlockEntity> {

	public CompressionCondenserBlock(Properties properties) {
		super(properties);
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face.getAxis() == state.getValue(AXIS);
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(AXIS);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return PartShapes.COMPRESSION_CONDENSER[state.getValue(AXIS)
			.ordinal()];
	}

	@Override
	public Class<CompressionCondenserBlockEntity> getBlockEntityClass() {
		return CompressionCondenserBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CompressionCondenserBlockEntity> getBlockEntityType() {
		return CEBlockEntities.COMPRESSION_CONDENSER.get();
	}
}
