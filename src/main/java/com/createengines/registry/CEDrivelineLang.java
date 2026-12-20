package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;

import com.createengines.CreateEngines;

/** The text of the blocks in {@link CEDrivelineBlocks}. Part of {@link CELang}, which registers it. */
final class CEDrivelineLang {

	private CEDrivelineLang() {
	}

	static void register() {
		raw("value.differential_lock", "Lock");
		raw("goggles.differential", "Differential");
		raw("goggles.differential.shares", "Sides at %1$s%% and %2$s%% of the input speed");
		raw("goggles.differential.lock", "Locking: %1$s%% (0 open, 100 locked)");
		raw("goggles.differential.locked", "Locked by redstone: both sides at the input speed");
		raw("goggles.differential.tied", "Held locked: an output is geared back to the other one or to the input");
		raw("goggles.differential.hint",
			"Drive goes in at the face with the single shaft and out of the two faces on either side of it, both turning the same way. Open, the sides share the same torque, so a lighter side spins up and the heavier one slows. The dial blends that towards locked. Any redstone signal locks it. A comparator reads how far the sides would differ unlocked");
		raw("value.torsen_differential_ratio", "Bias ratio");
		raw("goggles.torsen_differential", "Torque-Sensing Differential");
		raw("goggles.torsen_differential.ratio", "Bias ratio %1$s:1, sensed bias %2$s%% (100 locked)");
		raw("value.torsen_preload", "Preload");
		raw("goggles.torsen_differential.preload", "Preload %1$s: a small difference between the sides does not move the bias");
		raw("goggles.torsen_differential.hint",
			"Drive goes in at the face with the single shaft and out of the two faces on either side of it. The sides stay locked together while the heavier load is within the bias ratio of the lighter, and past it the grippy side is let go smoothly, so a wheel that loses some grip loses less than on an open differential. A wheel hanging in the air is past any ratio. The second dial is a preload: a torque each side always carries, so a small difference between the sides, as on uneven ground, does not move the bias. Any redstone signal locks it. A comparator reads how far the sides differ");
		raw("goggles.center_differential", "Center Differential");
		raw("value.torque_split", "Torque split");
		raw("goggles.center_differential.split", "Torque split: %1$s%% front, %2$s%% rear; coupling %3$s%% locked");
		raw("goggles.center_differential.hint",
			"The transfer case of an all-wheel drive. Drive goes in on top and leaves by the front and rear faces, both turning the same way; a wrench on either of them swaps front and rear. The dial gives the front 30 to 70 percent of the torque. A viscous coupling locks it harder the faster front and rear differ, and any redstone signal locks it fully");
		raw("display_source.differential_slip", "Differential: Slip");
		raw("display_source.differential_speed_a", "Differential: West, North or Front Speed");
		raw("display_source.differential_speed_b", "Differential: East, South or Rear Speed");
		raw("goggles.summing_differential", "Summing Differential");
		raw("goggles.summing_differential.loads", "Load on the two engines: %1$s and %2$s stress per RPM");
		raw("value.summing_bias", "Torque to engine A");
		raw("value.summing_clutch", "Overrun clutch");
		raw("goggles.summing_differential.engine", "Engine %1$s: %2$s RPM, carrying %3$s%% of the output");
		raw("goggles.summing_differential.engine_dropped", "Engine %1$s: %2$s RPM, dropped by the overrun clutch");
		raw("goggles.summing_differential.bias", "Torque split: %1$s%% to engine A, %2$s%% to engine B");
		raw("goggles.summing_differential.clutch", "Overrun clutch on: an engine below 60%% of the other's speed is dropped, and picked up again above 75%%");
		raw("display_source.summing_share_a", "Summing Differential: Engine A Share");
		raw("display_source.summing_share_b", "Summing Differential: Engine B Share");
		raw("goggles.summing_differential.hint",
			"Put the end of a crankshaft against each of the two side faces; the single shaft is the output. The output turns at the mean of the two engines' speeds and each engine carries half of its torque; the dial moves that share, 30 to 70 percent to engine A (the negative side), and weights the mean the same way. The overrun clutch drops an engine that falls well below the other's speed. The engines stay separate, each with its own throttle and governor");
	}

	private static void raw(String key, String value) {
		REGISTRATE.addRawLang(CreateEngines.MOD_ID + "." + key, value);
	}
}
