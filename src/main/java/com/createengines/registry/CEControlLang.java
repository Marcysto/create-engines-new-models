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
		brakes();
	}

	private static void brakes() {
		raw("tooltip.compression_brake", "A camshaft with a brake on it: redstone here brakes the engine while the camshaft's fuel is cut");
		raw("tooltip.exhaust_brake", "Redstone cuts the fuel of the rotors on this exhaust and brakes them");
		raw("goggles.brake.off", "Off: no redstone signal");
		raw("goggles.brake.braking", "Braking at %1$s%%");
		raw("goggles.brake.stress", "The engine takes %1$s SU from the network");
		raw("goggles.brake.coasting", "No load on the network: nothing else is turning the crank, or the network has none to spare");
		raw("goggles.compression_brake", "Compression Brake");
		raw("goggles.compression_brake.fuelled", "Idle: the camshaft's fuel is not cut. Give the rest of the camshaft a signal of 15");
		raw("goggles.compression_brake.hint",
			"With the fuel cut it opens the exhaust valves as each piston reaches the top of its compression stroke, so the engine stops sooner and, turned by something else, loads the network. A rotor has no valves: use an Exhaust Brake");
		raw("goggles.exhaust_brake", "Exhaust Brake");
		raw("goggles.exhaust_brake.rotors", "Rotors on this exhaust: %1$s");
		raw("goggles.exhaust_brake.no_rotors", "No rotor of an engine breathes out through this line");
		raw("goggles.exhaust_brake.hint",
			"Any signal cuts the fuel of the rotors on this exhaust and shuts the valve, harder as the signal rises, so they stop and, turned by something else, load the network. Pistons are left alone: use a Compression Brake");
	}

	private static void raw(String key, String value) {
		REGISTRATE.addRawLang(CreateEngines.MOD_ID + "." + key, value);
	}
}
