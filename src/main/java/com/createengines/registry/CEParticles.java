package com.createengines.registry;

import com.createengines.CreateEngines;
import com.createengines.content.effects.GasParticleOptions;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's own particles. What each one is drawn from is in {@code assets/create_engines/particles}: white sprites from
 * {@code tools/generate_textures.py} that the particles tint, for flame tongues, sparks, glows and, drawn like vanilla's
 * campfire smoke, puffs of gas. How they move is in {@code client.particle}.
 */
public final class CEParticles {

	private static final DeferredRegister<ParticleType<?>> PARTICLES =
		DeferredRegister.create(Registries.PARTICLE_TYPE, CreateEngines.MOD_ID);

	/** A puff of gas in any colour that swells and thins away: exhaust, vapour, steam. */
	public static final DeferredHolder<ParticleType<?>, ParticleType<GasParticleOptions>> GAS =
		PARTICLES.register("gas", () -> new ParticleType<>(false) {
			@Override
			public MapCodec<GasParticleOptions> codec() {
				return GasParticleOptions.CODEC;
			}

			@Override
			public StreamCodec<? super RegistryFriendlyByteBuf, GasParticleOptions> streamCodec() {
				return GasParticleOptions.STREAM_CODEC;
			}
		});
	/** A soft blob of light or haze that changes colour as it ages: flame and charge inside a cylinder, frost vapour. */
	public static final DeferredHolder<ParticleType<?>, ParticleType<com.createengines.content.effects.GlowParticleOptions>> GLOW =
		PARTICLES.register("glow", () -> new ParticleType<>(false) {
			@Override
			public MapCodec<com.createengines.content.effects.GlowParticleOptions> codec() {
				return com.createengines.content.effects.GlowParticleOptions.CODEC;
			}

			@Override
			public StreamCodec<? super RegistryFriendlyByteBuf, com.createengines.content.effects.GlowParticleOptions> streamCodec() {
				return com.createengines.content.effects.GlowParticleOptions.STREAM_CODEC;
			}
		});
	/** A wisp of air drawn into an intake, a faint streak that rushes in as it nears the mouth. */
	public static final DeferredHolder<ParticleType<?>, ParticleType<com.createengines.content.effects.DraughtParticleOptions>> DRAUGHT =
		PARTICLES.register("draught", () -> new ParticleType<>(false) {
			@Override
			public MapCodec<com.createengines.content.effects.DraughtParticleOptions> codec() {
				return com.createengines.content.effects.DraughtParticleOptions.CODEC;
			}

			@Override
			public StreamCodec<? super RegistryFriendlyByteBuf, com.createengines.content.effects.DraughtParticleOptions> streamCodec() {
				return com.createengines.content.effects.DraughtParticleOptions.STREAM_CODEC;
			}
		});
	/** A tongue of flame thrown from an exhaust, gone in a few ticks. */
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EXHAUST_FLAME =
		PARTICLES.register("exhaust_flame", () -> new SimpleParticleType(false));
	/** A tongue of flame in the colours of the fuel that is burning (alcohol blue, diesel red, kerosene white), drawn like the usual one. */
	public static final DeferredHolder<ParticleType<?>, ParticleType<com.createengines.content.effects.FlameParticleOptions>> FUEL_FLAME =
		PARTICLES.register("fuel_flame", () -> new ParticleType<>(false) {
			@Override
			public MapCodec<com.createengines.content.effects.FlameParticleOptions> codec() {
				return com.createengines.content.effects.FlameParticleOptions.CODEC;
			}

			@Override
			public StreamCodec<? super RegistryFriendlyByteBuf, com.createengines.content.effects.FlameParticleOptions> streamCodec() {
				return com.createengines.content.effects.FlameParticleOptions.STREAM_CODEC;
			}
		});
	/** A spark of hot metal that falls and cools. */
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPARK =
		PARTICLES.register("spark", () -> new SimpleParticleType(false));

	private CEParticles() {
	}

	public static void register(IEventBus modEventBus) {
		PARTICLES.register(modEventBus);
	}
}
