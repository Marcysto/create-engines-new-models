package com.createengines.forge.shim;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** NeoForge 1.21's {@code Ingredient.hasNoItems}, which Forge 1.20.1 does not have. */
public final class Ingredients {

	private Ingredients() {
	}

	/**
	 * True when the ingredient matches no item: it lists none, or only the barrier Forge puts in for a tag with no members
	 * (named "Empty Tag: ..."), as on 1.21.
	 */
	public static boolean hasNoItems(Ingredient ingredient) {
		ItemStack[] items = ingredient.getItems();
		if (items.length == 0)
			return true;
		if (items.length == 1) {
			ItemStack item = items[0];
			return item.getItem() == Items.BARRIER && item.getHoverName() instanceof MutableComponent hoverName && hoverName.getString()
				.startsWith("Empty Tag: ");
		}
		return false;
	}
}
