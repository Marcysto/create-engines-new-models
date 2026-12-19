package com.createengines.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.createengines.forge.shim.CarriedData;
import com.createengines.forge.shim.CarriesItemData;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Port only: gives a placed block entity back what its item carried, which 1.21 does by itself. */
@Mixin(BlockItem.class)
public class BlockItemCarriedDataMixin {

	@Inject(method = "updateCustomBlockEntityTag(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;"
		+ "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"), require = 1)
	private static void createengines$carried(Level level, Player player, BlockPos pos, ItemStack stack,
		CallbackInfoReturnable<Boolean> cir) {
		if (!level.isClientSide && level.getBlockEntity(pos) instanceof CarriesItemData carrier)
			carrier.applyImplicitComponents(new CarriedData(stack));
	}
}
