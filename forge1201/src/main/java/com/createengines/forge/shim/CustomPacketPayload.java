package com.createengines.forge.shim;

import net.minecraft.resources.ResourceLocation;

/** A packet of the mod's own, named the way 1.20.5 names one. {@link PayloadRegistrar} puts it on a Forge channel. */
public interface CustomPacketPayload {

	record Type<T extends CustomPacketPayload>(ResourceLocation id) {
	}

	Type<? extends CustomPacketPayload> type();
}
