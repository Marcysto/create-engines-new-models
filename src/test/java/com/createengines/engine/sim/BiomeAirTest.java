package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The air is as warm as the biome at the intakes. An option, off by default: temperate air is exactly what every engine had. */
class BiomeAirTest {

	@AfterEach
	void resetTuning() {
		Tuning.reset();
	}

	@Test
	void everyTemperateBiomeIsExactlyTheReference() {
		for (double biome : new double[] { 0.5, 0.6, 0.7, 0.8, 0.95 }) {
			assertEquals(BiomeAir.REFERENCE_CELSIUS, BiomeAir.celsius(biome), "biome " + biome);
			assertEquals(1, BiomeAir.chargeTemperature(BiomeAir.celsius(biome)), "biome " + biome);
		}
	}

	@Test
	void vanillaColdAndHotBiomesReadAsTheirDegrees() {
		assertEquals(5, BiomeAir.celsius(0.25), 1e-9);
		assertEquals(-10, BiomeAir.celsius(0), 1e-9);
		assertEquals(39.95, BiomeAir.celsius(2), 1e-9);
		assertEquals(BiomeAir.COLDEST, BiomeAir.celsius(-0.7));
		assertEquals(-10, BiomeAir.COLDEST);
	}

	@Test
	void colderAirIsDenserAndWarmerIsThinner() {
		double previous = Double.MAX_VALUE;
		for (double biome = -1; biome <= 3; biome += 0.05) {
			double density = BiomeAir.density(BiomeAir.celsius(biome));
			assertTrue(density <= previous, "no denser in a warmer biome, at " + biome);
			previous = density;
		}
		assertTrue(BiomeAir.density(-10) > 1);
		assertTrue(BiomeAir.density(40) < 1);
	}

	@Test
	void anyTemperatureAModCouldGiveIsFiniteAndBounded() {
		Random random = new Random(26);
		double[] hostile = { Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.MAX_VALUE, -Double.MAX_VALUE, -1e300 };
		for (int i = 0; i < 2000; i++) {
			double biome = i < hostile.length ? hostile[i] : (random.nextDouble() - 0.5) * 1000;
			double degrees = BiomeAir.celsius(biome);
			double charge = BiomeAir.chargeTemperature(degrees);
			assertTrue(degrees >= BiomeAir.COLDEST && degrees <= BiomeAir.HOTTEST, biome + " gave " + degrees);
			assertTrue(Double.isFinite(charge) && charge > 0.8 && charge < 1.1, biome + " gave " + charge);
		}
		assertEquals(BiomeAir.REFERENCE_CELSIUS, BiomeAir.celsius(Double.NaN), "a biome with no temperature is temperate");
		assertEquals(1, BiomeAir.clamp(Double.NaN));
		assertEquals(BiomeAir.chargeTemperature(BiomeAir.HOTTEST), BiomeAir.clamp(50));
		assertEquals(BiomeAir.chargeTemperature(BiomeAir.COLDEST), BiomeAir.clamp(-50));
		assertEquals(1, BiomeAir.chargeTemperature(Double.NaN));
	}

	private static List<CylinderModel> cylinders(FuelSpec fuel, boolean spark) {
		return cylinders(fuel, spark, false);
	}

	private static List<CylinderModel> cylinders(FuelSpec fuel, boolean spark, boolean precisionInjector) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180d;
			CylinderModel model = new CylinderModel(CylinderSpec.build(false, false, false, precisionInjector), CamProfile.BASIC,
				fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(fuel);
			model.metering = 2;
			model.airMatch = 1;
			if (spark)
				model.ignition = IgnitionSource.UNLIMITED;
			models.add(model);
		}
		return models;
	}

	/** A four with the air at this many degrees, at the density given, with a turbo to this boost and this many intercoolers. */
	private static EngineSimulation engine(FuelSpec fuel, boolean spark, double degrees, double density, double boost, int coolers) {
		return engine(cylinders(fuel, spark), degrees, density, boost, coolers);
	}

	private static EngineSimulation engine(List<CylinderModel> models, double degrees, double density, double boost, int coolers) {
		EngineSimulation sim = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		sim.setAmbientDensity(density);
		sim.setAirTemperature(BiomeAir.chargeTemperature(degrees));
		if (boost > 0) {
			Turbocharger unit = new Turbocharger(models, models, 1);
			unit.limit = boost;
			sim.addTurbo(unit);
		}
		for (int i = 0; i < coolers; i++)
			sim.addIntercooler(new Intercooler(models));
		return sim;
	}

	private static double peak(EngineSimulation sim) {
		double best = 0;
		for (double torque : Dynamometer.torqueCurve(sim))
			best = Math.max(best, torque);
		return best;
	}

	private static double gasoline(double degrees, double boost, int coolers) {
		return peak(engine(FuelSpec.GASOLINE, true, degrees, 1, boost, coolers));
	}

	@Test
	void temperateAirIsExactlyAnEngineThatWasNeverTold() {
		List<CylinderModel> models = cylinders(FuelSpec.GASOLINE, true);
		EngineSimulation untold = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		assertEquals(peak(untold), gasoline(20, 0, 0));
	}

	@Test
	void anEngineGainsInTheColdAndLosesInTheHeat() {
		double temperate = gasoline(20, 0, 0);
		assertTrue(gasoline(-10, 0, 0) > temperate * 1.03);
		assertTrue(gasoline(40, 0, 0) < temperate * 0.98);
	}

	@Test
	void anIntercoolerClosesMostOfAHotBiomesGap() {
		for (double boost : new double[] { 0, 0.6 }) {
			double temperate = gasoline(20, boost, 1);
			double cooled = temperate - gasoline(40, boost, 1);
			double bare = gasoline(20, boost, 0) - gasoline(40, boost, 0);
			assertTrue(cooled < bare * 0.5, "at boost " + boost + " an intercooled engine lost " + cooled + ", a bare one " + bare);
		}
	}

	@Test
	void anIntercoolerNeverWarmsColdAir() {
		EngineSimulation bare = engine(FuelSpec.GASOLINE, true, -10, 1, 0, 0);
		EngineSimulation cooled = engine(FuelSpec.GASOLINE, true, -10, 1, 0, 2);
		bare.tickDriven(EngineSimulation.rpmToOmega(64), 1);
		cooled.tickDriven(EngineSimulation.rpmToOmega(64), 1);
		double cold = bare.cylinders().get(0).intakeTemperature;
		assertEquals(BiomeAir.chargeTemperature(-10), cold, 1e-9);
		assertEquals(cold, cooled.cylinders().get(0).intakeTemperature, 1e-9);
	}

	@Test
	void theBiomeAndThinAirMultiply() {
		double thin = peak(engine(FuelSpec.GASOLINE, true, 20, 0.7, 0, 0));
		assertTrue(peak(engine(FuelSpec.GASOLINE, true, -10, 0.7, 0, 0)) > thin);
		assertTrue(peak(engine(FuelSpec.GASOLINE, true, 40, 0.7, 0, 0)) < thin);
		assertTrue(peak(engine(FuelSpec.GASOLINE, true, -10, 0.7, 0, 0)) < gasoline(-10, 0, 0));
	}

	/** Cold air is nearer to not lighting at all, so every speed is held to it, not only the best one. */
	@Test
	void aCompressionEngineStillLightsAtEverySpeedInTheColdestAir() {
		for (FuelSpec fuel : new FuelSpec[] { FuelSpec.DIESEL, FuelSpec.BIODIESEL, FuelSpec.KEROSENE, FuelSpec.PLANT_OIL }) {
			double[] temperate = Dynamometer.torqueCurve(engine(fuel, false, 20, 1, 0, 0));
			double[] coldest = Dynamometer.torqueCurve(engine(fuel, false, BiomeAir.COLDEST, 1, 0, 0));
			for (int i = 0; i < temperate.length; i++)
				if (temperate[i] > 0)
					assertTrue(coldest[i] > temperate[i] * 0.95,
						fuel + " at point " + i + " made " + coldest[i] + " in the cold against " + temperate[i]);
		}
	}

	/** A boosted engine already giving all its injector can has no fuel for the extra air; a bigger injector does. */
	@Test
	void coldAirPaysABoostedEngineOnlyWithTheFuelToBurnIt() {
		double stock = gasoline(-10, 0.6, 0) / gasoline(20, 0.6, 0);
		double precise = peak(engine(cylinders(FuelSpec.GASOLINE, true, true), -10, 1, 0.6, 0))
			/ peak(engine(cylinders(FuelSpec.GASOLINE, true, true), 20, 1, 0.6, 0));
		assertTrue(stock < 1, "the stock injector is already full: " + stock);
		assertTrue(precise > 1.05, "with fuel to spare the cold pays: " + precise);
	}

	/** Only fuel makes power: on a fixed shot, denser air makes a lean engine leaner and a rich one cleaner. */
	@Test
	void onAFixedShotWhatTheColdDoesDependsOnTheMixture() {
		assertTrue(fixedShot(-10, 1) < fixedShot(20, 1), "lean at temperate loses in the cold");
		assertTrue(fixedShot(-10, 2) > fixedShot(20, 2), "rich at temperate gains in the cold");
		assertTrue(fixedShot(40, 1) > fixedShot(20, 1));
		assertTrue(fixedShot(40, 2) < fixedShot(20, 2));
	}

	private static double fixedShot(double degrees, double metering) {
		List<CylinderModel> models = cylinders(FuelSpec.DIESEL, false);
		for (CylinderModel model : models) {
			model.airMatch = 0;
			model.metering = metering;
		}
		return peak(engine(models, degrees, 1, 0, 0));
	}

	/** The table the author is shown: peak torque of a four by biome, against the same build in temperate air. */
	@Test
	void printsTheSpreadByBiome() {
		double[] biomes = { -0.7, 0, 0.25, 0.8, 1.2, 2 };
		String[] builds = { "gasoline", "gasoline turbo", "gasoline turbo, intercooler", "diesel", "gasoline turbo, precision injector" };
		StringBuilder table = new StringBuilder("BIOME AIR TABLE (peak torque against temperate)\n");
		for (int build = 0; build < builds.length; build++) {
			boolean spark = build != 3;
			FuelSpec fuel = spark ? FuelSpec.GASOLINE : FuelSpec.DIESEL;
			double boost = build == 1 || build == 2 || build == 4 ? 0.6 : 0;
			int coolers = build == 2 ? 1 : 0;
			boolean injector = build == 4;
			double base = peak(engine(cylinders(fuel, spark, injector), 20, 1, boost, coolers));
			for (double biome : biomes) {
				double degrees = BiomeAir.celsius(biome);
				double torque = peak(engine(cylinders(fuel, spark, injector), degrees, 1, boost, coolers));
				table.append(String.format(Locale.ROOT, "%s\tbiome %.2f\t%.0f C\t%+.1f%%%n", builds[build], biome, degrees,
					(torque / base - 1) * 100));
				assertTrue(Double.isFinite(torque) && torque > 0, builds[build] + " at biome " + biome);
			}
		}
		System.out.println(table);
	}
}
