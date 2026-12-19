package com.createengines.forge.shim;

import net.minecraft.world.item.ItemStack;

/**
 * What a block entity hands its block's item, and takes back from it when the block is placed again: 1.21's implicit
 * components, read and written on the stack.
 */
public final class CarriedData {

	private final ItemStack stack;

	public CarriedData(ItemStack stack) {
		this.stack = stack;
	}

	public <T> void set(DataComponentType<T> type, T value) {
		type.set(stack, value);
	}

	public <T> T get(DataComponentType<T> type) {
		return type.get(stack);
	}
}
