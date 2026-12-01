package com.createengines.content.camshaft;

import java.util.List;

import com.createengines.content.Encasing;
import com.createengines.content.PartShapes;
import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CELang;
import com.simibubi.create.AllShapes;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A length of camshaft that carries a compression release brake (see {@code CompressionBrake}). A redstone signal on
 * it, with the camshaft's fuel cut, cracks the exhaust valves of every cylinder the camshaft works as each piston
 * reaches the top of its compression stroke, harder as the signal rises. Its signal is its own: unlike one on the rest
 * of the camshaft, it moves no fuel rack.
 */
public class CompressionBrakeBlock extends CamshaftBlock {

	private static final VoxelShape[] SHAPES = shapes();

	/** The shaft through the whole block and the brake's housing round it. */
	private static VoxelShape[] shapes() {
		VoxelShape[] shapes = new VoxelShape[3];
		for (Axis axis : Axis.values())
			shapes[axis.ordinal()] = Shapes.or(AllShapes.SIX_VOXEL_POLE.get(axis), PartShapes.COMPRESSION_BRAKE[axis.ordinal()]);
		return shapes;
	}

	public CompressionBrakeBlock(Properties properties) {
		super(properties);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Encasing.shape(state, SHAPES[state.getValue(AXIS)
			.ordinal()]);
	}

	/** The housing is the block's own model whether cased or not; the shaft inside it is drawn turning. */
	@Override
	public RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(CELang.translate("tooltip.compression_brake")
			.style(ChatFormatting.GRAY)
			.component());
	}

	@Override
	public BlockEntityType<? extends CamshaftBlockEntity> getBlockEntityType() {
		return CEBlockEntities.COMPRESSION_BRAKE.get();
	}
}
