package com.createengines.content.exhaust;

import java.util.List;

import com.createengines.content.PartShapes;
import com.createengines.content.airflow.ManifoldBlock;
import com.createengines.content.airflow.PortKind;
import com.createengines.registry.CEBlockEntities;
import com.createengines.registry.CELang;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A length of exhaust pipe with a butterfly valve in it, which redstone shuts (see {@code ExhaustBrake}). It joins pipes
 * exactly as a manifold does. Any signal cuts the fuel of every rotor that breathes out through the exhaust network it
 * sits in and brakes it, harder as the signal rises. Pistons on the same exhaust are left alone: theirs is the
 * compression brake.
 */
public class ExhaustBrakeBlock extends ManifoldBlock implements IBE<ExhaustBrakeBlockEntity> {

	public ExhaustBrakeBlock(Properties properties) {
		super(properties, PortKind.EXHAUST);
	}

	@Override
	public Class<ExhaustBrakeBlockEntity> getBlockEntityClass() {
		return ExhaustBrakeBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends ExhaustBrakeBlockEntity> getBlockEntityType() {
		return CEBlockEntities.EXHAUST_BRAKE.get();
	}

	@Override
	protected VoxelShape body() {
		return PartShapes.EXHAUST_BRAKE_BODY;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(CELang.translate("tooltip.exhaust_brake")
			.style(ChatFormatting.GRAY)
			.component());
	}
}
