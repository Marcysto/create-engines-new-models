package com.createengines.forge.shim;

import java.util.Optional;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

import org.joml.Vector3f;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;

/** The stream codecs of 1.20.5 that the mod uses, written with 1.20.1's buffer. */
public final class ByteBufCodecs {

	public static final StreamCodec<ByteBuf, Boolean> BOOL = StreamCodec.of(ByteBuf::writeBoolean, ByteBuf::readBoolean);
	public static final StreamCodec<ByteBuf, Float> FLOAT = StreamCodec.of(ByteBuf::writeFloat, ByteBuf::readFloat);
	public static final StreamCodec<ByteBuf, Double> DOUBLE = StreamCodec.of(ByteBuf::writeDouble, ByteBuf::readDouble);
	public static final StreamCodec<ByteBuf, Integer> VAR_INT = StreamCodec.of(
		(buf, value) -> new FriendlyByteBuf(buf).writeVarInt(value), buf -> new FriendlyByteBuf(buf).readVarInt());
	public static final StreamCodec<ByteBuf, Vector3f> VECTOR3F = StreamCodec.of(
		(buf, value) -> new FriendlyByteBuf(buf).writeVector3f(value), buf -> new FriendlyByteBuf(buf).readVector3f());

	private ByteBufCodecs() {
	}

	public static StreamCodec<ByteBuf, String> stringUtf8(int maxLength) {
		return StreamCodec.of((buf, value) -> new FriendlyByteBuf(buf).writeUtf(value, maxLength),
			buf -> new FriendlyByteBuf(buf).readUtf(maxLength));
	}

	public static <T> StreamCodec<ByteBuf, T> idMapper(IntFunction<T> byId, ToIntFunction<T> id) {
		return VAR_INT.map(byId::apply, id::applyAsInt);
	}

	public static <B extends ByteBuf, V> StreamCodec<B, Optional<V>> optional(StreamCodec<B, V> codec) {
		return StreamCodec.of((buf, value) -> {
			buf.writeBoolean(value.isPresent());
			value.ifPresent(present -> codec.encode(buf, present));
		}, buf -> buf.readBoolean() ? Optional.of(codec.decode(buf)) : Optional.empty());
	}
}
