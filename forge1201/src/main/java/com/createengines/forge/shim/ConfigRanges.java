package com.createengines.forge.shim;

import java.lang.reflect.Method;

/** Forge 47 keeps a config setting's range in a private class, which has the same two getters NeoForge makes public. */
public final class ConfigRanges {

	private ConfigRanges() {
	}

	public static double[] of(Object range) {
		return new double[] {bound(range, "getMin"), bound(range, "getMax")};
	}

	private static double bound(Object range, String getter) {
		try {
			Method method = range.getClass()
				.getDeclaredMethod(getter);
			method.setAccessible(true);
			return ((Number) method.invoke(range)).doubleValue();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Cannot read a config setting's range", e);
		}
	}
}
