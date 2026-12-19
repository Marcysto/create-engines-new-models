package com.createengines.forge.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/** Codecs 1.21 has and 1.20.1 lacks. */
public final class Codecs {

	private Codecs() {
	}

	public static Codec<String> string(int min, int max) {
		return Codec.STRING.flatXmap(s -> check(s, min, max), s -> check(s, min, max));
	}

	private static DataResult<String> check(String text, int min, int max) {
		return text.length() < min || text.length() > max
			? DataResult.error(() -> "String of " + text.length() + " characters, outside " + min + " to " + max)
			: DataResult.success(text);
	}
}
