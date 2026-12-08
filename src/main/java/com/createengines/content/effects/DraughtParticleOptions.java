package com.createengines.content.effects;

import com.createengines.registry.CEParticles;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A wisp of air drawn into an intake. It is sent with the way to the mouth as its speed (the whole way, not a tick's worth)
 * and reaches it after {@code ticks} ticks, as {@link IntakeDraw} says.
 */
public record DraughtParticleOptions(int ticks) implements ParticleOptions {

	public static final MapCodec<DraughtParticleOptions> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.INT.fieldOf("ticks")
				.forGetter(DraughtParticleOptions::ticks))
		.apply(instance, DraughtParticleOptions::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, DraughtParticleOptions> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, DraughtParticleOptions::ticks, DraughtParticleOptions::new);

	@Override
	public ParticleType<DraughtParticleOptions> getType() {
		return CEParticles.DRAUGHT.get();
	}
}
