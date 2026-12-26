package com.createengines.config;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import com.createengines.engine.sim.Tuning;

import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The server config, grouped by what a setting is about; the comment at the top of the file lists the groups. The
 * simulation's internal units are converted to Create's here.
 * <p>
 * The file is {@value #FILE}. Values written by an older version are carried over, see {@link ConfigCarryOver}.
 */
public final class CEConfig {

	/** In the game's config folder; a world's serverconfig folder may hold its own copy, which then wins there. */
	public static final String FILE = "create_engines-v2-server.toml";

	public static final ModConfigSpec SPEC;
	public static final ModConfigSpec.DoubleValue STRESS_PER_TORQUE;
	public static final ModConfigSpec.DoubleValue JOURNAL_INERTIA;
	public static final ModConfigSpec.DoubleValue THROW_INERTIA;
	public static final ModConfigSpec.DoubleValue FLYWHEEL_INERTIA;
	public static final ModConfigSpec.DoubleValue CAST_FLYWHEEL_INERTIA;
	public static final ModConfigSpec.DoubleValue DUAL_MASS_PRIMARY_INERTIA;
	public static final ModConfigSpec.DoubleValue DUAL_MASS_SECONDARY_INERTIA;
	public static final ModConfigSpec.DoubleValue DUAL_MASS_RESONANCE;
	public static final ModConfigSpec.DoubleValue BEARING_FRICTION;
	public static final ModConfigSpec.IntValue MAX_CRANK_SEGMENTS;
	public static final ModConfigSpec.IntValue MAX_MANIFOLD_BLOCKS;
	public static final ModConfigSpec.IntValue MAX_COUPLED_LINES;
	public static final ModConfigSpec.IntValue MAX_COUPLING_WALK;
	public static final ModConfigSpec.IntValue MAX_BANK_BATTERIES;
	public static final ModConfigSpec.IntValue THROTTLE_IDLE_MIN;
	public static final ModConfigSpec.IntValue THROTTLE_IDLE_MAX;
	public static final ModConfigSpec.IntValue THROTTLE_WIDE_MIN;
	public static final ModConfigSpec.IntValue THROTTLE_WIDE_MAX;

	public static final ModConfigSpec.DoubleValue FUEL_CONSUMPTION;
	public static final ModConfigSpec.DoubleValue PRECISION_BONUS;
	public static final ModConfigSpec.DoubleValue BOOST_STRENGTH;
	public static final ModConfigSpec.DoubleValue ROTARY_POWER;
	public static final ModConfigSpec.DoubleValue HEAT_RECOVERY;
	public static final ModConfigSpec.DoubleValue COOLING_BONUS;
	public static final ModConfigSpec.DoubleValue OVERHEAT_PENALTY;
	public static final ModConfigSpec.DoubleValue HEAT_PER_FUEL;
	public static final ModConfigSpec.DoubleValue TORSIONAL_FLEX;
	public static final ModConfigSpec.DoubleValue REV_RESPONSE;
	public static final ModConfigSpec.BooleanValue QUICK_THROTTLE;
	public static final ModConfigSpec.DoubleValue ALTERNATOR_ENERGY;
	public static final ModConfigSpec.DoubleValue RPM_SCALE;
	public static final ModConfigSpec.DoubleValue FIRST_GEAR_RATIO;
	public static final ModConfigSpec.DoubleValue REVERSE_RATIO;

	public static final ModConfigSpec.BooleanValue FORCED_INDUCTION;
	public static final ModConfigSpec.BooleanValue SPARK_FOULING;
	public static final ModConfigSpec.BooleanValue OIL_DILUTION;
	public static final ModConfigSpec.BooleanValue OIL_AGEING;
	public static final ModConfigSpec.BooleanValue ENGINE_TEMPERATURE;
	public static final ModConfigSpec.BooleanValue BATTERY_COLD;
	public static final ModConfigSpec.BooleanValue CRANKING_DRAW;
	public static final ModConfigSpec.BooleanValue PILOT_INJECTION;
	public static final ModConfigSpec.BooleanValue ROTARY_ENGINES;
	public static final ModConfigSpec.BooleanValue SMOOTH_ROUGHNESS;
	public static final ModConfigSpec.BooleanValue HEAT_RECOVERY_ENABLED;
	public static final ModConfigSpec.BooleanValue PROP_WASH;

	public static final ModConfigSpec.BooleanValue ALTITUDE_THINNING;
	public static final ModConfigSpec.BooleanValue SABLE_AIR_PRESSURE;
	public static final ModConfigSpec.BooleanValue BIOME_INTAKE_AIR;
	public static final ModConfigSpec.BooleanValue FUEL_FIRE;
	public static final ModConfigSpec.BooleanValue FUEL_FIRE_BY_VOLATILITY;
	public static final ModConfigSpec.BooleanValue FUEL_FIRE_LEAVES_FIRE;
	public static final ModConfigSpec.BooleanValue METER_ALL_HEADS;
	public static final ModConfigSpec.BooleanValue WEAR_MODE;
	public static final ModConfigSpec.DoubleValue WEAR_RATE;
	public static final ModConfigSpec.DoubleValue ALTITUDE_START;
	public static final ModConfigSpec.DoubleValue ALTITUDE_SCALE;
	public static final ModConfigSpec.DoubleValue ALTITUDE_FLOOR;
	public static final ModConfigSpec.BooleanValue POLLUTION;
	public static final ModConfigSpec.BooleanValue POLLUTED_INTAKE;
	public static final ModConfigSpec.DoubleValue POLLUTION_RATE;
	public static final ModConfigSpec.IntValue POLLUTION_AREA_CAP;
	public static final ModConfigSpec.DoubleValue POLLUTION_ENGINE_CEILING;
	public static final ModConfigSpec.DoubleValue CARBON_RATE;
	public static final ModConfigSpec.DoubleValue SULFUR_RATE;

	private static final ModConfigSpec.BooleanValue CARRIED_OVER;

	/** Every value by its path in the file, so a carried-over value finds its setting. */
	private static final Map<String, ModConfigSpec.ConfigValue<?>> BY_PATH = new LinkedHashMap<>();

	static {
		ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
		builder.comment("WHERE TO FIND THINGS",
				"  [power]      stress, rpmScale, precision parts, rotary engines",
				"  [crankshaft] rev response, flywheel weight, long crank penalty",
				"  [fuel]       fuel use, metering, pilot injection, refinery, spilled fuel",
				"  [induction]  turbochargers, superchargers, boost, intercoolers",
				"  [heat]       temperature, cooling, overheating, radiators, heat exchanger",
				"  [oil]        oil use, ageing, dilution, dry running",
				"  [electrical] spark plugs, batteries, starters, alternators",
				"  [exhaust]    soot and pollution",
				"  [altitude]   thin air high up",
				"  [wear]       the opt-in wear mode and every wear rate",
				"  [limits]     largest builds, throttle dial ranges",
				"  [transmission] first gear and reverse ratios",
				"A switch turned off never destroys blocks: the machines just stop doing that job.",
				"carriedOver and defaults below record what has been carried over from an older version. Leave them alone.")
			.push("meta");
		CARRIED_OVER = builder.define("carriedOver", false);
		// Which major version's changed defaults this file has had, see ConfigRegroup.upgradeDefaults
		builder.defineInRange(ConfigCarryOver.DEFAULTS_KEY, ConfigCarryOver.DEFAULTS, 0, 1000);
		builder.pop();

		builder.comment("Engine strength and shaft speed: how much stress an engine gives and what its parts are worth.")
			.push("power");
		STRESS_PER_TORQUE = value("power.stressPerTorque", builder.comment(
				"Stress Capacity (SU per RPM) produced by one unit of simulated engine torque.",
				"A crude single cylinder makes roughly 0.4 units at moderate speed.",
				"Calibrated so a tuned straight-12 on gasoline (about 60k SU at its best speed) is several times a",
				"Create steam engine (16k SU), which it costs far more to build and fuel.")
			.defineInRange("stressPerTorque", 78.7, 1.0, 10000.0));
		PRECISION_BONUS = value("power.precisionBonus", builder.comment(
				"How far each precision part (cylinder, head, forged piston, injector) moves a",
				"cylinder away from the crude one. 0 makes them cosmetic, 2 doubles their effect.",
				"It scales the high and low compression pistons and rotors the same way.")
			.defineInRange("precisionBonus", 1.0, 0.0, 2.0));
		value("power.roughnessPenalty", builder.comment(
				"The rating an engine loses for uneven running. 0 rates rough engines as smooth ones.")
			.defineInRange("roughnessPenalty", 1.0, 0.0, 2.0));
		SMOOTH_ROUGHNESS = value("power.smoothRoughness", builder.comment(
				"Rate rough running by a smooth curve: a little speed ripple costs almost nothing and the loss eases toward 40%.",
				"Off, the older curve: free up to 4% ripple, then a straight line to a 40% cap.")
			.define("smoothRoughness", true));
		RPM_SCALE = value("power.rpmScale", builder.comment(
				"Turns every engine's shaft this many times as fast, with its stress capacity per RPM divided to match: an",
				"engine giving 10k SU at 256 RPM gives the same 10k SU at 512 RPM at 2. It climbs through the speeds that much",
				"faster too. The engine itself runs as at 1, on the same fuel. Speeds shown and set on the engine are the shaft's.",
				"Above 1, Create's maxRotationSpeed needs raising to match (512 for 2 from the default 256): the scale only goes",
				"as far as that limit divided by 256, and at 256 it does nothing. Machines on the shaft turn faster and so ask",
				"for more SU, as behind any gearing. The engine's own alternators and superchargers are geared with it instead.")
			.defineInRange("rpmScale", 1.0, 0.25, 12.0));
		ROTARY_ENGINES = value("power.rotaryEngines", builder.comment("Rotor housings run. Off, they sit inert and say so in the goggles.")
			.define("rotaryEngines", true));
		ROTARY_POWER = value("power.rotaryPower", builder.comment(
				"Scales a Wankel rotor chamber's swept volume, and so its power and thirst.",
				"Rotary engines are tuned as a niche (compact and smooth but thirsty, weak at low speed);",
				"raising this shifts that balance.")
			.defineInRange("rotaryPower", 1.0, 0.25, 2.0));
		builder.pop();

		builder.comment("Crankshaft and flywheels: their weight and friction set how fast engines rev and how smoothly they", "run.")
			.push("crankshaft");
		REV_RESPONSE = value("crankshaft.revResponse", builder.comment(
				"How many times as quickly engines speed up and slow down: at 2 an engine answers its throttle or rack",
				"about twice as fast, as if everything turning on its crank weighed half as much. It then also runs rougher,",
				"most of all at idle, so a rough engine is rated for less stress and may want more flywheel. 1 leaves engines",
				"as they are, below 1 makes them lazier.")
			.defineInRange("revResponse", 1.0, 0.5, 4.0));
		QUICK_THROTTLE = value("crankshaft.quickThrottle", builder.comment(
				"A throttle opened further tops up the air already trapped in a cylinder, up to what its intake would have drawn,",
				"so an engine starts answering the throttle within the cycle instead of the next one. Off, a cylinder keeps the air",
				"it drew while the throttle was still shut, as every version before 2.10 ran.")
			.define("quickThrottle", true));
		TORSIONAL_FLEX = value("crankshaft.torsionalFlex", builder.comment(
				"Scales the rating an engine loses to a long crankshaft: past 8 throws on one unbroken",
				"crank line it falls by 2.5 percent a throw at 1.0. A vee or flat has half as many throws as cylinders,",
				"and cranks geared together one to one are separate lines. 0 turns it off.")
			.defineInRange("torsionalFlex", 1.0, 0.0, 2.0));
		JOURNAL_INERTIA = value("crankshaft.journalInertia", builder.comment("Rotational inertia of a crankshaft journal block.")
			.defineInRange("journalInertia", 0.15, 0.0, 100.0));
		THROW_INERTIA = value("crankshaft.throwInertia", builder.comment("Rotational inertia of a standard crank throw; a lightweight one has half of it, a heavy-duty one twice.")
			.defineInRange("throwInertia", 0.2, 0.0, 100.0));
		BEARING_FRICTION = value("crankshaft.bearingFriction", builder.comment("Friction torque per crankshaft block.")
			.defineInRange("bearingFriction", 0.01, 0.0, 10.0));
		FLYWHEEL_INERTIA = value("crankshaft.flywheelInertia",
			builder.comment("Rotational inertia a Create Flywheel adds on the crank's shaft, or on shafts and cogwheels turning with it one to one.")
				.defineInRange("flywheelInertia", 2.5, 0.0, 100.0));
		CAST_FLYWHEEL_INERTIA = value("crankshaft.castFlywheelInertia",
			builder.comment("Rotational inertia a Cast Flywheel adds on the crank's shaft, or on shafts and cogwheels turning with it one to one.")
				.defineInRange("castFlywheelInertia", 1.6, 0.0, 100.0));
		DUAL_MASS_PRIMARY_INERTIA = value("crankshaft.dualMassPrimaryInertia", builder.comment(
				"Rotational inertia of a Dual-Mass Flywheel's primary mass, bolted to the crank.",
				"It sets rev response, spool and starter load, like any flywheel.")
			.defineInRange("dualMassPrimaryInertia", 0.45, 0.0, 100.0));
		DUAL_MASS_SECONDARY_INERTIA = value("crankshaft.dualMassSecondaryInertia", builder.comment(
				"Rotational inertia of a Dual-Mass Flywheel's secondary mass, behind its spring pack.",
				"It smooths the speed ripple the network sees but does not slow the crank, and only above the resonance.")
			.defineInRange("dualMassSecondaryInertia", 1.4, 0.0, 100.0));
		DUAL_MASS_RESONANCE = value("crankshaft.dualMassResonance", builder.comment(
				"Crank speed (RPM) at which a Dual-Mass Flywheel's spring pack resonates.",
				"The engine itself resonates here whatever power.rpmScale is, so its shaft, which turns that many times faster, does so at the scale times this.",
				"The secondary mass does nothing at or below it and counts in full from three times it.")
			.defineInRange("dualMassResonance", 48.0, 1.0, 100000.0));
		builder.pop();

		builder.comment("Fuel use and metering, pilot injection, the refinery and fuel spilled in the world.")
			.push("fuel");
		FUEL_CONSUMPTION = value("fuel.fuelConsumption", builder.comment(
				"Fuel drawn from the tanks for each unit of fuel an engine burns.",
				"Above 1 makes every engine thirstier, below 1 thriftier; the engine's power is unchanged.")
			.defineInRange("fuelConsumption", 1.0, 0.05, 20.0));
		METER_ALL_HEADS = value("fuel.meterAllHeads", builder.comment(
				"Setting the fuel metering of one cylinder head (or rotor housing) sets every other injector of that engine",
				"to the same figure. Each head keeps its own dial and can still be changed on its own afterwards; heads held by",
				"a MAF sensor or a closed fuel rack are left alone. Off, each head is set by hand as before.")
			.define("meterAllHeads", false));
		PILOT_INJECTION = value("fuel.pilotInjection", builder.comment(
				"A compression engine can inject a pilot shot of diesel (from an oil pan's pilot tank)",
				"to light gasoline or ethanol that compression alone could not.")
			.define("pilotInjection", true));
		value("fuel.refiningSpeed", builder.comment(
				"Feed a refining column passes each tick.")
			.defineInRange("refiningSpeed", 1.0, 0.1, 10.0));
		FUEL_FIRE = value("fuel.fuelFire", builder.comment(
				"Liquid fuel lying in the world burns: fire, lava or burning fuel beside a pool lights it, and it burns off",
				"in a wave through the pool, leaving fire where it was. Off, fuel on the ground only lies there as before.")
			.define("fuelFire", true));
		FUEL_FIRE_BY_VOLATILITY = value("fuel.fuelFireByVolatility", builder.comment(
				"A spill's fire follows the fuel: gasoline and methanol light surely and burn off in a quick wave, ethanol a little",
				"slower, and diesel, biodiesel, kerosene and plant oil are slow to catch and spread. Only fuel lying in the world",
				"is affected, never an engine's tank or a running engine. Off, every spilled fuel burns alike. Needs fuelFire.")
			.define("fuelFireByVolatility", true));
		FUEL_FIRE_LEAVES_FIRE = value("fuel.fuelFireLeavesFire", builder.comment(
				"A burning spill leaves real fire where the fuel lay, which can spread to whatever will burn. Off, lit fuel is",
				"used up and leaves nothing behind, so a spill burns away without setting a build alight. Needs fuelFire.")
			.define("fuelFireLeavesFire", true));
		builder.pop();

		builder.comment("Turbochargers, superchargers and intercoolers.")
			.push("induction");
		FORCED_INDUCTION = value("induction.forcedInduction",
			builder.comment("Turbochargers and superchargers make boost (and turbines add back-pressure).")
				.define("forcedInduction", true));
		BOOST_STRENGTH = value("induction.boostStrength", builder.comment("Scales the boost made by every turbocharger and supercharger.")
			.defineInRange("boostStrength", 1.0, 0.0, 2.0));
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
		value("induction.nitrousGain", builder.comment(
				"The extra charge nitrous oxide adds to the cylinders downstream of a Nitrous Vaporiser. 0 makes the gas do nothing.")
			.defineInRange("nitrousGain", 1.0, 0.0, 3.0));
		value("induction.nitrousUse", builder.comment(
				"Liquid nitrous oxide a Nitrous Vaporiser boils off for each firing of a cylinder. 0 makes the liquid last forever.")
			.defineInRange("nitrousUse", 1.0, 0.0, 10.0));
		builder.pop();

		builder.comment("Warming up, cooling, overheating, radiators and the Exhaust Heat Exchanger.")
			.push("heat");
		ENGINE_TEMPERATURE = value("heat.engineTemperature",
			builder.comment("Engines warm up and cool down: a cold engine drags, a cooled one breathes better.")
				.define("engineTemperature", true));
		HEAT_PER_FUEL = value("heat.heatPerFuel", builder.comment(
				"Scales the heat that burning fuel puts into an engine's block, on top of each fuel's own heat_factor:",
				"above 1 engines run hotter, below 1 cooler. Friction and outside heat sources are not scaled,",
				"and neither is the exhaust heat an Exhaust Heat Exchanger takes. Needs engineTemperature.")
			.defineInRange("heatPerFuel", 1.0, 0.0, 10.0));
		value("heat.coldFriction", builder.comment(
				"The extra friction of a cold engine. Needs engineTemperature.")
			.defineInRange("coldFriction", 1.0, 0.0, 3.0));
		COOLING_BONUS = value("heat.coolingBonus", builder.comment(
				"Scales how much better a well cooled engine breathes: about 6 to 9 percent more",
				"power at 1.0. 0 removes the bonus. Cold engines drag and uncooled ones earn nothing either way.",
				"Nothing breaks or wears out from heat outside the wear mode (wearMode).")
			.defineInRange("coolingBonus", 1.0, 0.0, 3.0));
		OVERHEAT_PENALTY = value("heat.overheatPenalty", builder.comment(
				"Scales the power an overheating engine loses: from 140 degrees each burn gets less done,",
				"up to the most it loses (about a quarter) at 165 degrees, and it comes back as the engine cools. Nothing breaks or stops.",
				"0 turns the loss off.")
			.defineInRange("overheatPenalty", 1.0, 0.0, 1.0));
		value("heat.coolantUse", builder.comment(
				"Coolant used to carry off the same heat, and boiled off by a radiator.")
			.defineInRange("coolantUse", 1.0, 0.05, 10.0));
		value("heat.radiatorStrength", builder.comment(
				"Heat a Radiator sheds.")
			.defineInRange("radiatorStrength", 1.0, 0.1, 10.0));
		PROP_WASH = value("heat.propWash", builder.comment(
				"With Sable (Create Aeronautics) installed, a propeller blowing straight at a Radiator through clear air cools it",
				"as an Encased Fan does, at the strength of the fan with the same RPM; a Propeller Bearing's wash is as wide as its sails.",
				"The strongest source counts and none stack.",
				"Off, only fans and the radiator's own speed do. Without Sable it does nothing.")
			.define("propWash", true));
		HEAT_RECOVERY_ENABLED = value("heat.heatRecovery",
			builder.comment("Exhaust Heat Exchangers take heat from the exhaust and warm basins.")
				.define("heatRecovery", true));
		HEAT_RECOVERY = value("heat.heatRecoveryOutput", builder.comment(
				"Scales the heat an Exhaust Heat Exchanger takes from an engine's exhaust.",
				"Create's basins need a heated or superheated source below them, and the exchanger gets there",
				"only with enough exhaust heat, so lower values need a bigger engine.")
			.defineInRange("heatRecoveryOutput", 1.0, 0.1, 10.0));
		builder.pop();

		builder.comment("Engine oil: how fast it is used, ages and thins, and what running short of it costs.")
			.push("oil");
		value("oil.oilUse", builder.comment(
				"Engine oil used for each turn of each moving part.")
			.defineInRange("oilUse", 1.0, 0.05, 10.0));
		value("oil.dryFriction", builder.comment(
				"The extra friction of an engine short of oil. 0 lets a dry engine turn as freely as an oiled one.")
			.defineInRange("dryFriction", 1.0, 0.0, 3.0));
		OIL_AGEING = value("oil.oilAgeing", builder.comment(
				"Engine oil goes off with use and drags a little more until it is changed.",
				"Off, oil stays new for ever and the oil exchange setting does nothing useful.")
			.define("oilAgeing", true));
		value("oil.oilAgeRate", builder.comment(
				"How fast engine oil goes off with use. Needs oilAgeing.")
			.defineInRange("oilAgeRate", 1.0, 0.0, 10.0));
		OIL_DILUTION = value("oil.oilDilution", builder.comment("Unburned fuel thins an engine's oil when it runs rich.")
			.define("oilDilution", true));
		value("oil.oilDilutionRate", builder.comment(
				"How fast unburned fuel thins the oil of a rich-running engine. Needs oilDilution.")
			.defineInRange("oilDilutionRate", 1.0, 0.0, 10.0));
		builder.pop();

		builder.comment("Spark plugs, batteries, starting and alternators.")
			.push("electrical");
		SPARK_FOULING = value("electrical.sparkFouling", builder.comment("A spark plug fouls with soot when its engine runs rich.")
			.define("sparkFouling", true));
		value("electrical.sparkFoulingRate", builder.comment(
				"How fast a spark plug fouls on a rich mixture. Needs sparkFouling.")
			.defineInRange("sparkFoulingRate", 1.0, 0.0, 10.0));
		value("electrical.sparkCost", builder.comment(
				"Battery charge one spark takes.")
			.defineInRange("sparkCost", 1.0, 0.1, 10.0));
		BATTERY_COLD = value("electrical.batteryCold", builder.comment(
				"A battery in a cold biome gives less of its charge, and a cold engine makes each spark cost more of it.",
				"A heat source beside the battery, or a warm engine, takes the cold away. Off, charge is the same in any weather.")
			.define("batteryCold", true));
		value("electrical.batteryColdLoss", builder.comment(
				"The share of its charge the cold keeps back from a battery. Needs batteryCold.")
			.defineInRange("batteryColdLoss", 1.0, 0.0, 2.0));
		CRANKING_DRAW = value("electrical.crankingDraw", builder.comment(
				"A starter draws charge from the engine's batteries while it turns a spark engine over, and turns it more slowly",
				"as they run down. Compression engines, and spark engines with no battery, are not affected. Off, cranking is free.")
			.define("crankingDraw", true));
		value("electrical.crankingDrawRate", builder.comment(
				"Battery charge a starter draws while it turns a spark engine over. Needs crankingDraw.")
			.defineInRange("crankingDrawRate", 1.0, 0.0, 10.0));
		value("electrical.electricStarterSpeed", builder.comment(
				"The speed a starter turns an engine at on battery power alone, against the usual 48 RPM.")
			.defineInRange("electricStarterSpeed", 1.0, 0.5, 3.0));
		value("electrical.starterStress", builder.comment(
				"Stress a starter's input shaft feels while it turns an engine over.")
			.defineInRange("starterStress", 1.0, 0.0, 10.0));
		value("electrical.alternatorCharge", builder.comment(
				"Battery charge an Alternator makes at the same shaft speed. Forge Energy output is set by",
				"alternatorEnergy.")
			.defineInRange("alternatorCharge", 1.0, 0.0, 10.0));
		value("electrical.alternatorStress", builder.comment(
				"Stress an Alternator puts on its shaft while it charges or supplies.")
			.defineInRange("alternatorStress", 1.0, 0.0, 10.0));
		ALTERNATOR_ENERGY = value("electrical.alternatorEnergy", builder.comment(
				"Forge Energy an Alternator makes each tick for every RPM of its shaft, while something is",
				"drawing it. It puts 2 stress units on the shaft for each RPM while it does, so the default of 2 makes",
				"one stress unit worth about one FE a tick. 0 turns FE output off; spark charging is unaffected.")
			.defineInRange("alternatorEnergy", 2.0, 0.0, 100.0));
		builder.pop();

		builder.comment("What leaves the exhaust: soot, and air pollution with Pollution of the Realms installed.")
			.push("exhaust");
		value("exhaust.sootYield", builder.comment(
				"Soot a Soot Trap gathers from the same unburned fuel. 0 gathers none.")
			.defineInRange("sootYield", 1.0, 0.0, 10.0));
		POLLUTION = value("exhaust.pollution", builder.comment(
				"With Pollution of the Realms installed, engines put carbon and sulfur into the air through an open",
				"exhaust outlet in proportion to the fuel they burn. Without that mod this does nothing. Off, they",
				"stay clean. Nothing is read back by this setting: see pollutedIntake for that.")
			.define("pollution", true));
		POLLUTION_RATE = value("exhaust.pollutionRate", builder.comment(
				"Scales how much gas an engine puts out. 1 is the full amount the engine would release; the default is a quarter of that. 0 is the same as turning pollution off.")
			.defineInRange("pollutionRate", 0.25, 0.0, 10.0));
		CARBON_RATE = value("exhaust.carbonRate", builder.comment(
				"Scales the carbon an engine puts out, on top of pollutionRate. 0 means no carbon, only sulfur.")
			.defineInRange("carbonRate", 1.0, 0.0, 10.0));
		SULFUR_RATE = value("exhaust.sulfurRate", builder.comment(
				"Scales the sulfur an engine puts out, on top of pollutionRate. 0 means no sulfur, only carbon.")
			.defineInRange("sulfurRate", 1.0, 0.0, 10.0));
		POLLUTION_AREA_CAP = value("exhaust.pollutionAreaCap", builder.comment(
				"An outlet stops releasing while the air in the 7 by 7 by 7 block cube in front of it already holds this many",
				"steps of gas (carbon and sulfur together; one block holds 3 of a gas at most). It starts again as the gas",
				"thins or spreads, so a factory stays hazy rather than growing unlivable. 0, the default, turns the cap off; 150 is a",
				"starting guess (about 15 percent of the cube's capacity), not a tuned figure. Each outlet reads its air every 3",
				"seconds and counts what it has released since.")
			.defineInRange("pollutionAreaCap", 0, 0, 100000));
		POLLUTION_ENGINE_CEILING = value("exhaust.pollutionEngineCeiling", builder.comment(
				"The most steps of each gas one engine may release per minute of running, however much it burns. 0 turns the",
				"ceiling off.")
			.defineInRange("pollutionEngineCeiling", 0.0, 0.0, 100000.0));
		POLLUTED_INTAKE = value("exhaust.pollutedIntake", builder.comment(
				"With Pollution of the Realms installed, engines breathe the air at their intakes: carbon and sulfur there cost them",
				"up to 8 percent of their air density, which a running engine feels about two and a half times over. The air counts as",
				"its dirtiest at pollutionAreaCap steps of gas in the 7 by 7 by 7 cube in front of an intake, or 150 with no cap set.",
				"An Air Filter in the intake takes most of the loss back. Off, the default, engines run the same in any air.")
			.define("pollutedIntake", false));
		builder.pop();

		builder.comment("The thinner air high up.")
			.push("altitude");
		ALTITUDE_THINNING = value("altitude.altitudeThinning", builder.comment(
				"The air thins with height: past sea level an engine's intake charge falls, a little at first and",
				"more steeply near the build limit, so a naturally aspirated engine loses power as it climbs and a",
				"turbocharger or supercharger earns its place. Boost stages offset it. Off, the air is the same at every",
				"height. Nothing else about an engine changes, and it never destroys anything.")
			.define("altitudeThinning", true));
		SABLE_AIR_PRESSURE = value("altitude.sableAirPressure", builder.comment(
				"With Sable (Create Aeronautics) installed, the air an engine breathes is Sable's own air pressure at the",
				"engine's height, so it follows the dimension's pressure curve, datapacks included. Off, or without Sable,",
				"the height curve below is used instead.")
			.define("sableAirPressure", true));
		ALTITUDE_START = value("altitude.altitudeStart", builder.comment(
				"The height in blocks up to which the air is as thick as at sea level. Used when Sable's pressure is not.")
			.defineInRange("altitudeStart", 128.0, -64.0, 100000.0));
		ALTITUDE_SCALE = value("altitude.altitudeScale", builder.comment(
				"Blocks of climb over which the air thins by a factor of e. Smaller is steeper. Used when Sable's pressure is not.")
			.defineInRange("altitudeScale", 1200.0, 1.0, 100000.0));
		ALTITUDE_FLOOR = value("altitude.altitudeFloor", builder.comment(
				"The thinnest air an engine is given, as a share of sea level, whichever source says it. Raise it to keep",
				"engines running high up, lower it to starve them; the default 0.25 is about the ceiling of a World War II piston engine.")
			.defineInRange("altitudeFloor", 0.25, 0.01, 1.0));
		BIOME_INTAKE_AIR = value("altitude.biomeIntakeAir", builder.comment(
				"The air at an engine's intakes is as warm as the biome there. Temperate biomes change nothing. Cold air packs",
				"more air into each cylinder (about 11 percent more on a snowy plain); hot air in a desert or the Nether packs",
				"less (about 6 percent less) and brings a boosted spark engine nearer to pre-ignition, which an intercooler mostly",
				"takes back. An engine with a MAF Sensor fuels the air it gets, so it gains in the cold and loses in the heat; on a",
				"fixed fuel shot, cold makes the mixture leaner and heat richer. It multiplies with the thinner air high up. Off,",
				"the air is temperate everywhere. On by default since 3.0.")
			.define("biomeIntakeAir", true));
		builder.pop();

		builder.comment("The opt-in wear and tear mode (wearMode). Nothing else in this section does anything while the mode", "is off.")
			.push("wear");
		WEAR_MODE = value("wear.wearMode", builder.comment(
				"Wear and tear. On, pistons, connecting rods and head gaskets wear with use (faster with speed, heat, boost and",
				"no oil), a worn piston or gasket costs power, and a badly worn rod can be thrown or a gasket blown, which stops",
				"that cylinder until the part is replaced. A spark engine that knocks (boost lighting the charge early) wears its",
				"pistons faster, and can be heard. A rotor housing's apex seals wear the same way and a failed set stops",
				"the rotor. Batteries wear too: deep discharge, and drawing on them in the cold, slowly reduce what they hold, but",
				"never to nothing. Light wear is set right with a Service Kit. Off, nothing wears, no gasket is needed, and every",
				"engine runs exactly as it did before the mode existed (a gasket fitted to a head still seals it, on or off).")
			.define("wearMode", false));
		WEAR_RATE = value("wear.wearRate", builder.comment(
				"Scales how fast parts wear in the wear mode (wearMode): 2 wears them twice as fast, 0.5 half as fast,",
				"and 0 stops wear building up. It does not change the chance that an already worn part fails, or",
				"what heat and running dry break. Speed is measured against the engine's own limit (Create's",
				"maxRotationSpeed and rpmScale), so raising that limit does not by itself wear engines out sooner.")
			.defineInRange("wearRate", 1.0, 0.0, 10.0));
		value("wear.pistonWear", builder.comment(
				"How fast pistons wear in the wear mode, on top of wearRate. 0 stops it.")
			.defineInRange("pistonWear", 1.0, 0.0, 10.0));
		value("wear.rodWear", builder.comment(
				"How fast connecting rods wear in the wear mode, on top of wearRate. 0 stops it.")
			.defineInRange("rodWear", 1.0, 0.0, 10.0));
		value("wear.gasketWear", builder.comment(
				"How fast head gaskets wear in the wear mode, on top of wearRate. 0 stops it.")
			.defineInRange("gasketWear", 1.0, 0.0, 10.0));
		value("wear.sealWear", builder.comment(
				"How fast a rotor's apex seals wear in the wear mode, on top of wearRate. 0 stops it.")
			.defineInRange("sealWear", 1.0, 0.0, 10.0));
		value("wear.turboWear", builder.comment(
				"How fast turbochargers wear in the wear mode, on top of wearRate. 0 stops it.")
			.defineInRange("turboWear", 1.0, 0.0, 10.0));
		value("wear.plugWear", builder.comment(
				"How fast spark plugs and plasma injection systems wear in the wear mode, on top of wearRate. 0 stops it.")
			.defineInRange("plugWear", 1.0, 0.0, 10.0));
		value("wear.knockWear", builder.comment(
				"The extra piston wear a knocking engine takes in the wear mode. 0 makes knock harmless to pistons.")
			.defineInRange("knockWear", 1.0, 0.0, 10.0));
		value("wear.batteryWear", builder.comment(
				"How fast drawing charge wears a battery in the wear mode, on top of wearRate. 0 stops it.")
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

		builder.comment("How far the engine scanner looks, and what a Throttle Body's dials offer. Bigger builds need bigger", "limits and cost more to scan.")
			.push("limits");
		MAX_CRANK_SEGMENTS = value("limits.maxCrankSegments", builder.comment("Longest crankshaft line the engine scanner will follow.")
			.defineInRange("maxCrankSegments", 64, 1, 1024));
		MAX_MANIFOLD_BLOCKS = value("limits.maxManifoldBlocks",
			builder.comment("Largest intake or exhaust manifold network the scanner will follow.")
				.defineInRange("maxManifoldBlocks", 256, 1, 4096));
		MAX_COUPLED_LINES = value("limits.maxCoupledLines", builder.comment(
				"Most crankshafts that can be geared together, one to one, into a single engine.",
				"1 turns coupled crankshafts off: each crank line is then an engine of its own.")
			.defineInRange("maxCoupledLines", 8, 1, 64));
		MAX_COUPLING_WALK = value("limits.maxCouplingWalk", builder.comment(
				"Most kinetic blocks the scanner looks through, from a crankshaft, for other",
				"crankshafts geared to it.")
			.defineInRange("maxCouplingWalk", 512, 1, 8192));
		MAX_BANK_BATTERIES = value("limits.maxBankBatteries", builder.comment(
				"Most touching batteries that act as one bank. A bigger bank acts as more than one.")
			.defineInRange("maxBankBatteries", 4096, 1, 32768));
		THROTTLE_IDLE_MIN = value("limits.throttleIdleMin", builder.comment(
				"Smallest idle stop a Throttle Body's value box offers, as a percent open (a multiple of 5).",
				"Raise it to stop players closing the valve down to a crack.")
			.defineInRange("throttleIdleMin", 5, 5, 100));
		THROTTLE_IDLE_MAX = value("limits.throttleIdleMax", builder.comment(
				"Largest idle stop a Throttle Body's value box offers, as a percent open (a multiple of 5).",
				"Never below throttleIdleMin: if it is, the minimum is used.")
			.defineInRange("throttleIdleMax", 100, 5, 100));
		THROTTLE_WIDE_MIN = value("limits.throttleWideMin", builder.comment(
				"Smallest wide-open bore a Throttle Body's value box offers, as a percent of the plain intake (a multiple of 5).",
				"100 is the plain intake; lower lets a throttle body pinch the intake even at full signal.")
			.defineInRange("throttleWideMin", 100, 5, 100));
		THROTTLE_WIDE_MAX = value("limits.throttleWideMax", builder.comment(
				"Largest wide-open bore a Throttle Body's value box offers, as a percent of the plain intake (a multiple of 5).",
				"150 is the most the simulation allows; lower it to forbid oversized bores. Never below throttleWideMin.")
			.defineInRange("throttleWideMax", 150, 100, 150));
		builder.pop();

		builder.comment("The transmission block's gear ratios: input turns per output turn.")
			.push("transmission");
		FIRST_GEAR_RATIO = value("transmission.firstGearRatio", builder.comment(
				"Input turns per output turn in first gear. The thirteen forward gears are spaced evenly in ratio from this down to a",
				"direct drive (1) in thirteenth, so a larger number makes a lower first gear and a wider spread. Auto mode follows.")
			.defineInRange("firstGearRatio", 12.0, 1.5, 40.0));
		REVERSE_RATIO = value("transmission.reverseRatio", builder.comment(
				"Input turns per output turn in reverse (the output turns the other way).")
			.defineInRange("reverseRatio", 3.0, 0.5, 40.0));
		builder.pop();

		CEBalanceConfig.collect(BY_PATH);
		SPEC = builder.build();
		Map<String, Object> defaults = new LinkedHashMap<>();
		defaults.put("meta.carriedOver", false);
		defaults.put("meta." + ConfigCarryOver.DEFAULTS_KEY, ConfigCarryOver.DEFAULTS);
		BY_PATH.forEach((path, value) -> defaults.put(path, value.getDefault()));
		ConfigRegroup.watch(SPEC, defaults);
	}

	private CEConfig() {
	}

	private static <T extends ModConfigSpec.ConfigValue<?>> T value(String path, T value) {
		BY_PATH.put(path, value);
		return value;
	}

	/** Copies the loaded values to the plain-Java {@link Tuning} the simulation reads. */
	public static void onConfig(ModConfigEvent event) {
		// Nothing can be read once the config is unloading, and the settings simply stay as they were until the next load
		if (event.getConfig().getSpec() != SPEC || event instanceof ModConfigEvent.Unloading)
			return;
		if (event instanceof ModConfigEvent.Loading)
			ConfigFiles.carryOver(event.getConfig(), ConfigCarryOver.OLD_SERVER_FILE, ConfigCarryOver.SERVER, BY_PATH,
				CARRIED_OVER);
		applyTuning();
	}

	/** Every setting by its dotted path in the file ({@code fuel.fuelConsumption}), in the order the file lists them. */
	public static Map<String, ModConfigSpec.ConfigValue<?>> values() {
		return java.util.Collections.unmodifiableMap(BY_PATH);
	}

	/**
	 * Copies the settings as they are now to {@link Tuning}. The config event does this when the file loads or changes on
	 * disk; a command that sets values itself calls it so the change is felt at once.
	 */
	public static void applyTuning() {
		Tuning.fuelConsumption = FUEL_CONSUMPTION.get();
		Tuning.precisionBonus = PRECISION_BONUS.get();
		Tuning.boostStrength = BOOST_STRENGTH.get();
		Tuning.rotaryPower = ROTARY_POWER.get();
		Tuning.heatRecovery = HEAT_RECOVERY.get();
		Tuning.coolingBonus = COOLING_BONUS.get();
		Tuning.overheatPenalty = OVERHEAT_PENALTY.get();
		Tuning.heatPerFuel = HEAT_PER_FUEL.get();
		Tuning.torsionalFlex = TORSIONAL_FLEX.get();
		Tuning.revResponse = REV_RESPONSE.get();
		Tuning.quickThrottle = QUICK_THROTTLE.get();
		Tuning.forcedInduction = FORCED_INDUCTION.get();
		Tuning.sparkFouling = SPARK_FOULING.get();
		Tuning.oilDilution = OIL_DILUTION.get();
		Tuning.oilAgeing = OIL_AGEING.get();
		Tuning.engineTemperature = ENGINE_TEMPERATURE.get();
		Tuning.batteryCold = BATTERY_COLD.get();
		Tuning.crankingDraw = CRANKING_DRAW.get();
		Tuning.pilotInjection = PILOT_INJECTION.get();
		Tuning.rotaryEngines = ROTARY_ENGINES.get();
		Tuning.smoothRoughness = SMOOTH_ROUGHNESS.get();
		Tuning.heatRecoveryEnabled = HEAT_RECOVERY_ENABLED.get();
		Tuning.propWash = PROP_WASH.get();
		Tuning.altitudeThinning = ALTITUDE_THINNING.get();
		Tuning.sableAirPressure = SABLE_AIR_PRESSURE.get();
		Tuning.biomeIntakeAir = BIOME_INTAKE_AIR.get();
		Tuning.fuelFire = FUEL_FIRE.get();
		Tuning.fuelFireByVolatility = FUEL_FIRE_BY_VOLATILITY.get();
		Tuning.fuelFireLeavesFire = FUEL_FIRE_LEAVES_FIRE.get();
		Tuning.meterAllHeads = METER_ALL_HEADS.get();
		Tuning.wearMode = WEAR_MODE.get();
		Tuning.wearRate = WEAR_RATE.get();
		Tuning.altitudeStart = ALTITUDE_START.get();
		Tuning.altitudeScale = ALTITUDE_SCALE.get();
		Tuning.altitudeFloor = ALTITUDE_FLOOR.get();
		com.createengines.content.transmission.Gears.configure(FIRST_GEAR_RATIO.get(), REVERSE_RATIO.get());
		CEBalanceConfig.apply();
		// The throttle dial ranges come from the config, so the blueprint table is rebuilt on the next read
		com.createengines.content.blueprint.EngineDials.invalidate();
		REVISION.incrementAndGet();
	}

	/** Counts the times the settings were applied, so what was worked out under the old ones can be told from the new. */
	private static final AtomicInteger REVISION = new AtomicInteger();

	/** See {@link #REVISION}: an engine's rating is measured again when this moves. */
	public static int revision() {
		return REVISION.get();
	}
}
