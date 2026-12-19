package com.createengines.forge.shim;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.google.gson.JsonParser;

import io.netty.buffer.Unpooled;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

/** A particle type made from a map codec and a stream codec, as 1.20.5 makes one. A command gives its options as JSON. */
public class CodecParticleType<T extends ParticleOptions> extends ParticleType<T> {

	private static final DynamicCommandExceptionType BAD_OPTIONS =
		new DynamicCommandExceptionType(error -> Component.literal("Bad particle options: " + error));

	private final MapCodec<T> codec;
	private final StreamCodec<RegistryFriendlyByteBuf, T> streamCodec;

	@SuppressWarnings("deprecation")
	public CodecParticleType(boolean overrideLimiter, MapCodec<T> codec, StreamCodec<RegistryFriendlyByteBuf, T> streamCodec) {
		super(overrideLimiter, new ParticleOptions.Deserializer<T>() {
			@Override
			public T fromCommand(ParticleType<T> type, StringReader reader) throws CommandSyntaxException {
				reader.expect(' ');
				String json = reader.getRemaining();
				reader.setCursor(reader.getTotalLength());
				try {
					return codec.codec()
						.parse(JsonOps.INSTANCE, JsonParser.parseString(json))
						.getOrThrow(false, error -> {
						});
				} catch (RuntimeException e) {
					throw BAD_OPTIONS.createWithContext(reader, e.getMessage());
				}
			}

			@Override
			public T fromNetwork(ParticleType<T> type, FriendlyByteBuf buf) {
				return streamCodec.decode(new RegistryFriendlyByteBuf(buf));
			}
		});
		this.codec = codec;
		this.streamCodec = streamCodec;
	}

	@Override
	public Codec<T> codec() {
		return codec.codec();
	}

	@SuppressWarnings("unchecked")
	void write(FriendlyByteBuf buf, ParticleOptions options) {
		RegistryFriendlyByteBuf wrapped = new RegistryFriendlyByteBuf(Unpooled.buffer());
		streamCodec.encode(wrapped, (T) options);
		buf.writeBytes(wrapped);
		wrapped.release();
	}
}
