package com.createengines.forge.shim;

import java.util.Objects;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;

/**
 * An optional field that refuses a bad value. 1.20.1's {@code optionalFieldOf} reads an out-of-range or mistyped value as
 * if the field were absent and takes the default; 1.21's refuses the whole entry. 1.20.2's
 * {@code ExtraCodecs.strictOptionalField} does the same, and is not in 1.20.1.
 */
public final class StrictFields {
	private StrictFields() {
	}

	public static <T> MapCodec<T> optionalFieldOf(Codec<T> codec, String name, T fallback) {
		return new MapCodec<>() {
			@Override
			public <O> Stream<O> keys(DynamicOps<O> ops) {
				return Stream.of(ops.createString(name));
			}

			@Override
			public <O> DataResult<T> decode(DynamicOps<O> ops, MapLike<O> input) {
				O value = input.get(name);
				if (value == null)
					return DataResult.success(fallback);
				return codec.parse(ops, value);
			}

			@Override
			public <O> RecordBuilder<O> encode(T input, DynamicOps<O> ops, RecordBuilder<O> prefix) {
				if (Objects.equals(input, fallback))
					return prefix;
				return prefix.add(name, codec.encodeStart(ops, input));
			}

			@Override
			public String toString() {
				return "StrictOptionalFieldOf[" + name + ": " + codec + "]";
			}
		};
	}
}
