package com.createengines.content.airflow;

import java.util.List;

import com.createengines.content.PartShapes;
import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CELang;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A manifold with nothing on it: the only kind Engine Casing goes over, so the only one that has a block entity, to hold the
 * dye of that casing. A throttle or a sensor has its own block entity and is not clad.
 * <p>
 * Since 2.8 a plain pipe is thin (the Intake and Exhaust Manifolds) or wide (the Hi-flow ones). A wide pipe carries more
 * air at high speed and a little less at low speed ({@link com.createengines.engine.sim.PipeBore}), and its block entity
 * shows on goggles what its run is doing.
 */
public class PlainManifoldBlock extends ManifoldBlock implements EntityBlock {

	/** A Hi-flow pipe's shapes by open ends (the two kinds' arms differ, so each block keeps its own). */
	private final VoxelShape[] wideShapes = new VoxelShape[1 << 6];

	private final boolean wide;

	public PlainManifoldBlock(Properties properties, PortKind kind) {
		this(properties, kind, false);
	}

	public PlainManifoldBlock(Properties properties, PortKind kind, boolean wide) {
		super(properties, kind);
		this.wide = wide;
	}

	/** Whether this is a Hi-flow pipe. */
	public boolean wide() {
		return wide;
	}

	@Override
	protected VoxelShape pipeShape(int mask) {
		if (!wide)
			return super.pipeShape(mask);
		VoxelShape shape = wideShapes[mask];
		if (shape == null) {
			boolean intake = kind() == PortKind.INTAKE;
			VoxelShape[] arms = intake ? PartShapes.WIDE_INTAKE_ARM : PartShapes.WIDE_EXHAUST_ARM;
			shape = intake ? PartShapes.WIDE_INTAKE_CORE : PartShapes.WIDE_EXHAUST_CORE;
			for (Direction direction : Direction.values())
				if ((mask & 1 << direction.ordinal()) != 0)
					shape = Shapes.or(shape, arms[direction.ordinal()]);
			wideShapes[mask] = shape = shape.optimize();
		}
		return shape;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		if (wide)
			tooltip.add(CELang.translate("tooltip." + BuiltInRegistries.BLOCK.getKey(this)
					.getPath())
				.style(ChatFormatting.GRAY)
				.component());
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return wide ? new HiFlowManifoldBlockEntity(CEBlockEntities.HI_FLOW_MANIFOLD.get(), pos, state)
			: new ManifoldBlockEntity(CEBlockEntities.MANIFOLD.get(), pos, state);
	}
}
