package com.createengines.config;

import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;

import com.createengines.engine.sim.Balance;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The finer balance settings of the server config: every one {@link CEConfig} spells as a {@link Balance} field, which it
 * is copied into. Each is a multiplier, 1 by default, defined in {@link CEConfig} beside the settings it belongs with.
 */
public final class CEBalanceConfig {

	private static final Map<String, ModConfigSpec.DoubleValue> BY_KEY = new LinkedHashMap<>();

	private CEBalanceConfig() {
	}

	/** Picks out of the server config's settings, by their paths, those that have a {@link Balance} field. */
	static void collect(Map<String, ModConfigSpec.ConfigValue<?>> byPath) {
		for (Map.Entry<String, ModConfigSpec.ConfigValue<?>> entry : byPath.entrySet()) {
			String key = entry.getKey()
				.substring(entry.getKey()
					.indexOf('.') + 1);
			if (entry.getValue() instanceof ModConfigSpec.DoubleValue value && field(key) != null)
				BY_KEY.put(key, value);
		}
		for (Field field : Balance.class.getFields())
			if (!BY_KEY.containsKey(field.getName()))
				throw new IllegalStateException("no setting for the Balance field " + field.getName());
	}

	private static Field field(String key) {
		try {
			return Balance.class.getField(key);
		} catch (NoSuchFieldException e) {
			return null;
		}
	}

	/** Every setting here by its key, which is also the name of its {@link Balance} field. */
	public static Map<String, ModConfigSpec.DoubleValue> values() {
		return java.util.Collections.unmodifiableMap(BY_KEY);
	}

	/** A setting's minimum and maximum, from the spec the file is checked against. */
	public static double[] range(String key) {
		ModConfigSpec.ValueSpec spec = CEConfig.SPEC.getSpec()
			.get(BY_KEY.get(key)
				.getPath());
		ModConfigSpec.Range<Double> range = spec.getRange();
		return new double[] {range.getMin(), range.getMax()};
	}

	/** Copies the settings as they are now to {@link Balance}. */
	static void apply() {
		BY_KEY.forEach((key, value) -> {
			try {
				field(key)
					.setDouble(null, value.get());
			} catch (IllegalAccessException e) {
				throw new IllegalStateException("cannot set the Balance field " + key, e);
			}
		});
	}
}
