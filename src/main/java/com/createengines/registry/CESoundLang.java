package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;

import com.createengines.CreateEngines;

/** The subtitles of the sounds in {@link CESounds}, named by {@code sounds.json}. Registered by {@link CESounds}. */
final class CESoundLang {

	private CESoundLang() {
	}

	static void register() {
		raw("engine_note", "Engine runs");
		raw("advancement_sting", "Engine revs");
		raw("cylinder_fire", "Cylinder fires");
		raw("starter_whir", "Starter whirs");
		raw("starter_engage", "Starter engages");
		raw("starter_release", "Starter releases");
		raw("nitrous_spray", "Nitrous sprays");
		raw("nitrous_flow", "Nitrous hisses");
		raw("nitrous_cutoff", "Nitrous cuts off");
		raw("turbo_whistle", "Turbo whistles");
		raw("turbo_blowoff", "Blow-off valve vents");
		raw("supercharger_whine", "Supercharger whines");
		raw("engine_catch", "Engine catches");
		raw("engine_stall", "Engine stalls");
		raw("engine_catch_hard", "Engine catches hard");
		raw("engine_stall_lugged", "Engine lugs and stalls");
		raw("engine_stall_starved", "Engine starves and stalls");
		raw("engine_settle", "Engine settles");
		raw("exhaust_pop", "Exhaust pops");
		raw("exhaust_spit", "Exhaust spits");
		raw("soot_catch", "Soot ignites");
		raw("flare_whoosh", "Flame whooshes");
		raw("preignition_knock", "Engine knocks");
		raw("metal_tick", "Metal ticks");
		raw("engine_clatter", "Engine clatters");
		raw("intake_roar", "Intake roars");
		raw("bearing_squeal", "Bearing squeals");
		raw("rod_thrown", "Rod is thrown");
		raw("gasket_blow", "Gasket blows");
		raw("seize_warning", "Engine strains");
		raw("piston_seize", "Piston seizes");
		raw("apex_fail", "Apex seal fails");
		raw("head_warp", "Cylinder head warps");
		raw("turbo_fail", "Turbo fails");
	}

	private static void raw(String key, String value) {
		REGISTRATE.addRawLang("subtitles." + CreateEngines.MOD_ID + "." + key, value);
	}
}
