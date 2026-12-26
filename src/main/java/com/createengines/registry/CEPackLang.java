package com.createengines.registry;

import static com.createengines.CreateEngines.REGISTRATE;

import com.createengines.CreateEngines;

/** What a Packed Engine, its item and its casings say about themselves. Part of {@link CELang}, which registers it. */
final class CEPackLang {

	private CEPackLang() {
	}

	static void register() {
		raw("goggles.pack.unpack", "Sneak and wrench: unpack to full size, %1$s x %2$s x %3$s blocks");
		raw("goggles.pack.help", "Right-click with an empty hand: how to use it");

		raw("pack.help.title", "%1$s size Packed Engine");
		raw("pack.help.shaft", "Shaft: out of the %1$s face");
		raw("pack.help.start", "Start: put a powered Starter or Heavy Starter against any side, pinion towards it");
		raw("pack.help.starter_fitted", "Start: the Starter against it needs power and a signal, and the engine needs fuel");
		raw("pack.help.running", "Running. If it stalls, runs dry or goes under water, its Starter has to crank it again");
		raw("pack.help.fuel.any", "Fuel: pipe it into any face, or pour it in with a bucket or Jerry Can");
		raw("pack.help.fuel.faces", "Fuel: pipe it into the %1$s face, or pour it in with a bucket or Jerry Can");
		raw("pack.help.fuel.unknown", "Fuel: pipe it in where the design's pipes reach the edge, or any face if none do");
		raw("pack.help.fluids", "Oil and coolant: pipe or pour into any face");
		raw("pack.help.redstone", "Redstone: a signal on a face reaches the design's parts on that side, such as a Throttle");
		raw("pack.help.unpack",
			"Unpack: sneak and wrench it. It needs %1$s x %2$s x %3$s blocks, reaching away from you; hold a wrench on it to see where");
		raw("pack.help.parts", "No room? Break it, load it onto a Benchtop Designer and press Clear to get the parts back");

		raw("pack.preview.clear", "Sneak and wrench to unpack here: %1$s x %2$s x %3$s");
		raw("pack.preview.blocked", "Unpacking needs %1$s x %2$s x %3$s: clear the red blocks, or walk round to turn it");
		raw("pack.unpack.blocked.hint",
			"Hold the wrench on it to see the space. Walk round it to turn that space, or load it onto a Benchtop Designer and press Clear for the parts");

		raw("tooltip.pack.empty", "Holds no engine: a Benchtop Designer packs one");
		raw("tooltip.pack.size", "%1$s size, stands in %2$s, unpacks to %3$s blocks");
		raw("tooltip.pack.run", "Place it, give it fuel, and put a powered Starter against it");
		raw("tooltip.pack.unpack", "Sneak and wrench the placed engine to unpack it");
		raw("tooltip.pack_casing", "A Benchtop Designer packs an engine into this; unpacking gives it back");
	}

	private static void raw(String key, String value) {
		REGISTRATE.addRawLang(CreateEngines.MOD_ID + "." + key, value);
	}
}
