package com.createengines.forge.shim;

import java.util.function.Consumer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** 1.21's {@code custom_data} component is an item's own NBT on 1.20.1. */
public final class CustomData {

	private final CompoundTag tag;

	private CustomData(CompoundTag tag) {
		this.tag = tag;
	}

	/** The stack's data, or null if it has none, as the component's getter answers. */
	public static CustomData of(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		return tag == null ? null : new CustomData(tag);
	}

	public static void update(ItemStack stack, Consumer<CompoundTag> change) {
		change.accept(stack.getOrCreateTag());
	}

	public CompoundTag copyTag() {
		return tag.copy();
	}

	public boolean contains(String key) {
		return tag.contains(key);
	}

	public boolean isEmpty() {
		return tag.isEmpty();
	}
}
