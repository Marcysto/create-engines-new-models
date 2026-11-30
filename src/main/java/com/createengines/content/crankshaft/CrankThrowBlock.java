package com.createengines.content.crankshaft;

import com.createengines.content.Encasing;
import com.createengines.content.PartShapes;
import com.createengines.engine.sim.CrankType;
import com.simibubi.create.AllShapes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A crank pin offset from the axis. Cylinders mount on its four sides; its throw angle (set with a value box) and
 * the side a cylinder sits on decide when that cylinder's piston reaches top dead centre.
 */
public class CrankThrowBlock extends CrankshaftBlock {

	private static final VoxelShape[] SHAPES = shapes();

	/** The shaft through the whole block and the web, as wide as the web swings. */
	private static VoxelShape[] shapes() {
		VoxelShape[] shapes = new VoxelShape[3];
		for (Axis axis : Axis.values())
			shapes[axis.ordinal()] = Shapes.or(AllShapes.EIGHT_VOXEL_POLE.get(axis), PartShapes.CRANK_THROW[axis.ordinal()]);
		return shapes;
	}

	private final CrankType type;

	public CrankThrowBlock(Properties properties) {
		this(properties, CrankType.STANDARD);
	}

	public CrankThrowBlock(Properties properties, CrankType type) {
		super(properties);
		this.type = type;
	}

	@Override
	public CrankType crankType() {
		return type;
	}

	@Override
	public boolean isThrow() {
		return true;
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Encasing.shape(state, SHAPES[state.getValue(AXIS)
			.ordinal()]);
	}
}
