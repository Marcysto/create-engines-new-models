package com.createengines.forge.shim;

import com.mojang.serialization.Codec;

import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** An item data component of 1.20.5, kept on 1.20.1 as one entry of the stack's NBT, written with the same codec. */
public final class DataComponentType<T> {

	private final String key;
	private final Codec<T> codec;

	private DataComponentType(String key, Codec<T> codec) {
		this.key = key;
		this.codec = codec;
	}

	public static <T> DataComponentType<T> of(String key, Codec<T> codec) {
		return new DataComponentType<>(key, codec);
	}

	/** The value on the stack, or null if it has none or what it has does not parse. */
	public T get(ItemStack stack) {
		Tag tag = stack.getTag() == null ? null : stack.getTag()
			.get(key);
		return tag == null ? null : codec.parse(NbtOps.INSTANCE, tag)
			.result()
			.orElse(null);
	}

	public boolean has(ItemStack stack) {
		return get(stack) != null;
	}

	public void set(ItemStack stack, T value) {
		codec.encodeStart(NbtOps.INSTANCE, value)
			.result()
			.ifPresent(tag -> stack.getOrCreateTag()
				.put(key, tag));
	}

	/** Takes the entry off, and the stack's NBT with it if that leaves it empty, so such a stack stacks with a new one. */
	public void remove(ItemStack stack) {
		stack.removeTagKey(key);
	}
}
