package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.createengines.content.refinery.BedLink;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.createengines.engine.EngineMilestones;

/**
 * Writes docs/BALANCE-SWEEP.md: every fuel, cylinder build, induction setup and ignition mode of one six-cylinder in-line engine run on
 * the dynamometer, with what a bucket of each fuel costs, the diesel a pilot shot burns, and what the battery-fed injector assist and
 * ignition coil buy and draw, so tier and balance questions are settled with the whole table in front of the author. Read-only: it
 * measures the real simulation and changes nothing in it. The test compares what the code gives with the committed file; with
 * {@code BALANCE_SWEEP_REGEN=1} in the environment it writes the file instead, and the diff of the file is the review.
 */
class BalanceSweepTest {

	private static final Path FILE = Path.of("docs/BALANCE-SWEEP.md");
	private static final int CYLINDERS = 6;
	private static final double SU_PER_TORQUE = 78.7;
	private static final double STEAM = EngineMilestones.STEAM_ENGINE;

	@AfterEach
	void restore() {
		Balance.reset();
		Tuning.reset();
	}

	/** {@code route} names the refining recipe that makes the fuel in a column ({@code null}: raw, or not made by this mod). */
	private record Fuel(String name, FuelSpec spec, String route) {
	}

	private record Build(String name, CylinderSpec spec) {
	}

	/** {@code limit} is each turbocharger's boost limit, bar. */
	private record Induction(String name, int turbos, boolean blower, boolean intercooler, double limit) {

		Induction(String name, int turbos, boolean blower, boolean intercooler) {
			this(name, turbos, blower, intercooler, Turbocharger.DEFAULT_LIMIT);
		}
	}

	/** How the charge is lit: a spark plug, compression alone, or compression helped by a pilot shot of diesel (no plug). */
	private enum Mode {
		SPARK("spark"), COMPRESSION("compression"), PILOT("pilot shot");

		final String label;

		Mode(String label) {
			this.label = label;
		}
	}

	/** The battery-fed bonuses an engine can carry; both are measured with all the charge they want. */
	private enum Upgrade {
		NONE(false, false, "none"), ASSIST(true, false, "injector assist"), COIL(false, true, "ignition coil"), BOTH(true, true, "both");

		final boolean assist;
		final boolean coil;
		final String label;

		Upgrade(boolean assist, boolean coil, String label) {
			this.assist = assist;
			this.coil = coil;
			this.label = label;
		}
	}

	/**
	 * One measured engine. {@code power} is SU at the best speed; zero means it would not run. {@code pilotRatio} is the diesel the pilot
	 * shots draw for each mB of the main fuel, and {@code chargeRatio} the sparks of charge the assist and coil draw for each mB of it. {@code capped} is the most of a shot the
	 * injector held back from the MAF sensor's wish near the end of the run: 0 when the injector kept up.
	 */
	private record Row(Fuel fuel, Mode mode, Upgrade upgrade, Build build, Induction induction, double power, double rpm, double fuelRate,
					   double pilotRatio, double chargeRatio, double capped) {

		double steamEngines() {
			return power / STEAM;
		}

		/** SU of power for each mB per second of fuel. */
		double economy() {
			return fuelRate > 0 ? power / fuelRate : 0;
		}

		boolean runs() {
			return power > 0 && fuelRate > 0;
		}

		/** Diesel the pilot shots burn, mB per second. */
		double pilotRate() {
			return pilotRatio * fuelRate;
		}

		/** What the assist and coil draw from the battery, FE per second. */
		double chargeFePerSecond() {
			return chargeRatio * fuelRate * BatteryEnergy.FE_PER_SPARK;
		}

		String group() {
			return build.name + " / " + induction.name + " / " + mode.label;
		}
	}

	private static final List<Fuel> FUELS = List.of(new Fuel("Plant oil", FuelSpec.PLANT_OIL, null),
		new Fuel("Biodiesel", FuelSpec.BIODIESEL, null), new Fuel("Diesel", FuelSpec.DIESEL, "diesel"),
		new Fuel("Kerosene", FuelSpec.KEROSENE, "kerosene"), new Fuel("Naphtha", FuelSpec.NAPHTHA, null),
		new Fuel("Gasoline", FuelSpec.GASOLINE, "gasoline"), new Fuel("Ethanol", FuelSpec.ETHANOL, "ethanol"),
		new Fuel("Methanol", FuelSpec.METHANOL, "methanol"));

	private static final List<Build> BUILDS = List.of(new Build("Crude", CylinderSpec.CRUDE),
		new Build("Precision", CylinderSpec.build(true, true, true, true)));

	private static final List<Induction> INDUCTIONS = List.of(new Induction("Naturally aspirated", 0, false, false),
		new Induction("1 turbo", 1, false, false), new Induction("2 turbos", 2, false, false),
		new Induction("Supercharger", 0, true, false), new Induction("Turbo + intercooler", 1, false, true));

	/** The pilot tank's fuel: what the pilot injection takes from an oil pan's pilot tank. */
	private static final Fuel PILOT_FUEL = FUELS.get(2);

	private static final Path RECIPES = Path.of("src/main/resources/data/create_engines/recipe/refining");

	/** What one mB of a fuel takes through the column recipes: the raw feed it comes from and the catalyst items used on the way. */
	private record Cost(String root, double rootMb, Map<String, Double> items, double heat, double machinery, java.util.Set<String> needs) {
	}

	/**
	 * Walks the column recipe for {@code route} back to a feed no recipe makes (gasoline to diesel to plant oil), so the cost is in
	 * raw feed and catalysts, per mB of the final fuel. {@code null} for a fuel with no column recipe here.
	 */
	private static Cost cost(String route) {
		if (route == null)
			return null;
		double need = 1;
		double heat = 0;
		double machinery = 0;
		java.util.Set<String> needs = new java.util.LinkedHashSet<>();
		Map<String, Double> items = new LinkedHashMap<>();
		String file = route;
		while (true) {
			JsonObject json;
			try (Reader in = Files.newBufferedReader(RECIPES.resolve(file + ".json"))) {
				json = JsonParser.parseReader(in).getAsJsonObject();
			} catch (IOException e) {
				throw new java.io.UncheckedIOException(e);
			}
			JsonObject feed = json.getAsJsonObject("feed");
			need *= feed.get("amount").getAsDouble() / json.getAsJsonObject("product").get("amount").getAsDouble();
			String level = json.has("heat") ? json.get("heat").getAsString() : "heated";
			double speed = json.has("speed") ? json.get("speed").getAsDouble() : 1.0;
			heat += need * heatPrice(level) / speed;
			if (!level.equals("none"))
				needs.add(level + " base");
			if (json.has("compression") && json.get("compression").getAsBoolean()) {
				machinery += need * COMPRESSION_PRICE / speed;
				needs.add("turning Compression Condenser");
			}
			if (json.has("bed") && json.get("bed").getAsBoolean()) {
				items.merge("zinc_ingot", need / BedLink.FEED_PER_STEP, Double::sum);
				needs.add("Catalyst Section");
			}
			if (json.has("catalyst")) {
				JsonObject catalyst = json.getAsJsonObject("catalyst");
				JsonObject ingredient = catalyst.getAsJsonObject("ingredient");
				String name = ingredient.has("item") ? ingredient.get("item").getAsString() : "#" + ingredient.get("tag").getAsString();
				items.merge(name.replace("minecraft:", ""), need / catalyst.get("feed_per_item").getAsDouble(), Double::sum);
			}
			String fluid = feed.get("fluid").getAsString();
			String next = fluid.substring(fluid.indexOf(':') + 1);
			if (!Files.exists(RECIPES.resolve(next + ".json")))
				return new Cost(next, need, items, heat, machinery, needs);
			file = next;
		}
	}

	/** A bucket of this fuel's cost in raw feed, as the cost walk gives it; plant oil is its own raw feed. */
	private static Cost costOf(Fuel fuel) {
		return fuel.spec == FuelSpec.PLANT_OIL ? new Cost("plant_oil", 1, Map.of(), 0, 0, java.util.Set.of()) : cost(fuel.route);
	}

	/**
	 * What things are worth, in one unit where a coal is 1. The author's ordering: coal is the lowest tier of catalyst, nether wart
	 * the middle, blaze powder the high; sugar mash is dearer than water, and plant oil and sugar mash are about equal. The numbers
	 * are a first pass that respects that ordering, for the author to tune. Glowstone dust (a nether item, so mid like wart) and
	 * burnable logs (half a coal: a coal is one extra step on a log, and a tree farm makes logs cheaply; the author's figure) were not ranked in the tiers. Fluids are per bucket (1000 mB), items per item.
	 * An unlisted catalyst or feed stops the sweep, so a new one has to be priced. Electricity and the assist and coil items are not
	 * priced: their charge draw is shown as it is.
	 */
	private static final Map<String, Double> PRICE = Map.of("#coals", 1.0, "#logs_that_burn", 0.5, "nether_wart", 3.0, "glowstone_dust", 3.0,
		"blaze_powder", 10.0, "water", 0.5, "plant_oil", 4.0, "sugar_mash", 4.0, "zinc_ingot", 2.0);

	/**
	 * What a bucket of feed costs to run through one route, by the heat the route asks, before dividing by its speed (a slow route holds
	 * the burner longer). A first pass for the author to tune: a kindled burner is cheap, a seething one needs the dearer fuel, and a route that
	 * asks for no heat costs none. A superheated route is never priced as the same recipe at heated.
	 */
	private static final Map<String, Double> HEAT_PRICE = Map.of("none", 0.0, "heated", 1.0, "superheated", 3.0);

	/**
	 * What a bucket of feed costs to run through a route that needs a Compression Condenser, before dividing by the route's speed: the
	 * condenser loads its shaft (4 SU per RPM) for as long as the route runs, so a slow route holds it longer. Stress is not priced in
	 * coals anywhere else, so this is a first-pass figure for the author to tune, like the heat prices.
	 */
	private static final double COMPRESSION_PRICE = 1.0;

	private static double heatPrice(String level) {
		Double value = HEAT_PRICE.get(level);
		if (value == null)
			throw new IllegalStateException("BalanceSweepTest.HEAT_PRICE has no price for " + level);
		return value;
	}

	/**
	 * A bucket of wood liquor, from the basin recipe that makes it ({@code mixing/wood_liquor.json}): its logs at the log price and its heat,
	 * less the charcoal it gives back at a coal each, over the bucket it yields. Read from the file so it moves when the recipe does.
	 */
	private static double woodLiquorPrice() {
		try (Reader in = Files.newBufferedReader(Path.of("src/main/resources/data/create_engines/recipe/mixing/wood_liquor.json"))) {
			JsonObject json = JsonParser.parseReader(in).getAsJsonObject();
			double logs = json.getAsJsonArray("ingredients").size() * PRICE.get("#logs_that_burn");
			double heat = heatPrice(json.get("heat_requirement").getAsString());
			double back = 0;
			double mb = 0;
			for (var element : json.getAsJsonArray("results")) {
				JsonObject out = element.getAsJsonObject();
				if (out.get("id").getAsString().equals("minecraft:charcoal"))
					back += out.has("count") ? out.get("count").getAsInt() * PRICE.get("#coals") : PRICE.get("#coals");
				else
					mb = out.get("amount").getAsDouble();
			}
			return (logs + heat - back) * 1000 / mb;
		} catch (IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	private static double price(String name) {
		if (name.equals("wood_liquor"))
			return woodLiquorPrice();
		Double value = PRICE.get(name);
		if (value == null)
			throw new IllegalStateException("BalanceSweepTest.PRICE has no price for " + name);
		return value;
	}

	/** What a bucket of the fuel costs in {@link #PRICE} units: its raw feed and every catalyst item along the way. */
	private static double bucketCost(Cost cost) {
		double total = cost.rootMb * price(cost.root) + cost.heat + cost.machinery;
		for (Map.Entry<String, Double> item : cost.items.entrySet())
			total += item.getValue() * 1000 * price(item.getKey());
		return total;
	}

	/**
	 * SU of work for each unit of cost: a bucket's energy (economy, SU per mB/s, over 1000 mB) over what the bucket costs, with the
	 * diesel its pilot shots burn added to the bucket's cost.
	 */
	private static double workPerCost(Row row) {
		Cost cost = costOf(row.fuel);
		if (cost == null || !row.runs())
			return 0;
		double bucket = bucketCost(cost) + row.pilotRatio * bucketCost(costOf(PILOT_FUEL));
		return row.economy() * 1000 / bucket;
	}

	private static String prices() {
		List<String> parts = new ArrayList<>();
		new TreeMap<>(PRICE).forEach((name, value) -> parts.add(name.replace("#", "").replace('_', ' ') + " " + f(value, 1)
			+ (Set.of("water", "plant_oil", "sugar_mash").contains(name) ? " per bucket" : "")));
		return String.join(", ", parts);
	}

	private static String needs(Cost cost) {
		return cost.needs.isEmpty() ? "none" : String.join(", ", cost.needs);
	}

	private static String heatPrices() {
		return "no heat " + f(HEAT_PRICE.get("none"), 1) + ", heated " + f(HEAT_PRICE.get("heated"), 1) + ", superheated " + f(HEAT_PRICE.get("superheated"), 1);
	}

	private static String items(Cost cost) {
		if (cost.items.isEmpty())
			return "none";
		List<String> parts = new ArrayList<>();
		cost.items.forEach((name, perMb) -> parts.add(f(perMb * 1000, 2) + " " + name));
		return String.join(", ", parts);
	}

	/** A fuel supply with no end that adds up what is drawn from it in {@code counter[slot]}. */
	private static FuelSupply counting(FuelSpec spec, double[] counter, int slot) {
		FuelSupply inner = MixtureTest.unlimited(spec);
		return new FuelSupply() {
			@Override
			public double draw(double mb) {
				double drawn = inner.draw(mb);
				counter[slot] += drawn;
				return drawn;
			}

			@Override
			public FuelSpec fuel() {
				return inner.fuel();
			}
		};
	}

	/** An injector assist with all the charge it wants that adds up the sparks it takes in {@code counter[2]}. */
	private static InjectorAssist countingAssist(double[] counter) {
		return new InjectorAssist() {
			@Override
			public boolean installed() {
				return true;
			}

			@Override
			public boolean powered() {
				return true;
			}

			@Override
			public boolean fire() {
				counter[2] += InjectorAssist.COST;
				return true;
			}
		};
	}

	/** An ignition coil with all the charge it wants that adds up the sparks it takes in {@code counter[2]}. */
	private static IgnitionCoil countingCoil(double[] counter) {
		return new IgnitionCoil() {
			@Override
			public boolean installed() {
				return true;
			}

			@Override
			public boolean powered() {
				return true;
			}

			@Override
			public boolean fire() {
				counter[2] += IgnitionCoil.COST;
				return true;
			}
		};
	}

	private static Turbocharger turbo(List<CylinderModel> models, Induction induction) {
		Turbocharger unit = new Turbocharger(models, models, 1);
		unit.limit = induction.limit;
		return unit;
	}

	private static Row run(Fuel fuel, Mode mode, Build build, Induction induction, Upgrade upgrade) {
		double[] counter = new double[3];
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		double step = 720d / CYLINDERS;
		for (int i = 0; i < CYLINDERS; i++) {
			double fire = i * step;
			CylinderModel model = new CylinderModel(build.spec, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = counting(fuel.spec, counter, 0);
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = mode == Mode.SPARK ? IgnitionSource.UNLIMITED : IgnitionSource.NONE;
			if (mode == Mode.PILOT)
				model.pilotSupply = counting(PILOT_FUEL.spec, counter, 1);
			if (upgrade.assist)
				model.assist = countingAssist(counter);
			if (upgrade.coil)
				model.coil = countingCoil(counter);
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, CYLINDERS * 0.35 + 1, (CYLINDERS * 2 + 1) * 0.01);
		for (CylinderModel model : models)
			model.resetGas(0);
		for (int t = 0; t < induction.turbos; t++)
			sim.addTurbo(turbo(models, induction));
		if (induction.blower) {
			Supercharger unit = new Supercharger(models);
			unit.rpm = Supercharger.DESIGN_RPM;
			sim.addSupercharger(unit);
		}
		if (induction.intercooler)
			sim.addIntercooler(new Intercooler(models));
		double[] curve = Dynamometer.torqueCurve(sim);
		double best = 0;
		double bestRpm = 0;
		for (int i = 0; i < curve.length; i++) {
			double power = curve[i] * Dynamometer.SPEEDS[i] * SU_PER_TORQUE;
			if (power > best) {
				best = power;
				bestRpm = Dynamometer.SPEEDS[i];
			}
		}
		if (best <= 0)
			return new Row(fuel, mode, upgrade, build, induction, 0, 0, 0, 0, 0, 0);
		for (CylinderModel c : sim.cylinders())
			c.resetGas(c.pistonAngle(0, 1));
		counter[0] = counter[1] = counter[2] = 0;
		double capped = 0;
		for (int t = 0; t < 600; t++) {
			sim.tickDriven(EngineSimulation.rpmToOmega(bestRpm), 1);
			if (t >= 400)
				for (CylinderModel c : sim.cylinders())
					capped = Math.max(capped, c.lastCycle().injectorCapped);
		}
		double main = counter[0];
		return new Row(fuel, mode, upgrade, build, induction, best, bestRpm, sim.fuelRate(), main > 0 ? counter[1] / main : 0,
			main > 0 ? counter[2] / main : 0, capped);
	}

	private static List<Row> cached;

	/**
	 * Every build, induction and mode with no bonus, then the precision build with each bonus (crude parts do not take the electric
	 * ones in play, and the upgrades are what a player adds to a built engine). Run once and kept, because it is the slow part.
	 */
	private static synchronized List<Row> sweep() {
		if (cached == null) {
			List<Row> rows = new ArrayList<>();
			for (Build build : BUILDS)
				for (Induction induction : INDUCTIONS)
					for (Mode mode : Mode.values())
						for (Fuel fuel : FUELS)
							rows.add(run(fuel, mode, build, induction, Upgrade.NONE));
			Build precision = BUILDS.get(1);
			for (Induction induction : INDUCTIONS)
				for (Mode mode : Mode.values())
					for (Fuel fuel : FUELS)
						for (Upgrade upgrade : new Upgrade[] {Upgrade.ASSIST, Upgrade.COIL, Upgrade.BOTH})
							rows.add(run(fuel, mode, precision, induction, upgrade));
			cached = rows;
		}
		return cached;
	}

	/** Precision engines with a MAF sensor at high boost, where an injector's flow limit starts to bind. */
	private static final List<Induction> BOOST_RIG = List.of(new Induction("1 turbo + intercooler at 0.6 bar", 1, false, true, 0.6),
		new Induction("1 turbo + intercooler at 1.0 bar", 1, false, true, 1.0), new Induction("1 turbo + intercooler at 1.5 bar", 1, false, true, 1.5),
		new Induction("2 turbos + intercooler at 1.5 bar", 2, false, true, 1.5));

	private static List<Row> rigCached;

	/** The boost rig: every fuel on spark ignition with no bonus and with the injector assist, kept like {@link #sweep()}. */
	private static synchronized List<Row> rig() {
		if (rigCached == null) {
			List<Row> rows = new ArrayList<>();
			for (Induction induction : BOOST_RIG)
				for (Fuel fuel : FUELS)
					for (Upgrade upgrade : new Upgrade[] {Upgrade.NONE, Upgrade.ASSIST})
						rows.add(run(fuel, Mode.SPARK, BUILDS.get(1), induction, upgrade));
			rigCached = rows;
		}
		return rigCached;
	}

	private static List<Row> base(List<Row> rows) {
		return rows.stream().filter(r -> r.upgrade == Upgrade.NONE).toList();
	}

	private static String f(double value, int decimals) {
		return String.format(Locale.ROOT, "%." + decimals + "f", value);
	}

	private static String change(double from, double to) {
		if (from <= 0)
			return "—";
		double percent = (to / from - 1) * 100;
		return (percent >= 0 ? "+" : "") + f(percent, 1) + "%";
	}

	static String table() {
		List<Row> all = sweep();
		List<Row> rows = base(all);
		StringBuilder out = new StringBuilder();
		out.append("# Balance sweep\n\n");
		out.append("Every fuel, cylinder build, induction setup and ignition mode of one " + CYLINDERS + "-cylinder in-line engine, run on the dynamometer with\n");
		out.append("unlimited fuel, an air-matched shot and Create's usual 256 RPM limit. Power is SU at the best speed; a steam engine is " + f(STEAM, 0) + " SU. Economy is SU\n");
		out.append("of power for each mB per second of fuel. The ignition modes are a spark plug, compression alone, and a pilot shot (no plug: the main fuel is lit by a\n");
		out.append("small shot of diesel from a pilot tank, which costs diesel as well as the main fuel). A dash means the engine does not run in that mode. This file is\n");
		out.append("written by `BalanceSweepTest` from the real simulation and the test fails if it no longer matches: after a change you meant, run the test with\n");
		out.append("`BALANCE_SWEEP_REGEN=1` and the diff of this file is the review. It only measures. The limits that hold the tiers are in\n");
		out.append("`ProgressionBalanceTest` and `CombustionOutputTest`.\n\n");

		out.append("## What a bucket costs\n\n");
		out.append("A bucket (1000 mB) of each fuel through the shipped column recipes in `data/create_engines/recipe/refining/`, walked back to the raw feed:\n");
		out.append("gasoline and kerosene are made from diesel, which is made from plant oil. Read from the recipe files, so it moves when they do. Catalyst\n");
		out.append("items are added up with the prices below, which are the author's ordering and first-pass numbers. Biodiesel and naphtha have no\n");
		out.append("column recipe here (biodiesel is made in a basin, naphtha comes from other mods) and have no cost in this sweep. Costs count heat, a turning Compression Condenser and the zinc a Catalyst Section takes to keep (see below) but not\n");
		out.append("the cost of building the column. A pilot-shot engine's work per cost adds the diesel its pilot shots burn, at diesel's own cost.\n\n");
		out.append("Prices, in units where a coal is 1: " + prices() + ". Coal is the lowest tier of catalyst, nether wart the middle, blaze powder the high; sugar mash\n");
		out.append("costs more than water, and plant oil and sugar mash cost about the same (the author's ordering). Glowstone dust and burnable logs were not\n");
		out.append("ranked by the author: glowstone is priced as wart (a nether item) and logs at half a coal (a coal is one extra step on a log, the author's figure). Change `PRICE` in `BalanceSweepTest` and regenerate to retune.\n");
		out.append("Heat is priced per bucket of feed through a route, divided by the route's speed (a slow route holds the burner longer): " + heatPrices() + ". So the same recipe\n");
		out.append("at a hotter heat costs more. These are first-pass figures for the author to tune (`HEAT_PRICE` in `BalanceSweepTest`).\n");
		out.append("A route that compresses a gas is priced " + f(COMPRESSION_PRICE, 1) + " per bucket of feed, divided by its speed, for the condenser's load on its shaft. A route that needs a Catalyst Section adds the zinc that keeps it: a zinc ingot takes one step of wear off, one step is " + BedLink.FEED_PER_STEP + " mB of feed, and a zinc ingot is priced at its entry above (the upkeep applies in the wear mode; out of it the bed never wears, and the section's one-off crafting cost is not counted).\n");
		out.append("Electricity is not priced: the injector assist and ignition coil show the charge they draw (below).\n\n");
		out.append("| Fuel | Raw feed per bucket (mB) | Catalyst items per bucket | What the column needs | Cost per bucket |\n| --- | ---: | --- | --- | ---: |\n");
		for (Fuel fuel : FUELS) {
			Cost c = costOf(fuel);
			if (c == null)
				out.append("| " + fuel.name + " | no column recipe | — | — | — |\n");
			else
				out.append("| " + fuel.name + " | " + f(c.rootMb * 1000, 0) + " " + c.root.replace('_', ' ') + " | " + items(c) + " | " + needs(c) + " | " + f(bucketCost(c), 1) + " |\n");
		}
		Cost synthesis = cost("methanol_synthesis");
		out.append("| Methanol, synthesis | " + f(synthesis.rootMb * 1000, 0) + " " + synthesis.root.replace('_', ' ') + " | " + items(synthesis) + " | " + needs(synthesis) + " | "
			+ f(bucketCost(synthesis), 1) + " |\n");
		Cost superheated = cost("ethanol_superheated");
		out.append("| Ethanol, superheated | " + f(superheated.rootMb * 1000, 0) + " " + superheated.root.replace('_', ' ') + " | " + items(superheated) + " | " + needs(superheated) + " | "
			+ f(bucketCost(superheated), 1) + " |\n");

		String group = "";
		for (Row row : rows) {
			boolean pilot = row.mode == Mode.PILOT;
			if (!row.group().equals(group)) {
				group = row.group();
				out.append("\n## " + group + "\n\n| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | " + (pilot ? "Pilot diesel (mB/s) | " : "")
					+ "Economy | Work per cost |\n| --- | ---: | ---: | ---: | ---: | " + (pilot ? "---: | " : "") + "---: | ---: |\n");
			}
			double perCost = workPerCost(row);
			if (!row.runs())
				out.append("| " + row.fuel.name + " | — | — | — | — | " + (pilot ? "— | " : "") + "— | — |\n");
			else
				out.append("| " + row.fuel.name + " | " + f(row.power, 0) + " | " + f(row.steamEngines(), 2) + " | " + f(row.rpm, 0) + " | "
					+ f(row.fuelRate, 2) + " | " + (pilot ? f(row.pilotRate(), 2) + " | " : "") + f(row.economy(), 0) + " | "
					+ (perCost > 0 ? f(perCost, 0) : "—") + " |\n");
		}

		out.append("\n## Who leads each group\n\n");
		out.append("The fuel with the most power, the fuel with the best economy, and the fuel that gives the most work for what a bucket costs (the prices\n");
		out.append("above) in each group, then any fuel that leads nowhere. A fuel that is never best is either a cheap early fuel by design or a question for\n");
		out.append("the author. Biodiesel and naphtha have no cost, so they cannot lead on it.\n\n");
		out.append("| Group | Most power | Best economy | Most work per cost |\n| --- | --- | --- | --- |\n");
		Set<String> leaders = new TreeSet<>();
		for (String g : rows.stream().map(Row::group).distinct().toList()) {
			List<Row> running = rows.stream().filter(r -> r.group().equals(g) && r.runs()).toList();
			if (running.isEmpty())
				continue;
			Row power = running.stream().max(Comparator.comparingDouble((Row r) -> r.power)).orElseThrow();
			Row economy = running.stream().max(Comparator.comparingDouble(Row::economy)).orElseThrow();
			Row worth = running.stream().filter(r -> workPerCost(r) > 0).max(Comparator.comparingDouble(BalanceSweepTest::workPerCost)).orElse(null);
			leaders.add(power.fuel.name);
			leaders.add(economy.fuel.name);
			if (worth != null)
				leaders.add(worth.fuel.name);
			out.append("| " + g + " | " + power.fuel.name + " | " + economy.fuel.name + " | " + (worth == null ? "—" : worth.fuel.name) + " |\n");
		}
		List<String> never = FUELS.stream().map(Fuel::name).filter(n -> !leaders.contains(n)).toList();
		out.append("\nLeads nowhere: " + (never.isEmpty() ? "none" : String.join(", ", never)) + ".\n");

		out.append("\n## What the injector assist and ignition coil buy\n\n");
		out.append("The precision build with each bonus fitted to every cylinder and all the charge it wants, against the same engine without. Both draw from a\n");
		out.append("battery bank: " + f(InjectorAssist.COST, 1) + " sparks for each assisted shot, " + f(IgnitionCoil.COST, 1) + " for each coiled spark (" + BatteryEnergy.FE_PER_SPARK
			+ " FE a spark), and a shot they could not draw charge for is a plain one, so this is the best case. The coil only acts on a spark plug, so it does\n");
		out.append("nothing in the compression and pilot-shot modes. Charge is for both fitted, FE per second at the engine's best speed. Economy is mB per second\n");
		out.append("of main fuel for the same power, so a positive change is a better engine. Every engine here has a MAF sensor, so the injector's flow limit\n");
		out.append("applies, but at the turbochargers' default boost it seldom binds; the assist's main job is raising that limit (" + f(InjectorAssist.FLOW, 1)
			+ " times) on a heavily boosted engine, which the next section measures.\n\n");
		for (Induction induction : INDUCTIONS)
			for (Mode mode : Mode.values()) {
				List<Row> bases = rows.stream().filter(r -> r.build == BUILDS.get(1) && r.induction == induction && r.mode == mode && r.runs()).toList();
				if (bases.isEmpty())
					continue;
				out.append("### Precision / " + induction.name + " / " + mode.label + "\n\n");
				out.append("| Fuel | Power (SU) | Assist | Coil | Both | Economy with both | Charge with both (FE/s) |\n| --- | ---: | ---: | ---: | ---: | ---: | ---: |\n");
				for (Row b : bases) {
					Row assist = find(all, b, Upgrade.ASSIST);
					Row coil = find(all, b, Upgrade.COIL);
					Row both = find(all, b, Upgrade.BOTH);
					out.append("| " + b.fuel.name + " | " + f(b.power, 0) + " | " + change(b.power, assist.power) + " | " + change(b.power, coil.power) + " | "
						+ change(b.power, both.power) + " | " + change(b.economy(), both.economy()) + " | " + f(both.chargeFePerSecond(), 0) + " |\n");
				}
				out.append("\n");
			}

		out.append("## Heavy boost and the injector limit\n\n");
		out.append("The precision build on spark ignition with a MAF sensor, the turbochargers' boost limit raised, and the injector assist fitted or not. A MAF sensor\n");
		out.append("asks for the fuel the air needs, and an injector can only deliver so much (`CylinderSpec.maxFuelPerShot` times the fuel's flow figure), so a fuel that\n");
		out.append("needs a bigger shot (a thin one like methanol or ethanol) runs lean once the air outgrows it. \"Held back\" is the most of the MAF's shot the injector\n");
		out.append("refused, in the last third of the run; the assist raises the limit " + f(InjectorAssist.FLOW, 1) + " times. Charge is what the assist draws, FE per second.\n\n");
		for (Induction rigInduction : BOOST_RIG) {
			out.append("### Precision / " + rigInduction.name + "\n\n");
			out.append("| Fuel | Power (SU) | Held back | With assist (SU) | Held back | Gain | Assist charge (FE/s) |\n| --- | ---: | ---: | ---: | ---: | ---: | ---: |\n");
			for (Row plain : rig().stream().filter(r -> r.induction == rigInduction && r.upgrade == Upgrade.NONE).toList()) {
				if (!plain.runs()) {
					out.append("| " + plain.fuel.name + " | — | — | — | — | — | — |\n");
					continue;
				}
				Row assisted = find(rig(), plain, Upgrade.ASSIST);
				out.append("| " + plain.fuel.name + " | " + f(plain.power, 0) + " | " + f(plain.capped * 100, 0) + "% | " + f(assisted.power, 0) + " | "
					+ f(assisted.capped * 100, 0) + "% | " + change(plain.power, assisted.power) + " | " + f(assisted.chargeFePerSecond(), 0) + " |\n");
			}
			out.append("\n");
		}

		out.append("## Steps between neighbours\n\n");
		out.append("What each step up buys on gasoline with spark ignition, so a step that buys little or nothing is easy to see.\n\n");
		out.append("| Step | Power before | Power after | Change |\n| --- | ---: | ---: | ---: |\n");
		Row crude = pick(rows, "Crude", "Naturally aspirated", "Gasoline");
		Row precise = pick(rows, "Precision", "Naturally aspirated", "Gasoline");
		step(out, "Crude to precision parts", crude, precise);
		for (String name : new String[] {"1 turbo", "2 turbos", "Supercharger", "Turbo + intercooler"})
			step(out, "Precision: naturally aspirated to " + name.toLowerCase(Locale.ROOT), precise, pick(rows, "Precision", name, "Gasoline"));
		step(out, "Precision: add an injector assist", precise, find(all, precise, Upgrade.ASSIST));
		step(out, "Precision: add an ignition coil", precise, find(all, precise, Upgrade.COIL));
		return out.toString();
	}

	/** The row for the same fuel, build, induction and mode with {@code upgrade} fitted. */
	private static Row find(List<Row> rows, Row like, Upgrade upgrade) {
		return rows.stream().filter(r -> r.fuel == like.fuel && r.mode == like.mode && r.build == like.build && r.induction == like.induction
			&& r.upgrade == upgrade).findFirst().orElseThrow();
	}

	private static Row pick(List<Row> rows, String build, String induction, String fuel) {
		return rows.stream().filter(r -> r.mode == Mode.SPARK && r.upgrade == Upgrade.NONE && r.build.name.equals(build)
			&& r.induction.name.equals(induction) && r.fuel.name.equals(fuel)).findFirst().orElseThrow();
	}

	private static void step(StringBuilder out, String label, Row from, Row to) {
		out.append("| " + label + " | " + f(from.power, 0) + " | " + f(to.power, 0) + " | " + change(from.power, to.power) + " |\n");
	}

	/** A route that needs a condenser and a bed costs the machinery and the zinc on top of its heat, so it is never priced as its bare recipe. */
	@Test
	void aRouteThatNeedsACondenserAndABedPaysForThem() {
		Cost synthesis = cost("methanol_synthesis");
		assertTrue(synthesis.machinery > 0, "the condenser's load is priced");
		assertTrue(synthesis.items.getOrDefault("zinc_ingot", 0.0) > 0, "the bed's zinc upkeep is priced");
		assertTrue(synthesis.needs.contains("Catalyst Section") && synthesis.needs.contains("turning Compression Condenser"), "and both are named");
		double bare = synthesis.rootMb * price(synthesis.root) + synthesis.heat;
		assertTrue(bucketCost(synthesis) > bare, "the bucket costs more than feed and heat alone");
		assertTrue(bucketCost(synthesis) > bucketCost(cost("ethanol")), "and a bucket of synthesised methanol is dearer than ethanol");
		Cost crude = cost("methanol");
		assertEquals(0, crude.machinery, 0, "the crude route needs neither");
	}

	/** The author's ordering of what things are worth (2026-12-04): the prices must keep it. */
	@Test
	void pricesKeepTheAuthorsOrdering() {
		assertTrue(price("#coals") < price("nether_wart"), "coal is the lowest tier, wart the middle");
		assertTrue(price("nether_wart") < price("blaze_powder"), "blaze powder is the high tier");
		assertTrue(price("water") < price("sugar_mash"), "sugar mash costs more than water");
		assertTrue(price("water") < price("plant_oil"), "plant oil costs more than water");
		assertEquals(price("plant_oil"), price("sugar_mash"), 0.5, "plant oil and sugar mash cost about the same");
	}

	@Test
	void sweepIsDeterministic() {
		Row first = run(FUELS.get(5), Mode.SPARK, BUILDS.get(0), INDUCTIONS.get(0), Upgrade.NONE);
		Row second = run(FUELS.get(5), Mode.SPARK, BUILDS.get(0), INDUCTIONS.get(0), Upgrade.NONE);
		assertEquals(first, second);
		assertTrue(first.runs(), "gasoline on a crude spark engine must run");
	}

	@Test
	void everyUpgradeStepOnGasolineIsAStepUp() {
		List<Row> rows = base(sweep());
		Row precise = pick(rows, "Precision", "Naturally aspirated", "Gasoline");
		assertTrue(precise.power > pick(rows, "Crude", "Naturally aspirated", "Gasoline").power, "precision parts beat crude");
		for (String name : new String[] {"1 turbo", "Supercharger"})
			assertTrue(pick(rows, "Precision", name, "Gasoline").power > precise.power, name + " beats naturally aspirated");
	}

	@Test
	void aPilotShotLightsASparkFuelWithNoPlugAndBurnsAboutItsShareOfDiesel() {
		Row piloted = run(FUELS.get(5), Mode.PILOT, BUILDS.get(1), INDUCTIONS.get(0), Upgrade.NONE);
		assertTrue(piloted.runs(), "gasoline with a pilot shot and no plug must run");
		assertEquals(CylinderModel.PILOT_SHARE, piloted.pilotRatio, 0.03, "diesel drawn for each mB of gasoline");
		Row unlit = run(FUELS.get(5), Mode.COMPRESSION, BUILDS.get(1), INDUCTIONS.get(0), Upgrade.NONE);
		assertTrue(!unlit.runs(), "gasoline with no plug and no pilot does not run");
	}

	@Test
	void anUpgradeNeverCostsPowerAndTheCoilDrawsNothingWithoutAPlug() {
		List<Row> all = sweep();
		for (Row b : base(all)) {
			if (b.build != BUILDS.get(1) || !b.runs())
				continue;
			for (Upgrade upgrade : new Upgrade[] {Upgrade.ASSIST, Upgrade.COIL, Upgrade.BOTH})
				assertTrue(find(all, b, upgrade).power >= b.power * 0.999,
					upgrade.label + " lost power on " + b.fuel.name + " / " + b.group() + ": " + b.power + " to " + find(all, b, upgrade).power);
			if (b.mode != Mode.SPARK)
				assertEquals(0, find(all, b, Upgrade.COIL).chargeRatio, 0, "a coil needs a plug to draw: " + b.group());
		}
	}

	@Test
	void theInjectorLimitBindsOnlyAtHeavyBoostAndTheAssistLiftsIt() {
		List<Row> rows = rig();
		Induction light = BOOST_RIG.get(0);
		Induction heavy = BOOST_RIG.get(3);
		for (Row row : rows)
			if (row.induction == light && row.runs())
				assertEquals(0, row.capped, 0.005, "the injector keeps up at default boost: " + row.fuel.name);
		for (Row plain : rows) {
			if (plain.upgrade != Upgrade.NONE || !plain.runs())
				continue;
			Row assisted = find(rows, plain, Upgrade.ASSIST);
			assertTrue(assisted.power >= plain.power * 0.999, "the assist never loses power: " + plain.fuel.name + " at " + plain.induction.name);
			assertTrue(assisted.capped <= plain.capped + 1e-9, "the assist never holds more back: " + plain.fuel.name + " at " + plain.induction.name);
		}
		Row methanol = rows.stream().filter(r -> r.induction == heavy && r.upgrade == Upgrade.NONE && r.fuel.spec == FuelSpec.METHANOL).findFirst().orElseThrow();
		assertTrue(methanol.capped > 0.1, "a thin fuel is held back at heavy boost: " + methanol.capped);
		assertTrue(find(rows, methanol, Upgrade.ASSIST).power > methanol.power * 1.2, "the assist is worth well over a fifth to it there");
	}

	@Test
	void tableMatchesTheCommittedFile() throws IOException {
		String expected = table();
		if (System.getenv("BALANCE_SWEEP_REGEN") != null) {
			Files.writeString(FILE, expected, StandardCharsets.UTF_8);
			return;
		}
		String actual = Files.readString(FILE, StandardCharsets.UTF_8).replace("\r\n", "\n");
		assertEquals(expected, actual, "docs/BALANCE-SWEEP.md is out of date: rerun BalanceSweepTest with BALANCE_SWEEP_REGEN=1");
	}
}
