package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;

import com.createengines.CreateEngines;

/** The text of the blocks in {@link CEControlBlocks}. Part of {@link CELang}, which registers it. */
final class CEControlLang {

	private CEControlLang() {
	}

	static void register() {
		raw("value.low_idle", "Low Idle");
		raw("value.high_idle", "High Idle");
		raw("goggles.variable_governor", "Variable Governor");
		raw("goggles.variable_governor.range", "Range: %1$s to %2$s RPM");
		raw("goggles.variable_governor.asked", "Redstone %1$s asks for %2$s RPM");
		raw("goggles.variable_governor.hint",
			"A hand throttle: no redstone signal holds the low idle, 15 holds the high idle, and the signals between ask for the speeds between. A low idle set above the high one counts as the high one. The lowest speed asked on an engine governs. The redstone output is the rack position, 15 wide open, and reaches comparators only");
	}

	private static void raw(String key, String value) {
		REGISTRATE.addRawLang(CreateEngines.MOD_ID + "." + key, value);
	}
}
