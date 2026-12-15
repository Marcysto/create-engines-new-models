package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * {@link ConfigMatrixTest} for the finer balance settings: every {@link Balance} field across the range
 * {@code CEConfig} gives it, one at a time and in combined extremes, over the fuzzed engines of
 * {@link SimStressTest}. The ranges are read from that file, so a widened one cannot dodge the matrix.
 */
class BalanceMatrixTest {

	private static final double MAX_OMEGA = EngineSimulation.rpmToOmega(256);
	private static final int SEEDS = 6;
	/** Speeds the engines are also turned at from outside, RPM. */
	private static final double[] DRIVEN = {120, 2000, 8000};

	@AfterEach
	void restore() {
		Balance.reset();
		Tuning.reset();
	}

	/** Each setting's default, minimum and maximum, as the config declares them. */
	private static Map<String, double[]> ranges() throws Exception {
		String source = Files.readString(Path.of("src/main/java/com/createengines/config/CEConfig.java"));
		Matcher m = Pattern.compile("defineInRange\\(\"(\\w+)\",\\s*([-0-9.]+),\\s*([-0-9.]+),\\s*([-0-9.]+)\\)")
			.matcher(source);
		java.util.Set<String> fields = java.util.Arrays.stream(Balance.class.getFields())
			.map(Field::getName)
			.collect(java.util.stream.Collectors.toSet());
		Map<String, double[]> out = new LinkedHashMap<>();
		while (m.find())
			if (fields.contains(m.group(1)))
			out.put(m.group(1), new double[] {Double.parseDouble(m.group(2)), Double.parseDouble(m.group(3)),
				Double.parseDouble(m.group(4))});
		return out;
	}

	@Test
	void theConfigAndTheFieldsAreTheSameSettings() throws Exception {
		Map<String, double[]> ranges = ranges();
		assertEquals(Balance.class.getFields().length, ranges.size(), ranges.keySet()
			.toString());
		for (Field field : Balance.class.getFields()) {
			double[] range = ranges.get(field.getName());
			assertTrue(range != null, field.getName() + " has no setting");
			assertEquals(1, range[0], 0, field.getName() + " should default to the shipped balance");
			assertTrue(range[1] <= 1 && range[2] >= 1, field.getName() + " range should hold the default");
		}
	}

	private static void run(String label) {
		Tuning.wearMode = true;
		for (int seed = 0; seed < SEEDS; seed++) {
			SimStressTest.Rig rig = new SimStressTest.Rig(seed);
			int tick = 0;
			try {
				for (int i = 0; i < 120; i++, tick++) {
					rig.engine.tickCranked(0.5, MAX_OMEGA, EngineSimulation.rpmToOmega(i < 60 ? 32 : 0), 1);
					SimStressTest.check(rig, MAX_OMEGA, false, tick);
				}
				for (int i = 0; i < 120; i++, tick++) {
					rig.engine.tickFree(i % 40 < 20 ? 2 : 0, MAX_OMEGA);
					SimStressTest.check(rig, MAX_OMEGA, false, tick);
				}
				double driven = EngineSimulation.rpmToOmega(DRIVEN[seed % DRIVEN.length]);
				for (int i = 0; i < 60; i++, tick++) {
					rig.engine.tickDriven(driven, 1);
					SimStressTest.check(rig, Double.MAX_VALUE, true, tick);
				}
			} catch (AssertionError | RuntimeException e) {
				throw new AssertionError("balance " + label + ", " + rig.description + ": " + e.getMessage(), e);
			}
		}
	}

	@Test
	void everySettingAcrossItsRange() throws Exception {
		for (var entry : ranges().entrySet())
			for (double value : ConfigMatrixTest.spread(entry.getValue()[1], entry.getValue()[2], entry.getValue()[0])) {
				Balance.reset();
				Balance.class.getField(entry.getKey())
					.setDouble(null, value);
				run(entry.getKey() + " = " + value);
			}
	}

	@Test
	void combinedValues() throws Exception {
		for (int pattern = 0; pattern < 20; pattern++) {
			Random random = new Random(pattern);
			for (var entry : ranges().entrySet()) {
				double min = entry.getValue()[1];
				double max = entry.getValue()[2];
				// The first eight patterns sit at the ends of every range, the rest anywhere in it
				double value = pattern < 2 ? entry.getValue()[pattern + 1]
					: pattern < 8 ? random.nextBoolean() ? min : max : min + (max - min) * random.nextDouble();
				Balance.class.getField(entry.getKey())
					.setDouble(null, value);
			}
			run("combined " + pattern);
		}
	}
}
