package com.createengines.content.pack.assembly;

import java.util.List;

import com.createengines.content.pack.PackSize;
import com.createengines.registry.CELang;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * The empty casing an engine of one size is packed into. Packing uses one up and unpacking gives it back; a Deployer holding an
 * Engine Plan of the same size to it starts an assembly.
 */
public class PackCasingItem extends Item {

	private final PackSize size;

	public PackCasingItem(Properties properties, PackSize size) {
		super(properties);
		this.size = size;
	}

	public PackSize size() {
		return size;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(CELang.translate("tooltip.pack_casing")
			.component()
			.copy()
			.withStyle(ChatFormatting.GRAY));
	}
}
