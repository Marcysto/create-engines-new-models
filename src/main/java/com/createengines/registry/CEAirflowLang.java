package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;

import com.createengines.CreateEngines;

/** The text of the blocks in {@link CEAirflowBlocks}: the Hi-flow manifolds. Part of {@link CELang}, which registers it. */
final class CEAirflowLang {

	private CEAirflowLang() {
	}

	static void register() {
		raw("tooltip.hi_flow_intake_manifold",
			"A wide intake pipe: more air at high speed, a little less at low speed. A drop-in swap for an Intake Manifold");
		raw("tooltip.hi_flow_exhaust_manifold",
			"A wide, coated exhaust pipe: more flow at high speed and more heat before it glows. A drop-in swap for an Exhaust Manifold");
		raw("goggles.hi_flow.intake", "Hi-flow Intake Manifold");
		raw("goggles.hi_flow.exhaust", "Hi-flow Exhaust Manifold");
		raw("goggles.hi_flow.no_engine", "Not on a running engine");
		raw("goggles.hi_flow.gain", "This run breathes %1$s%% more at high speed");
		raw("goggles.hi_flow.loss", "and %1$s%% less when slow, fading out by 128 RPM");
		raw("goggles.hi_flow.limit.intake", "The intake side holds these cylinders back");
		raw("goggles.hi_flow.limit.exhaust", "The exhaust side holds these cylinders back");
		raw("goggles.hi_flow.limit.balanced", "Intake and exhaust are even");
		raw("goggles.hi_flow.heat", "Exhaust heat: %1$s%% of what this pipe takes");
		raw("goggles.hi_flow.heat.over", "Exhaust heat: %1$s%% of what this pipe takes. It glows, and nothing else changes");
		raw("goggles.hi_flow.hint",
			"A run breathes by its share of Hi-flow pipe. Wide all through carries the most at high speed and loses a little when slow. A wide body behind a standard mouth (the pipes against the opening) is a restrictive inlet: some of the gain. A wide mouth on a standard body is a flared mouth: a smaller gain and no loss when slow. Fit both sides, or the other one holds the engine back");
	}

	private static void raw(String key, String value) {
		REGISTRATE.addRawLang(CreateEngines.MOD_ID + "." + key, value);
	}
}
