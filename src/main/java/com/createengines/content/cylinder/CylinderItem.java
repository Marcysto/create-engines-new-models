package com.createengines.content.cylinder;

import org.jetbrains.annotations.Nullable;

import com.createengines.content.crankshaft.CrankThrowBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * A cylinder in the hand. Sneaking and clicking a face of a crank throw near one of its side edges (the edges that run
 * along the crank) places the cylinder diagonally, one block out and one to that side, as for a V. Any other click places
 * it straight on, as any block.
 */
public class CylinderItem extends BlockItem {

	/** How far from the middle of the face, in blocks, a click has to be to mean the side. */
	public static final double EDGE = 0.25;

	public CylinderItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public @Nullable BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		// The context's position is beside the clicked block unless that block gives way to the new one
		if (context.replacingClickedOnBlock() || !context.isSecondaryUseActive())
			return context;
		BlockPos clicked = context.getClickedPos()
			.relative(face.getOpposite());
		BlockState throwState = context.getLevel()
			.getBlockState(clicked);
		if (!(throwState.getBlock() instanceof CrankThrowBlock))
			return context;
		Direction side = side(throwState.getValue(BlockStateProperties.AXIS), face, context.getClickLocation()
			.subtract(Vec3.atCenterOf(clicked)));
		if (side == null)
			return context;
		BlockPos diagonal = context.getClickedPos()
			.relative(side);
		return BlockPlaceContext.at(context, diagonal, face);
	}

	/**
	 * The side a click on the {@code face} of a throw leans to, from where it landed relative to the throw's centre; null
	 * for the middle of the face, or a face on the crank's end.
	 */
	public static @Nullable Direction side(Axis axis, Direction face, Vec3 from) {
		if (face.getAxis() == axis)
			return null;
		Direction positive = Direction.get(Direction.AxisDirection.POSITIVE, face.getClockWise(axis)
			.getAxis());
		double along = from.get(positive.getAxis());
		if (Math.abs(along) <= EDGE)
			return null;
		return along > 0 ? positive : positive.getOpposite();
	}
}
