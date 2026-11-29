package com.createengines.config;

import java.util.LinkedHashMap;
import java.util.Map;

import com.createengines.engine.sim.Balance;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The finer balance settings of the server config, in their own sections of the file {@link CEConfig} owns. Every one is
 * a multiplier, 1 by default, and each key is spelled as the {@link Balance} field it is copied into.
 */
public final class CEBalanceConfig {

	private static final Map<String, ModConfigSpec.DoubleValue> BY_KEY = new LinkedHashMap<>();

	private CEBalanceConfig() {
	}

	/** Adds these settings to the server config being built, listing each by its path in {@code byPath}. */
	static void define(ModConfigSpec.Builder builder, Map<String, ModConfigSpec.ConfigValue<?>> byPath) {
		builder.comment("How an engine is rated and started, and the refinery.")
			.push("engine");
		value("engine.roughnessPenalty", builder.comment(
				"The rating an engine loses for uneven running. 0 rates rough engines as smooth ones.")
			.defineInRange("roughnessPenalty", 1.0, 0.0, 2.0));
		value("engine.starterStress", builder.comment(
				"Stress a starter's input shaft feels while it turns an engine over.")
			.defineInRange("starterStress", 1.0, 0.0, 10.0));
		value("engine.refiningSpeed", builder.comment(
				"Feed a refining column passes each tick.")
			.defineInRange("refiningSpeed", 1.0, 0.1, 10.0));
		builder.pop();
		builder.comment("The wear mode (features.wearMode) part by part. Nothing here does anything while the mode is off.")
			.push("wear");
		value("wear.pistonWear", builder.comment(
				"How fast pistons wear in the wear mode, on top of balance.wearRate. 0 stops it.")
			.defineInRange("pistonWear", 1.0, 0.0, 10.0));
		value("wear.rodWear", builder.comment(
				"How fast connecting rods wear in the wear mode, on top of balance.wearRate. 0 stops it.")
			.defineInRange("rodWear", 1.0, 0.0, 10.0));
		value("wear.gasketWear", builder.comment(
				"How fast head gaskets wear in the wear mode, on top of balance.wearRate. 0 stops it.")
			.defineInRange("gasketWear", 1.0, 0.0, 10.0));
		value("wear.sealWear", builder.comment(
				"How fast a rotor's apex seals wear in the wear mode, on top of balance.wearRate. 0 stops it.")
			.defineInRange("sealWear", 1.0, 0.0, 10.0));
		value("wear.turboWear", builder.comment(
				"How fast turbochargers wear in the wear mode, on top of balance.wearRate. 0 stops it.")
			.defineInRange("turboWear", 1.0, 0.0, 10.0));
		value("wear.plugWear", builder.comment(
				"How fast spark plugs wear in the wear mode, on top of balance.wearRate. 0 stops it.")
			.defineInRange("plugWear", 1.0, 0.0, 10.0));
		value("wear.knockWear", builder.comment(
				"The extra piston wear a knocking engine takes in the wear mode. 0 makes knock harmless to pistons.")
			.defineInRange("knockWear", 1.0, 0.0, 10.0));
		value("wear.batteryWear", builder.comment(
				"How fast drawing charge wears a battery in the wear mode, on top of balance.wearRate. 0 stops it.")
			.defineInRange("batteryWear", 1.0, 0.0, 10.0));
		value("wear.failureChance", builder.comment(
				"The chance that a badly worn rod, gasket, apex seal set or turbo fails. 0 means worn parts never",
				"fail.")
			.defineInRange("failureChance", 1.0, 0.0, 10.0));
		value("wear.seizeRate", builder.comment(
				"How fast a cylinder running dry (or far too hot) works towards seizing in the wear mode. 0 means",
				"pistons never seize.")
			.defineInRange("seizeRate", 1.0, 0.0, 10.0));
		builder.pop();
		builder.comment("Oil, coolant, soot and the friction they govern.")
			.push("fluids");
		value("fluids.oilUse", builder.comment(
				"Engine oil used for each turn of each moving part.")
			.defineInRange("oilUse", 1.0, 0.05, 10.0));
		value("fluids.oilAgeRate", builder.comment(
				"How fast engine oil goes off with use. Needs oilAgeing.")
			.defineInRange("oilAgeRate", 1.0, 0.0, 10.0));
		value("fluids.oilDilutionRate", builder.comment(
				"How fast unburned fuel thins the oil of a rich-running engine. Needs oilDilution.")
			.defineInRange("oilDilutionRate", 1.0, 0.0, 10.0));
		value("fluids.coolantUse", builder.comment(
				"Coolant used to carry off the same heat, and boiled off by a radiator.")
			.defineInRange("coolantUse", 1.0, 0.05, 10.0));
		value("fluids.dryFriction", builder.comment(
				"The extra friction of an engine short of oil. 0 lets a dry engine turn as freely as an oiled one.")
			.defineInRange("dryFriction", 1.0, 0.0, 3.0));
		value("fluids.coldFriction", builder.comment(
				"The extra friction of a cold engine. Needs engineTemperature.")
			.defineInRange("coldFriction", 1.0, 0.0, 3.0));
		value("fluids.sootYield", builder.comment(
				"Soot a Soot Trap gathers from the same unburned fuel. 0 gathers none.")
			.defineInRange("sootYield", 1.0, 0.0, 10.0));
		value("fluids.sparkFoulingRate", builder.comment(
				"How fast a spark plug fouls on a rich mixture. Needs sparkFouling.")
			.defineInRange("sparkFoulingRate", 1.0, 0.0, 10.0));
		builder.pop();
		builder.comment("Turbochargers, superchargers, intercoolers and radiators.")
			.push("induction");
		value("induction.turboResponse", builder.comment(
				"How quickly turbochargers spool up and down: at 2 the wheels act half as heavy.")
			.defineInRange("turboResponse", 1.0, 0.25, 4.0));
		value("induction.turboBackPressure", builder.comment(
				"The exhaust back-pressure a turbine puts on its engine.")
			.defineInRange("turboBackPressure", 1.0, 0.0, 3.0));
		value("induction.antiLagFuel", builder.comment(
				"Fuel anti-lag burns for the same effect.")
			.defineInRange("antiLagFuel", 1.0, 0.1, 10.0));
		value("induction.intercooling", builder.comment(
				"How much of the compressed air's extra heat an Intercooler takes out.")
			.defineInRange("intercooling", 1.0, 0.0, 1.5));
		value("induction.superchargerStress", builder.comment(
				"Stress a Supercharger puts on its shaft for the boost it makes.")
			.defineInRange("superchargerStress", 1.0, 0.0, 10.0));
		value("induction.radiatorStrength", builder.comment(
				"Heat a Radiator sheds.")
			.defineInRange("radiatorStrength", 1.0, 0.1, 10.0));
		builder.pop();
		builder.comment("Batteries, spark, alternators and electric starting.")
			.push("electric");
		value("electric.sparkCost", builder.comment(
				"Battery charge one spark takes.")
			.defineInRange("sparkCost", 1.0, 0.1, 10.0));
		value("electric.batteryColdLoss", builder.comment(
				"The share of its charge the cold keeps back from a battery. Needs batteryCold.")
			.defineInRange("batteryColdLoss", 1.0, 0.0, 2.0));
		value("electric.crankingDrawRate", builder.comment(
				"Battery charge a starter draws while it turns a spark engine over. Needs crankingDraw.")
			.defineInRange("crankingDrawRate", 1.0, 0.0, 10.0));
		value("electric.alternatorCharge", builder.comment(
				"Battery charge an Alternator makes at the same shaft speed. Forge Energy output is set by",
				"balance.alternatorEnergy.")
			.defineInRange("alternatorCharge", 1.0, 0.0, 10.0));
		value("electric.alternatorStress", builder.comment(
				"Stress an Alternator puts on its shaft while it charges or supplies.")
			.defineInRange("alternatorStress", 1.0, 0.0, 10.0));
		value("electric.electricStarterSpeed", builder.comment(
				"The speed a starter turns an engine at on battery power alone, against the usual 48 RPM.")
			.defineInRange("electricStarterSpeed", 1.0, 0.5, 3.0));
		builder.pop();
		BY_KEY.values()
			.forEach(value -> byPath.put(String.join(".", value.getPath()), value));
	}

	private static void value(String path, ModConfigSpec.DoubleValue value) {
		BY_KEY.put(path.substring(path.indexOf('.') + 1), value);
	}

	/** Every setting here by its key, which is also the name of its {@link Balance} field. */
	public static Map<String, ModConfigSpec.DoubleValue> values() {
		return java.util.Collections.unmodifiableMap(BY_KEY);
	}

	/** A setting's minimum and maximum, from the spec the file is checked against. */
	public static double[] range(String key) {
		ModConfigSpec.ValueSpec spec = CEConfig.SPEC.getSpec()
			.get(BY_KEY.get(key)
				.getPath());
		ModConfigSpec.Range<Double> range = spec.getRange();
		return new double[] {range.getMin(), range.getMax()};
	}

	/** Copies the settings as they are now to {@link Balance}. */
	static void apply() {
		BY_KEY.forEach((key, value) -> {
			try {
				Balance.class.getField(key)
					.setDouble(null, value.get());
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException("no Balance field for the setting " + key, e);
			}
		});
	}
}
