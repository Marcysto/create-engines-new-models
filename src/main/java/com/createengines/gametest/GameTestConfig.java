package com.createengines.gametest;

import com.createengines.config.CEConfig;
import com.createengines.engine.sim.Tuning;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Settings that GameTests flip on the running server.
 * <p>
 * Saving any setting, from any test, copies every setting to {@link Tuning} again, so a change made only there is lost at the
 * next save. A setting a test relies on is therefore set in the config as well, and put back there afterwards. The GameTest
 * servers do not watch the file ({@code HarnessGameTests}): a game run any other way reads a save back about half a
 * second later.
 */
final class GameTestConfig {

	private GameTestConfig() {
	}

	static void wearMode(boolean on) {
		save(CEConfig.WEAR_MODE, on);
		Tuning.wearMode = on;
	}

	static void wearRate(double rate) {
		save(CEConfig.WEAR_RATE, rate);
		Tuning.wearRate = rate;
	}

	static void meterAllHeads(boolean on) {
		save(CEConfig.METER_ALL_HEADS, on);
		Tuning.meterAllHeads = on;
	}

	static void batteryCold(boolean on) {
		save(CEConfig.BATTERY_COLD, on);
		Tuning.batteryCold = on;
	}

	static void crankingDraw(boolean on) {
		save(CEConfig.CRANKING_DRAW, on);
		Tuning.crankingDraw = on;
	}

	static void heatRecovery(boolean on) {
		save(CEConfig.HEAT_RECOVERY_ENABLED, on);
		Tuning.heatRecoveryEnabled = on;
	}

	/** A setting read straight from the config, with no copy in {@link Tuning}. */
	static <T> void save(ModConfigSpec.ConfigValue<T> setting, T value) {
		setting.set(value);
		setting.save();
	}
}
