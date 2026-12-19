package com.createengines.gametest;

import java.util.List;
import java.util.TreeSet;

import com.createengines.engine.sim.Tuning;
import com.createengines.smoke.SmokeReport;

/**
 * One config setting that is not a {@code Tuning} field, with its range and whether an engine may fail to form at its minimum.
 * {@link #ALL} is what the config sweep in {@link SmokeAuditGameTests} runs.
 */
record ConfigKnob(String name, net.neoforged.neoforge.common.ModConfigSpec.ConfigValue<? extends Number> value, double min,
				  double max, boolean mayLoseTheEngine) {

	static final List<ConfigKnob> ALL = List.of(
		new ConfigKnob("stressPerTorque", com.createengines.config.CEConfig.STRESS_PER_TORQUE, 1, 10000, false),
		new ConfigKnob("journalInertia", com.createengines.config.CEConfig.JOURNAL_INERTIA, 0, 100, false),
		new ConfigKnob("throwInertia", com.createengines.config.CEConfig.THROW_INERTIA, 0, 100, false),
		new ConfigKnob("flywheelInertia", com.createengines.config.CEConfig.FLYWHEEL_INERTIA, 0, 100, false),
		new ConfigKnob("castFlywheelInertia", com.createengines.config.CEConfig.CAST_FLYWHEEL_INERTIA, 0, 100, false),
		new ConfigKnob("dualMassPrimaryInertia", com.createengines.config.CEConfig.DUAL_MASS_PRIMARY_INERTIA, 0, 100, false),
		new ConfigKnob("dualMassSecondaryInertia", com.createengines.config.CEConfig.DUAL_MASS_SECONDARY_INERTIA, 0, 100, false),
		new ConfigKnob("dualMassResonance", com.createengines.config.CEConfig.DUAL_MASS_RESONANCE, 1, 100000, false),
		new ConfigKnob("bearingFriction", com.createengines.config.CEConfig.BEARING_FRICTION, 0, 10, false),
		new ConfigKnob("maxCrankSegments", com.createengines.config.CEConfig.MAX_CRANK_SEGMENTS, 1, 1024, true),
		new ConfigKnob("maxManifoldBlocks", com.createengines.config.CEConfig.MAX_MANIFOLD_BLOCKS, 1, 4096, true),
		new ConfigKnob("maxCoupledLines", com.createengines.config.CEConfig.MAX_COUPLED_LINES, 1, 64, true),
		new ConfigKnob("maxCouplingWalk", com.createengines.config.CEConfig.MAX_COUPLING_WALK, 1, 8192, true),
		new ConfigKnob("maxBankBatteries", com.createengines.config.CEConfig.MAX_BANK_BATTERIES, 1, 32768, false),

		new ConfigKnob("throttleIdleMin", com.createengines.config.CEConfig.THROTTLE_IDLE_MIN, 5, 100, false),
		new ConfigKnob("throttleIdleMax", com.createengines.config.CEConfig.THROTTLE_IDLE_MAX, 5, 100, false),
		new ConfigKnob("throttleWideMin", com.createengines.config.CEConfig.THROTTLE_WIDE_MIN, 5, 100, false),
		new ConfigKnob("throttleWideMax", com.createengines.config.CEConfig.THROTTLE_WIDE_MAX, 100, 150, false),
		new ConfigKnob("alternatorEnergy", com.createengines.config.CEConfig.ALTERNATOR_ENERGY, 0, 100, false),
		new ConfigKnob("firstGearRatio", com.createengines.config.CEConfig.FIRST_GEAR_RATIO, 1.5, 40, false),
		new ConfigKnob("reverseRatio", com.createengines.config.CEConfig.REVERSE_RATIO, 0.5, 40, false),
		new ConfigKnob("rpmScale", com.createengines.config.CEConfig.RPM_SCALE, 0.25, 12, false),
		new ConfigKnob("wearRate", com.createengines.config.CEConfig.WEAR_RATE, 0, 10, false),
		new ConfigKnob("pollutionRate", com.createengines.config.CEConfig.POLLUTION_RATE, 0, 10, false),
		new ConfigKnob("carbonRate", com.createengines.config.CEConfig.CARBON_RATE, 0, 10, false),
		new ConfigKnob("sulfurRate", com.createengines.config.CEConfig.SULFUR_RATE, 0, 10, false),
		new ConfigKnob("pollutionAreaCap", com.createengines.config.CEConfig.POLLUTION_AREA_CAP, 0, 100000, false),
		new ConfigKnob("pollutionEngineCeiling", com.createengines.config.CEConfig.POLLUTION_ENGINE_CEILING, 0, 100000, false));

	/**
	 * Every setting in the config file is swept: here, or by the tuning sweep because {@code CEConfig.applyTuning} copies it to
	 * {@link Tuning} (which checks its own fields are all swept). A new setting that is in neither fails by its path.
	 */
	static void checkCoverage(SmokeReport report) {
		var config = com.createengines.config.CEConfig.class;
		java.util.Set<Object> covered = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
		for (ConfigKnob knob : ALL)
			covered.add(knob.value());
		// Not a number, so no knob: the sweep gives it a variant of its own
		covered.add(com.createengines.config.CEConfig.POLLUTED_INTAKE);
		TreeSet<String> tuningNames = new TreeSet<>();
		for (var field : Tuning.class.getDeclaredFields())
			tuningNames.add(field.getName()
				.toLowerCase(java.util.Locale.ROOT));
		// The finer settings have a sweep of their own, BalanceSweepGameTests, over every Balance field
		for (var field : com.createengines.engine.sim.Balance.class.getDeclaredFields())
			tuningNames.add(field.getName()
				.toLowerCase(java.util.Locale.ROOT));
		TreeSet<String> missed = new TreeSet<>();
		for (var entry : com.createengines.config.CEConfig.values()
			.entrySet()) {
			String path = entry.getKey();
			String key = path.substring(path.lastIndexOf('.') + 1)
				.toLowerCase(java.util.Locale.ROOT);
			// Two keys are not spelled like their field: the output scale and the switch of heat recovery
			boolean tuned = tuningNames.contains(key) || path.equals("heat.heatRecoveryOutput");
			// The pollution switch only gates another mod's gas, which the rates swept here at 0 cover
			if (!covered.contains(entry.getValue()) && !tuned && !path.equals("exhaust.pollution"))
				missed.add(path);
		}
		report.check("config", "every setting of " + config.getSimpleName() + " is swept", missed.isEmpty(), "not swept: " + missed);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	void set(double setting) {
		var config = (net.neoforged.neoforge.common.ModConfigSpec.ConfigValue) value();
		if (value() instanceof net.neoforged.neoforge.common.ModConfigSpec.IntValue)
			config.set((int) Math.round(setting));
		else
			config.set(setting);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	static void restore(java.util.Map<ConfigKnob, Number> originals) {
		for (var entry : originals.entrySet())
			((net.neoforged.neoforge.common.ModConfigSpec.ConfigValue) entry.getKey().value()).set(entry.getValue());
	}
}
