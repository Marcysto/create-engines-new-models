package com.createengines.config;

import java.util.LinkedHashMap;
import java.util.Map;

import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Per-player effects: what an engine looks and sounds like, which costs a player's frame rate and nobody else's. */
public final class CEClientConfig {

	/** The 2.0 file. The 1.x one is {@link ConfigCarryOver#OLD_CLIENT_FILE}. */
	public static final String FILE = "create_engines-v2-client.toml";

	public static final ModConfigSpec SPEC;
	public static final ModConfigSpec.BooleanValue PARTICLES;
	public static final ModConfigSpec.BooleanValue PHOTOSENSITIVE;
	public static final ModConfigSpec.BooleanValue ENGINE_SHAKE;
	public static final ModConfigSpec.BooleanValue EXHAUST_FLAMES;
	public static final ModConfigSpec.BooleanValue HEAT_STEAM;
	public static final ModConfigSpec.BooleanValue CAMERA_RUMBLE;
	public static final ModConfigSpec.DoubleValue CAMERA_RUMBLE_STRENGTH;
	public static final ModConfigSpec.DoubleValue ENGINE_SHAKE_STRENGTH;
	public static final ModConfigSpec.BooleanValue CHAMBER_GAS;
	public static final ModConfigSpec.BooleanValue EXHAUST_GLOW;
	public static final ModConfigSpec.DoubleValue TURBO_VOLUME;
	public static final ModConfigSpec.DoubleValue SUPERCHARGER_VOLUME;
	public static final ModConfigSpec.DoubleValue STARTER_VOLUME;
	public static final ModConfigSpec.DoubleValue BANG_VOLUME;
	public static final ModConfigSpec.DoubleValue EFFECT_DENSITY;
	public static final ModConfigSpec.DoubleValue BOOST_VOLUME;
	public static final ModConfigSpec.DoubleValue ENGINE_NOTE_VOLUME;
	public static final ModConfigSpec.DoubleValue MECHANICAL_VOLUME;
	public static final ModConfigSpec.EnumValue<Temperatures.Unit> TEMPERATURE_UNIT;

	private static final ModConfigSpec.BooleanValue CARRIED_OVER;

	private static final Map<String, ModConfigSpec.ConfigValue<?>> BY_PATH = new LinkedHashMap<>();

	static {
		ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
		builder.comment("What an engine looks like: particles, flashes, shake and steam. Volumes are in [volume].")
			.push("effects");
		PARTICLES = value("effects.particles", builder.comment("Flame, sparks, smoke, steam and the gas drawn through a cylinder. Off, engines run without particles.")
			.define("particles", true));
		EFFECT_DENSITY = value("effects.density", builder.comment("How often each cylinder may bang and puff, against the default. Below 1 thins the",
				"effects out (kind to frame rate on a big engine), above 1 allows more.")
			.defineInRange("density", 1.0, 0.1, 4.0));
		PHOTOSENSITIVE = value("effects.photosensitive", builder.comment("Photosensitive mode. Takes out everything that flashes or flickers: the flash and fireball of a",
				"firing, flame and sparks at the exhaust and intake, and the glowing gas and flame tongues drawn inside each",
				"cylinder. Smoke, steam, sound and the rest of the effects are unchanged.")
			.define("photosensitive", false));
		ENGINE_SHAKE = value("effects.engineShake", builder.comment("A rough engine's pistons slap about in their bores and shake dust off the block. Off, they run straight.")
			.define("engineShake", true));
		EXHAUST_FLAMES = value("effects.exhaustFlames", builder.comment("Flames, sparks and backfire fireballs at exhaust and intake openings. Off, smoke and sound stay.")
			.define("exhaustFlames", true));
		HEAT_STEAM = value("effects.heatSteam", builder.comment("Rain boiling off a hot engine, steam from an overheating one and the shimmer over a dry-cooled one.")
			.define("heatSteam", true));
		CAMERA_RUMBLE = value("effects.cameraRumble", builder.comment("Standing beside a big, slow engine under load, the view shakes very slightly. Vanilla's",
				"Distortion Effects slider scales it, and at 0 there is none. Off, the view stays still.")
			.define("cameraRumble", true));
		CAMERA_RUMBLE_STRENGTH = value("effects.cameraRumbleStrength", builder.comment("How hard the view shakes beside a big engine: 2 is twice the default shake, 0 none.",
				"Needs cameraRumble. Distortion Effects still scales it.")
			.defineInRange("cameraRumbleStrength", 1.0, 0.0, 3.0));
		ENGINE_SHAKE_STRENGTH = value("effects.engineShakeStrength", builder.comment("How far a rough engine's pistons slap about, and how much dust they shake off: 2 is twice the default.",
				"Needs engineShake.")
			.defineInRange("engineShakeStrength", 1.0, 0.0, 2.0));
		CHAMBER_GAS = value("effects.chamberGas", builder.comment("The gas, fire and smoke shown moving inside each cylinder. Off, the bores are empty; the bang, the exhaust",
				"and the other particles stay. Needs particles.")
			.define("chamberGas", true));
		EXHAUST_GLOW = value("effects.exhaustGlow", builder.comment("The glow of a hot exhaust pipe. Off, pipes look the same hot or cold.")
			.define("exhaustGlow", true));
		builder.pop();
		builder.comment("How loud each part of an engine is. Looks are in [effects].")
			.push("volume");
		BANG_VOLUME = value("volume.bang", builder.comment("Volume of a cylinder's firing bang. 0 mutes it.")
			.defineInRange("bang", 1.0, 0.0, 2.0));
		ENGINE_NOTE_VOLUME = value("volume.engineNote", builder.comment("Volume of the engine's exhaust note, made up from its speed and firing order as it runs.",
				"0 mutes it, and each cylinder's bang plays at full volume instead.")
			.defineInRange("engineNote", 1.0, 0.0, 2.0));
		MECHANICAL_VOLUME = value("volume.mechanical", builder.comment("Volume of an engine's own noises besides its exhaust: the squeal of dry bearings,",
				"the cough as it catches and dies, and hot metal ticking as it cools. 0 mutes them.")
			.defineInRange("mechanical", 1.0, 0.0, 2.0));
		BOOST_VOLUME = value("volume.boost", builder.comment("Volume of turbocharger whistle and blow-off and the supercharger whine. 0 mutes them.")
			.defineInRange("boost", 1.0, 0.0, 2.0));
		TURBO_VOLUME = value("volume.turbo", builder.comment("Volume of turbochargers alone (whistle, blow-off and wastegate), on top of boost. 0 mutes them.")
			.defineInRange("turbo", 1.0, 0.0, 2.0));
		SUPERCHARGER_VOLUME = value("volume.supercharger", builder.comment("Volume of the supercharger whine alone, on top of boost. 0 mutes it.")
			.defineInRange("supercharger", 1.0, 0.0, 2.0));
		STARTER_VOLUME = value("volume.starter", builder.comment("Volume of a Starter: its pinion and the whir as it cranks. 0 mutes it.")
			.defineInRange("starter", 1.0, 0.0, 1.0));
		builder.pop();
		builder.comment("How numbers are shown to you.")
			.push("units");
		TEMPERATURE_UNIT = value("units.temperature", builder.comment("The unit temperatures are shown in: goggles, the Black Box and the recipe viewers.",
				"CELSIUS or FAHRENHEIT. Only the text changes; the API and saved data stay in Celsius. A Display Link's Engine Temperature source has its own unit choice in the link's settings.")
			.defineEnum("temperature", Temperatures.Unit.CELSIUS));
		builder.pop();
		builder.comment("Set once the 1.x file has been read. Leave it alone.")
			.push("meta");
		CARRIED_OVER = builder.define("carriedOver", false);
		builder.pop();
		SPEC = builder.build();
	}

	private static <T extends ModConfigSpec.ConfigValue<?>> T value(String path, T value) {
		BY_PATH.put(path, value);
		return value;
	}

	/** The first time the 2.0 file loads, carries every value over from the 1.x file beside it. */
	public static void onConfig(ModConfigEvent event) {
		if (event.getConfig().getSpec() == SPEC && event instanceof ModConfigEvent.Loading)
			ConfigFiles.carryOver(event.getConfig(), ConfigCarryOver.OLD_CLIENT_FILE, ConfigCarryOver.CLIENT, BY_PATH,
				CARRIED_OVER);
	}

	private CEClientConfig() {
	}

	public static boolean particles() {
		return PARTICLES.get();
	}

	/** Whether flashing and flickering effects are left out; see the setting's comment. */
	public static boolean photosensitive() {
		return PHOTOSENSITIVE.get();
	}

	/** Whether a rough engine is drawn bucking. */
	public static boolean engineShake() {
		return ENGINE_SHAKE.get();
	}

	/** Whether flame and sparks are drawn at openings: not when switched off, nor in photosensitive mode. */
	public static boolean exhaustFlames() {
		return EXHAUST_FLAMES.get() && !PHOTOSENSITIVE.get();
	}

	/** Whether a hot engine steams and shimmers. */
	public static boolean heatSteam() {
		return HEAT_STEAM.get();
	}

	/** Whether the view shakes very slightly beside a big engine; see the setting's comment. */
	public static boolean cameraRumble() {
		return CAMERA_RUMBLE.get();
	}

	/** How many times the default shake the view is given. */
	public static double cameraRumbleStrength() {
		return CAMERA_RUMBLE_STRENGTH.get();
	}

	/** How many times the default a rough engine bucks: 0 when it is switched off. */
	public static float engineShakeStrength() {
		return engineShake() ? ENGINE_SHAKE_STRENGTH.get()
			.floatValue() : 0;
	}

	/** Whether the inside of a cylinder is drawn: never without particles. */
	public static boolean chamberGas() {
		return particles() && CHAMBER_GAS.get();
	}

	/** Whether a hot exhaust pipe glows. */
	public static boolean exhaustGlow() {
		return EXHAUST_GLOW.get();
	}

	/** A turbocharger's volume: its own setting over {@code volume.boost}. */
	public static float turboVolume() {
		return boostVolume() * TURBO_VOLUME.get()
			.floatValue();
	}

	/** A supercharger's volume, the same way. */
	public static float superchargerVolume() {
		return boostVolume() * SUPERCHARGER_VOLUME.get()
			.floatValue();
	}

	public static float starterVolume() {
		return STARTER_VOLUME.get()
			.floatValue();
	}

	public static float bangVolume() {
		return BANG_VOLUME.get()
			.floatValue();
	}

	public static float engineNoteVolume() {
		return ENGINE_NOTE_VOLUME.get()
			.floatValue();
	}

	public static float mechanicalVolume() {
		return MECHANICAL_VOLUME.get()
			.floatValue();
	}

	public static float boostVolume() {
		return BOOST_VOLUME.get()
			.floatValue();
	}

	public static Temperatures.Unit temperatureUnit() {
		return TEMPERATURE_UNIT.get();
	}

	public static double effectDensity() {
		return EFFECT_DENSITY.get();
	}
}
