package com.createengines.forge.shim;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;

/** 1.20.1 has no registry-aware buffer: ids are read from the game's registries directly, so this only carries the name. */
public class RegistryFriendlyByteBuf extends FriendlyByteBuf {

	public RegistryFriendlyByteBuf(ByteBuf source) {
		super(source);
	}
}
