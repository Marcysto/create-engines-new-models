package com.createengines.content.vaporiser;

import com.createengines.content.PartShapes;
import com.createengines.content.airflow.IntakeCoreBlock;
import com.createengines.registry.CEBlockEntities;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Nitrous Vaporiser: a drum in an intake run that boils liquid nitrous oxide, taken in on a side face, into the air the
 * cylinders downstream draw. The intake pipes join its two ends along {@link #AXIS}, as they do an intercooler's. A redstone
 * signal switches it on; with no signal, or no liquid, the air goes through it untouched.
 */
public class NitrousVaporiserBlock extends IntakeCoreBlock implements IBE<NitrousVaporiserBlockEntity> {

	public NitrousVaporiserBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape[] shapes() {
		return PartShapes.NITROUS_VAPORISER;
	}

	/** A full cube to anything mounted on it: the outline follows the drum, but a button or lever still has to go on. */
	@Override
	protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.block();
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof NitrousVaporiserBlockEntity vaporiser ? vaporiser.comparatorSignal() : 0;
	}

	@Override
	public Class<NitrousVaporiserBlockEntity> getBlockEntityClass() {
		return NitrousVaporiserBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends NitrousVaporiserBlockEntity> getBlockEntityType() {
		return CEBlockEntities.NITROUS_VAPORISER.get();
	}
}
