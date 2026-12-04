package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.createengines.engine.EngineMilestones;

/**
 * Writes docs/BALANCE-SWEEP.md: every fuel, cylinder build and induction setup of one six-cylinder in-line engine run on the
 * dynamometer, so tier and balance questions are settled with the whole table in front of the author. Read-only: it measures the
 * real simulation and changes nothing in it. The test compares what the code gives with the committed file; with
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

	private record Induction(String name, int turbos, boolean blower, boolean intercooler) {
	}

	/** One measured engine. {@code power} is SU at the best speed; zero means it would not run. */
	private record Row(Fuel fuel, boolean spark, Build build, Induction induction, double power, double rpm, double fuelRate) {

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

		String group() {
			return build.name + " / " + induction.name + " / " + (spark ? "spark" : "compression");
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

	private static final Path RECIPES = Path.of("src/main/resources/data/create_engines/recipe/refining");

	/** What one mB of a fuel takes through the column recipes: the raw feed it comes from and the catalyst items used on the way. */
	private record Cost(String root, double rootMb, Map<String, Double> items) {
	}

	/**
	 * Walks the column recipe for {@code route} back to a feed no recipe makes (gasoline to diesel to plant oil), so the cost is in
	 * raw feed and catalysts, per mB of the final fuel. {@code null} for a fuel with no column recipe here.
	 */
	private static Cost cost(String route) {
		if (route == null)
			return null;
		double need = 1;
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
			if (json.has("catalyst")) {
				JsonObject catalyst = json.getAsJsonObject("catalyst");
				JsonObject ingredient = catalyst.getAsJsonObject("ingredient");
				String name = ingredient.has("item") ? ingredient.get("item").getAsString() : "#" + ingredient.get("tag").getAsString();
				items.merge(name.replace("minecraft:", ""), need / catalyst.get("feed_per_item").getAsDouble(), Double::sum);
			}
			String fluid = feed.get("fluid").getAsString();
			String next = fluid.substring(fluid.indexOf(':') + 1);
			if (!Files.exists(RECIPES.resolve(next + ".json")))
				return new Cost(next, need, items);
			file = next;
		}
	}

	/** A bucket of this fuel's cost in raw feed, as the cost walk gives it; plant oil is its own raw feed. */
	private static Cost costOf(Fuel fuel) {
		return fuel.spec == FuelSpec.PLANT_OIL ? new Cost("plant_oil", 1, Map.of()) : cost(fuel.route);
	}

	/**
	 * What things are worth, in one unit where a coal is 1. The author's ordering: coal is the lowest tier of catalyst, nether wart
	 * the middle, blaze powder the high; sugar mash is dearer than water, and plant oil and sugar mash are about equal. The numbers
	 * are a first pass that respects that ordering, for the author to tune. Glowstone dust (a nether item, so mid like wart) and
	 * burnable logs (cheap, so lowest like coal) were not ranked by the author. Fluids are per bucket (1000 mB), items per item.
	 * An unlisted catalyst or feed stops the sweep, so a new one has to be priced.
	 */
	private static final Map<String, Double> PRICE = Map.of("#coals", 1.0, "#logs_that_burn", 1.0, "nether_wart", 3.0, "glowstone_dust", 3.0,
		"blaze_powder", 10.0, "water", 0.5, "plant_oil", 4.0, "sugar_mash", 4.0);

	private static double price(String name) {
		Double value = PRICE.get(name);
		if (value == null)
			throw new IllegalStateException("BalanceSweepTest.PRICE has no price for " + name);
		return value;
	}

	/** What a bucket of the fuel costs in {@link #PRICE} units: its raw feed and every catalyst item along the way. */
	private static double bucketCost(Cost cost) {
		double total = cost.rootMb * price(cost.root);
		for (Map.Entry<String, Double> item : cost.items.entrySet())
			total += item.getValue() * 1000 * price(item.getKey());
		return total;
	}

	/** SU of work for each unit of cost: a bucket's energy (economy, SU per mB/s, over 1000 mB) over what the bucket costs. */
	private static double workPerCost(Row row) {
		Cost cost = costOf(row.fuel);
		return cost == null || !row.runs() ? 0 : row.economy() * 1000 / bucketCost(cost);
	}

	private static String prices() {
		List<String> parts = new ArrayList<>();
		new java.util.TreeMap<>(PRICE).forEach((name, value) -> parts.add(name.replace("#", "").replace('_', ' ') + " " + f(value, 1)
			+ (java.util.Set.of("water", "plant_oil", "sugar_mash").contains(name) ? " per bucket" : "")));
		return String.join(", ", parts);
	}

	private static String items(Cost cost) {
		if (cost.items.isEmpty())
			return "none";
		List<String> parts = new ArrayList<>();
		cost.items.forEach((name, perMb) -> parts.add(f(perMb * 1000, 2) + " " + name));
		return String.join(", ", parts);
	}

	private static Row run(Fuel fuel, boolean spark, Build build, Induction induction) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		double step = 720d / CYLINDERS;
		for (int i = 0; i < CYLINDERS; i++) {
			double fire = i * step;
			CylinderModel model = new CylinderModel(build.spec, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(fuel.spec);
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = spark ? IgnitionSource.UNLIMITED : IgnitionSource.NONE;
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, CYLINDERS * 0.35 + 1, (CYLINDERS * 2 + 1) * 0.01);
		for (CylinderModel model : models)
			model.resetGas(0);
		for (int t = 0; t < induction.turbos; t++)
			sim.addTurbo(new Turbocharger(models, models, 1));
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
			return new Row(fuel, spark, build, induction, 0, 0, 0);
		for (CylinderModel c : sim.cylinders())
			c.resetGas(c.pistonAngle(0, 1));
		for (int t = 0; t < 600; t++)
			sim.tickDriven(EngineSimulation.rpmToOmega(bestRpm), 1);
		return new Row(fuel, spark, build, induction, best, bestRpm, sim.fuelRate());
	}

	private static List<Row> sweep() {
		List<Row> rows = new ArrayList<>();
		for (Build build : BUILDS)
			for (Induction induction : INDUCTIONS)
				for (boolean spark : new boolean[] {true, false})
					for (Fuel fuel : FUELS)
						rows.add(run(fuel, spark, build, induction));
		return rows;
	}

	private static String f(double value, int decimals) {
		return String.format(Locale.ROOT, "%." + decimals + "f", value);
	}

	static String table() {
		List<Row> rows = sweep();
		StringBuilder out = new StringBuilder();
		out.append("# Balance sweep\n\n");
		out.append("Every fuel, cylinder build and induction setup of one " + CYLINDERS + "-cylinder in-line engine, run on the dynamometer with unlimited fuel, an\n");
		out.append("air-matched shot and Create's usual 256 RPM limit. Power is SU at the best speed; a steam engine is " + f(STEAM, 0) + " SU. Economy is SU of power for\n");
		out.append("each mB per second of fuel. A dash means the engine does not run in that ignition mode. This file is written by `BalanceSweepTest` from the\n");
		out.append("real simulation and the test fails if it no longer matches: after a change you meant, run the test with `BALANCE_SWEEP_REGEN=1` and the diff of\n");
		out.append("this file is the review. It only measures. The limits that hold the tiers are in `ProgressionBalanceTest` and `CombustionOutputTest`.\n\n");

		out.append("## What a bucket costs\n\n");
		out.append("A bucket (1000 mB) of each fuel through the shipped column recipes in `data/create_engines/recipe/refining/`, walked back to the raw feed:\n");
		out.append("gasoline and kerosene are made from diesel, which is made from plant oil. Read from the recipe files, so it moves when they do. Catalyst\n");
		out.append("items are added up with the prices below, which are the author's ordering and first-pass numbers. Biodiesel and naphtha have no\n");
		out.append("column recipe here (biodiesel is made in a basin, naphtha comes from other mods) and have no cost in this sweep. Costs do not count heat, speed or\n");
		out.append("the cost of building the column.\n\n");
		out.append("Prices, in units where a coal is 1: " + prices() + ". Coal is the lowest tier of catalyst, nether wart the middle, blaze powder the high; sugar mash\n");
		out.append("costs more than water, and plant oil and sugar mash cost about the same (the author's ordering). Glowstone dust and burnable logs were not\n");
		out.append("ranked by the author: glowstone is priced as wart (a nether item) and logs as coal. Change `PRICE` in `BalanceSweepTest` and regenerate to retune.\n\n");
		out.append("| Fuel | Raw feed per bucket (mB) | Catalyst items per bucket | Cost per bucket |\n| --- | ---: | --- | ---: |\n");
		for (Fuel fuel : FUELS) {
			Cost c = costOf(fuel);
			if (c == null)
				out.append("| " + fuel.name + " | no column recipe | — | — |\n");
			else
				out.append("| " + fuel.name + " | " + f(c.rootMb * 1000, 0) + " " + c.root.replace('_', ' ') + " | " + items(c) + " | " + f(bucketCost(c), 1) + " |\n");
		}
		Cost superheated = cost("ethanol_superheated");
		out.append("| Ethanol, superheated | " + f(superheated.rootMb * 1000, 0) + " " + superheated.root.replace('_', ' ') + " | " + items(superheated) + " | "
			+ f(bucketCost(superheated), 1) + " |\n");

		String group = "";
		for (Row row : rows) {
			if (!row.group().equals(group)) {
				group = row.group();
				out.append("\n## " + group + "\n\n| Fuel | Power (SU) | Steam engines | Best RPM | Fuel (mB/s) | Economy | Work per cost |\n| --- | ---: | ---: | ---: | ---: | ---: | ---: |\n");
			}
			double perCost = workPerCost(row);
			if (!row.runs())
				out.append("| " + row.fuel.name + " | — | — | — | — | — | — |\n");
			else
				out.append("| " + row.fuel.name + " | " + f(row.power, 0) + " | " + f(row.steamEngines(), 2) + " | " + f(row.rpm, 0) + " | "
					+ f(row.fuelRate, 2) + " | " + f(row.economy(), 0) + " | " + (perCost > 0 ? f(perCost, 0) : "—") + " |\n");
		}

		out.append("\n## Who leads each group\n\n");
		out.append("The fuel with the most power, the fuel with the best economy, and the fuel that gives the most work for what a bucket costs (the prices\n");
		out.append("above) in each group, then any fuel that leads nowhere. A fuel that is never best is either a cheap early fuel by design or a question for\n");
		out.append("the author. Biodiesel and naphtha have no cost, so they cannot lead on it.\n\n");
		out.append("| Group | Most power | Best economy | Most work per cost |\n| --- | --- | --- | --- |\n");
		java.util.Set<String> leaders = new java.util.TreeSet<>();
		for (String g : rows.stream().map(Row::group).distinct().toList()) {
			List<Row> running = rows.stream().filter(r -> r.group().equals(g) && r.runs()).toList();
			if (running.isEmpty())
				continue;
			Row power = running.stream().max(java.util.Comparator.comparingDouble((Row r) -> r.power)).orElseThrow();
			Row economy = running.stream().max(java.util.Comparator.comparingDouble(Row::economy)).orElseThrow();
			Row oil = running.stream().filter(r -> workPerCost(r) > 0)
				.max(java.util.Comparator.comparingDouble(BalanceSweepTest::workPerCost)).orElse(null);
			leaders.add(power.fuel.name);
			leaders.add(economy.fuel.name);
			if (oil != null)
				leaders.add(oil.fuel.name);
			out.append("| " + g + " | " + power.fuel.name + " | " + economy.fuel.name + " | " + (oil == null ? "—" : oil.fuel.name) + " |\n");
		}
		List<String> never = FUELS.stream().map(Fuel::name).filter(n -> !leaders.contains(n)).toList();
		out.append("\nLeads nowhere: " + (never.isEmpty() ? "none" : String.join(", ", never)) + ".\n");

		out.append("\n## Steps between neighbours\n\n");
		out.append("What each step up buys on gasoline with spark ignition, so a step that buys little or nothing is easy to see.\n\n");
		out.append("| Step | Power before | Power after | Change |\n| --- | ---: | ---: | ---: |\n");
		Row crude = pick(rows, "Crude", "Naturally aspirated", "Gasoline");
		Row precise = pick(rows, "Precision", "Naturally aspirated", "Gasoline");
		step(out, "Crude to precision parts", crude, precise);
		for (String name : new String[] {"1 turbo", "2 turbos", "Supercharger", "Turbo + intercooler"})
			step(out, "Precision: naturally aspirated to " + name.toLowerCase(Locale.ROOT), precise, pick(rows, "Precision", name, "Gasoline"));
		return out.toString();
	}

	private static Row pick(List<Row> rows, String build, String induction, String fuel) {
		return rows.stream().filter(r -> r.spark && r.build.name.equals(build) && r.induction.name.equals(induction) && r.fuel.name.equals(fuel))
			.findFirst().orElseThrow();
	}

	private static void step(StringBuilder out, String label, Row from, Row to) {
		double change = from.power > 0 ? (to.power / from.power - 1) * 100 : 0;
		out.append("| " + label + " | " + f(from.power, 0) + " | " + f(to.power, 0) + " | " + (change >= 0 ? "+" : "") + f(change, 1) + "% |\n");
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
		Row first = run(FUELS.get(5), true, BUILDS.get(0), INDUCTIONS.get(0));
		Row second = run(FUELS.get(5), true, BUILDS.get(0), INDUCTIONS.get(0));
		assertEquals(first, second);
		assertTrue(first.runs(), "gasoline on a crude spark engine must run");
	}

	@Test
	void everyUpgradeStepOnGasolineIsAStepUp() {
		List<Row> rows = sweep();
		Row precise = pick(rows, "Precision", "Naturally aspirated", "Gasoline");
		assertTrue(precise.power > pick(rows, "Crude", "Naturally aspirated", "Gasoline").power, "precision parts beat crude");
		for (String name : new String[] {"1 turbo", "Supercharger"})
			assertTrue(pick(rows, "Precision", name, "Gasoline").power > precise.power, name + " beats naturally aspirated");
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
