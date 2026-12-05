package com.createengines.content.effects;

import org.joml.Vector3f;

import com.createengines.registry.CEParticles;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/**
 * A puff of gas: exhaust smoke, the vapour off a cold engine, the steam of rain on a hot one, the draught at an air
 * intake. It swells as it ages and thins away to nothing, which no vanilla smoke does in a colour of your choosing.
 *
 * @param color    its colour, each part 0 to 1
 * @param scale    how big it gets: at 1 it swells to a little over half a block across
 * @param alpha    how solid it is when new, 0 to 1
 * @param lift     how hard it rises: 1 climbs as fast as vanilla smoke, 0 hangs where its speed leaves it
 * @param lifetime ticks it lasts, give or take a fifth
 * @param jet      0 for gas that only drifts once let go; otherwise it is exhaust blown out of a pipe, and its speed
 *                 along the way it was sent falls off with distance as {@link ExhaustJet} says, this being the decay
 */
public record GasParticleOptions(Vector3f color, float scale, float alpha, float lift, int lifetime, float jet)
	implements ParticleOptions {

	public static final MapCodec<GasParticleOptions> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			ExtraCodecs.VECTOR3F.fieldOf("color")
				.forGetter(GasParticleOptions::color),
			Codec.FLOAT.fieldOf("scale")
				.forGetter(GasParticleOptions::scale),
			Codec.FLOAT.fieldOf("alpha")
				.forGetter(GasParticleOptions::alpha),
			Codec.FLOAT.fieldOf("lift")
				.forGetter(GasParticleOptions::lift),
			Codec.INT.fieldOf("lifetime")
				.forGetter(GasParticleOptions::lifetime),
			Codec.FLOAT.optionalFieldOf("jet", 0f)
				.forGetter(GasParticleOptions::jet))
		.apply(instance, GasParticleOptions::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, GasParticleOptions> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VECTOR3F, GasParticleOptions::color, ByteBufCodecs.FLOAT, GasParticleOptions::scale,
		ByteBufCodecs.FLOAT, GasParticleOptions::alpha, ByteBufCodecs.FLOAT, GasParticleOptions::lift,
		ByteBufCodecs.VAR_INT, GasParticleOptions::lifetime, ByteBufCodecs.FLOAT, GasParticleOptions::jet,
		GasParticleOptions::new);

	/** Gas that only drifts, as every puff did before the jet. */
	public GasParticleOptions(Vector3f color, float scale, float alpha, float lift, int lifetime) {
		this(color, scale, alpha, lift, lifetime, 0);
	}

	public GasParticleOptions(float red, float green, float blue, float scale, float alpha, float lift, int lifetime) {
		this(new Vector3f(red, green, blue), scale, alpha, lift, lifetime);
	}

	/** The same gas blown out of a pipe, slowing as a jet does that falls off with {@code decay} ({@link ExhaustJet}). */
	public GasParticleOptions blown(float decay) {
		return new GasParticleOptions(color, scale, alpha, lift, lifetime, decay);
	}

	@Override
	public ParticleType<GasParticleOptions> getType() {
		return CEParticles.GAS.get();
	}
}
