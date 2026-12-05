package com.createengines.content.effects;

import com.createengines.registry.CEParticles;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** A tongue of flame in the colours of one fuel's fire (see {@link FlameKind}); the usual orange one is the plain {@code exhaust_flame}. */
public record FlameParticleOptions(FlameKind kind) implements ParticleOptions {

	public static final MapCodec<FlameParticleOptions> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.INT.fieldOf("kind")
				.forGetter(o -> o.kind.ordinal()))
		.apply(instance, ordinal -> new FlameParticleOptions(FlameKind.byOrdinal(ordinal))));

	public static final StreamCodec<RegistryFriendlyByteBuf, FlameParticleOptions> STREAM_CODEC = StreamCodec.of(
		(buf, o) -> buf.writeVarInt(o.kind.ordinal()), buf -> new FlameParticleOptions(FlameKind.byOrdinal(buf.readVarInt())));

	@Override
	public ParticleType<FlameParticleOptions> getType() {
		return CEParticles.FUEL_FLAME.get();
	}
}
