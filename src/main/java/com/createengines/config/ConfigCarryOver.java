package com.createengines.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Where each setting of an older config went. Plain Java: the config classes need the game, this does not, so a test can
 * hold the tables against the lists of every older key.
 * <p>
 * The keys were regrouped twice. 2.0 split the 1.x server file's {@code [engine]} table and moved the client's volumes to
 * {@code [volume]}, in new files that read the 1.x ones beside them. The server file was later regrouped by what a setting
 * is about ({@code [fuel]}, {@code [heat]}, {@code [wear]} and so on) under the same file name, see {@link ConfigRegroup}.
 * A setting's name and meaning never changed, only where it lives and, for some client ones, how it is spelt, so nobody's
 * settings reset.
 */
public final class ConfigCarryOver {

	/** The 1.x server file, next to the current one. */
	public static final String OLD_SERVER_FILE = "create_engines-server.toml";

	/** The 1.x client file, next to the current one in {@code config}. */
	public static final String OLD_CLIENT_FILE = "create_engines-client.toml";

	/** A server key as 2.0 to 2.4 spelt it, to its key now. Every key is listed, moved or not. */
	public static final Map<String, String> REGROUP = new LinkedHashMap<>();

	/**
	 * Settings added after that regrouping. No older file has them, so they have nowhere to be carried from and take their
	 * default. A new setting goes here, never in {@link #REGROUP}.
	 */
	public static final Set<String> ADDED_SINCE_REGROUP = Set.of("altitude.biomeIntakeAir", "induction.nitrousGain", "induction.nitrousUse", "heat.propWash",
		"power.smoothRoughness", "transmission.firstGearRatio", "transmission.reverseRatio", "crankshaft.quickThrottle",
		"fuel.fuelFireLeavesFire");

	/** Under {@code [meta]}: the major version whose changed defaults a server file has had. */
	public static final String DEFAULTS_KEY = "defaults";
	/** That version now. */
	public static final int DEFAULTS = 3;

	/** A 1.x server key to its key now. */
	public static final Map<String, String> SERVER = new LinkedHashMap<>();

	/** Old client key to new key. */
	public static final Map<String, String> CLIENT = new LinkedHashMap<>();

	static {
		regroup("power", "calibration", "stressPerTorque");
		regroup("power", "balance", "precisionBonus rpmScale rotaryPower");
		regroup("power", "engine", "roughnessPenalty");
		regroup("power", "features", "rotaryEngines");
		regroup("crankshaft", "balance", "revResponse torsionalFlex");
		regroup("crankshaft", "calibration", "journalInertia throwInertia bearingFriction flywheelInertia "
			+ "castFlywheelInertia dualMassPrimaryInertia dualMassSecondaryInertia dualMassResonance");
		regroup("fuel", "balance", "fuelConsumption");
		regroup("fuel", "features", "meterAllHeads pilotInjection");
		regroup("fuel", "engine", "refiningSpeed");
		regroup("fuel", "compat", "fuelFire fuelFireByVolatility");
		regroup("induction", "features", "forcedInduction");
		regroup("induction", "balance", "boostStrength");
		regroup("induction", "induction", "turboResponse turboBackPressure antiLagFuel intercooling superchargerStress");
		regroup("heat", "features", "engineTemperature heatRecovery");
		regroup("heat", "balance", "heatPerFuel coolingBonus overheatPenalty heatRecoveryOutput");
		regroup("heat", "fluids", "coldFriction coolantUse");
		regroup("heat", "induction", "radiatorStrength");
		regroup("oil", "fluids", "oilUse dryFriction oilAgeRate oilDilutionRate");
		regroup("oil", "features", "oilAgeing oilDilution");
		regroup("electrical", "features", "sparkFouling batteryCold crankingDraw");
		regroup("electrical", "fluids", "sparkFoulingRate");
		regroup("electrical", "electric",
			"sparkCost batteryColdLoss crankingDrawRate electricStarterSpeed alternatorCharge alternatorStress");
		regroup("electrical", "engine", "starterStress");
		regroup("electrical", "balance", "alternatorEnergy");
		regroup("exhaust", "fluids", "sootYield");
		regroup("exhaust", "compat",
			"pollution pollutionRate carbonRate sulfurRate pollutionAreaCap pollutionEngineCeiling pollutedIntake");
		regroup("altitude", "compat", "altitudeThinning sableAirPressure altitudeStart altitudeScale altitudeFloor");
		regroup("wear", "features", "wearMode");
		regroup("wear", "balance", "wearRate");
		regroup("wear", "wear",
			"pistonWear rodWear gasketWear sealWear turboWear plugWear knockWear batteryWear failureChance seizeRate");
		regroup("limits", "limits", "maxCrankSegments maxManifoldBlocks maxCoupledLines maxCouplingWalk maxBankBatteries "
			+ "throttleIdleMin throttleIdleMax throttleWideMin throttleWideMax");

		// 1.x to the name 2.0 gave it, then on to where that is now
		for (String key : List.of("stressPerTorque", "journalInertia", "throwInertia", "flywheelInertia",
			"castFlywheelInertia", "bearingFriction"))
			fromOneX("engine." + key, "calibration." + key);
		for (String key : List.of("maxCrankSegments", "maxManifoldBlocks", "maxCoupledLines", "maxCouplingWalk"))
			fromOneX("engine." + key, "limits." + key);
		for (String key : List.of("fuelConsumption", "precisionBonus", "boostStrength", "rotaryPower", "heatRecoveryOutput",
			"coolingBonus", "torsionalFlex", "alternatorEnergy"))
			fromOneX("balance." + key, "balance." + key);
		for (String key : List.of("forcedInduction", "sparkFouling", "oilDilution", "oilAgeing", "engineTemperature",
			"pilotInjection", "rotaryEngines", "heatRecovery"))
			fromOneX("features." + key, "features." + key);

		CLIENT.put("effects.engineParticles", "effects.particles");
		CLIENT.put("effects.effectDensity", "effects.density");
		CLIENT.put("effects.bangVolume", "volume.bang");
		CLIENT.put("effects.engineNoteVolume", "volume.engineNote");
		CLIENT.put("effects.mechanicalVolume", "volume.mechanical");
		CLIENT.put("effects.boostVolume", "volume.boost");
	}

	private static void regroup(String section, String oldSection, String keys) {
		for (String key : keys.split(" "))
			REGROUP.put(oldSection + "." + key, section + "." + key);
	}

	private static void fromOneX(String oneX, String v2) {
		SERVER.put(oneX, REGROUP.get(v2));
	}

	private ConfigCarryOver() {
	}

	/**
	 * @param moved   the new key and the value it takes, in the table's order
	 * @param skipped old keys that are not in the table (a typo, or a key some other version added), and so were left behind
	 */
	public record Result(Map<String, Object> moved, List<String> skipped) {
	}

	/**
	 * A file from before the topic sections with every setting under its key now, in the order the new file lists them, a
	 * setting it did not have taking its default. A value already under its new key wins over one under the old.
	 *
	 * @param value    the file's value at a dotted path, or null where it has none
	 * @param defaults every setting's default by its dotted path, in the file's order
	 * @return empty when no setting is under an old key, so there is nothing to do
	 */
	public static Optional<Map<String, Object>> regrouped(Function<String, Object> value, Map<String, Object> defaults) {
		Map<String, Object> old = new LinkedHashMap<>();
		REGROUP.forEach((from, to) -> {
			Object had = from.equals(to) ? null : value.apply(from);
			if (had != null)
				old.put(to, had);
		});
		if (old.isEmpty())
			return Optional.empty();
		Map<String, Object> now = new LinkedHashMap<>();
		defaults.forEach((key, standard) -> {
			Object had = value.apply(key);
			now.put(key, had != null ? had : old.getOrDefault(key, standard));
		});
		return Optional.of(now);
	}

	/**
	 * What a file written by an earlier major version takes of the defaults 3.0 changed. Such a file holds the old default as
	 * if it had been chosen, so without this no existing server or modpack would see the change. A file that has had them
	 * ({@link #DEFAULTS_KEY}), or a new one, is left alone, so a value set afterwards is kept.
	 *
	 * @param value the file's value at a dotted path, or null where it has none
	 * @return the values to write, the marker among them; empty when nothing changes
	 */
	public static Map<String, Object> changedDefaults(Function<String, Object> value) {
		if (value.apply("meta." + DEFAULTS_KEY) != null || !Boolean.FALSE.equals(value.apply("altitude.biomeIntakeAir")))
			return Map.of();
		return Map.of("altitude.biomeIntakeAir", true, "meta." + DEFAULTS_KEY, DEFAULTS);
	}

	/**
	 * Works out what the old file's values become.
	 *
	 * @param table the old-to-new key table
	 * @param old   every value in the old file, by dotted path (a table's own entries, never the table)
	 */
	public static Result carry(Map<String, String> table, Map<String, Object> old) {
		Map<String, Object> moved = new LinkedHashMap<>();
		List<String> skipped = new ArrayList<>();
		for (Map.Entry<String, Object> entry : old.entrySet()) {
			String now = table.get(entry.getKey());
			if (now == null)
				skipped.add(entry.getKey());
			else if (entry.getValue() != null)
				moved.put(now, entry.getValue());
		}
		return new Result(moved, skipped);
	}
}
