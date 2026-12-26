package com.createengines.gametest;

import java.util.List;
import java.util.function.Consumer;

import com.createengines.engine.sim.Tuning;

/** One tuning setting and the two values {@link SmokeAuditGameTests}' sweep gives it. */
record TuningKnob(String name, Consumer<Double> set, double min, double max) {

	static final List<TuningKnob> NUMBERS = List.of(new TuningKnob("precisionBonus", v -> Tuning.precisionBonus = v, 0, 2),
		new TuningKnob("boostStrength", v -> Tuning.boostStrength = v, 0, 2),
		new TuningKnob("rotaryPower", v -> Tuning.rotaryPower = v, 0.25, 2),
		new TuningKnob("fuelConsumption", v -> Tuning.fuelConsumption = v, 0.05, 20),
		new TuningKnob("torsionalFlex", v -> Tuning.torsionalFlex = v, 0, 2),
		new TuningKnob("wearRate", v -> Tuning.wearRate = v, 0, 10),
		new TuningKnob("revResponse", v -> Tuning.revResponse = v, 0.5, 4),
		new TuningKnob("coolingBonus", v -> Tuning.coolingBonus = v, 0, 3),
		new TuningKnob("overheatPenalty", v -> Tuning.overheatPenalty = v, 0, 1),
		new TuningKnob("heatPerFuel", v -> Tuning.heatPerFuel = v, 0, 10),
		new TuningKnob("heatRecovery", v -> Tuning.heatRecovery = v, 0.1, 10),
		new TuningKnob("altitudeStart", v -> Tuning.altitudeStart = v, -64, 100000),
		new TuningKnob("altitudeScale", v -> Tuning.altitudeScale = v, 1, 100000),
		new TuningKnob("altitudeFloor", v -> Tuning.altitudeFloor = v, 0.01, 1));
	static final List<TuningKnob> SWITCHES = List.of(new TuningKnob("forcedInduction", v -> Tuning.forcedInduction = v > 0, 0, 1),
		new TuningKnob("sparkFouling", v -> Tuning.sparkFouling = v > 0, 0, 1),
		new TuningKnob("oilDilution", v -> Tuning.oilDilution = v > 0, 0, 1),
		new TuningKnob("oilAgeing", v -> Tuning.oilAgeing = v > 0, 0, 1),
		new TuningKnob("engineTemperature", v -> Tuning.engineTemperature = v > 0, 0, 1),
		new TuningKnob("batteryCold", v -> Tuning.batteryCold = v > 0, 0, 1),
		new TuningKnob("crankingDraw", v -> Tuning.crankingDraw = v > 0, 0, 1),
		new TuningKnob("pilotInjection", v -> Tuning.pilotInjection = v > 0, 0, 1),
		new TuningKnob("rotaryEngines", v -> Tuning.rotaryEngines = v > 0, 0, 1),
		new TuningKnob("heatRecoveryEnabled", v -> Tuning.heatRecoveryEnabled = v > 0, 0, 1),
		new TuningKnob("altitudeThinning", v -> Tuning.altitudeThinning = v > 0, 0, 1),
		new TuningKnob("propWash", v -> Tuning.propWash = v > 0, 0, 1),
		new TuningKnob("sableAirPressure", v -> Tuning.sableAirPressure = v > 0, 0, 1),
		new TuningKnob("biomeIntakeAir", v -> Tuning.biomeIntakeAir = v > 0, 0, 1),
		new TuningKnob("fuelFire", v -> Tuning.fuelFire = v > 0, 0, 1),
		new TuningKnob("fuelFireByVolatility", v -> Tuning.fuelFireByVolatility = v > 0, 0, 1),
		new TuningKnob("fuelFireLeavesFire", v -> Tuning.fuelFireLeavesFire = v > 0, 0, 1),
		new TuningKnob("meterAllHeads", v -> Tuning.meterAllHeads = v > 0, 0, 1),
		new TuningKnob("smoothRoughness", v -> Tuning.smoothRoughness = v > 0, 0, 1),
		new TuningKnob("quickThrottle", v -> Tuning.quickThrottle = v > 0, 0, 1),
		new TuningKnob("wearMode", v -> Tuning.wearMode = v > 0, 0, 1));
}
