package com.createengines.forge.shim;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.registries.ForgeRegistries;

/** The writing half 1.20.1 wants of particle options, done by their {@link CodecParticleType}. */
public interface StreamedParticleOptions extends ParticleOptions {

	@Override
	default void writeToNetwork(FriendlyByteBuf buf) {
		((CodecParticleType<?>) getType()).write(buf, this);
	}

	@Override
	default String writeToString() {
		return String.valueOf(ForgeRegistries.PARTICLE_TYPES.getKey(getType()));
	}
}
