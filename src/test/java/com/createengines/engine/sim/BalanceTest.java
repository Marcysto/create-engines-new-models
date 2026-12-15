package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Each of the finer balance settings moves the figure it names, and nothing at its default of 1. */
class BalanceTest {

	private static final double EPS = 1e-12;

	@AfterEach
	void restore() {
		Balance.reset();
		Tuning.reset();
	}

	/** {@code figure} at 2 is {@code times} what it is at 1, and the default comes back with {@link Balance#reset()}. */
	private static void scales(Consumer<Double> setting, DoubleSupplier figure, double times) {
		double stock = figure.getAsDouble();
		assertTrue(stock > 0, "there should be something to scale: " + stock);
		setting.accept(2.0);
		assertEquals(stock * times, figure.getAsDouble(), stock * 1e-9);
		Balance.reset();
		assertEquals(stock, figure.getAsDouble(), 0);
	}

	@Test
	void everySettingShipsAtOneAndResets() throws Exception {
		for (var field : Balance.class.getFields()) {
			assertEquals(1, field.getDouble(null), 0, field.getName());
			field.setDouble(null, 0.5);
		}
		Balance.reset();
		for (var field : Balance.class.getFields())
			assertEquals(1, field.getDouble(null), 0, field.getName() + " after reset");
	}

	@Test
	void eachPartWearsByItsOwnSetting() {
		scales(v -> Balance.pistonWear = v, () -> Wear.pistonWear(128, Thermal.NORMAL, 1, 1), 2);
		scales(v -> Balance.rodWear = v, () -> Wear.rodWear(128, Thermal.NORMAL, 1, 0.5, 1), 2);
		scales(v -> Balance.gasketWear = v, () -> Wear.gasketWear(Wear.Gasket.STOCK, 128, Thermal.NORMAL, 1, 1), 2);
		scales(v -> Balance.sealWear = v, () -> ApexSeals.wear(192, Thermal.NORMAL, 1, 1), 2);
		scales(v -> Balance.turboWear = v, () -> TurboWear.wear(0.5, Thermal.NORMAL, 1, 1), 2);
		scales(v -> Balance.plugWear = v, () -> PlugWear.wear(128, false, 0, 1), 2);
		scales(v -> Balance.knockWear = v, () -> Knock.pistonWear(0.2, 128, 1), 2);
		scales(v -> Balance.batteryWear = v, () -> BatteryWear.drawWear(BatteryTier.PLAIN, 10, 1, 0), 2);
	}

	@Test
	void oneSettingLeavesTheOtherPartsAlone() {
		double rod = Wear.rodWear(128, Thermal.NORMAL, 1, 0.5, 1);
		Balance.pistonWear = 0;
		assertEquals(0, Wear.pistonWear(128, Thermal.NORMAL, 1, 1), 0);
		assertEquals(rod, Wear.rodWear(128, Thermal.NORMAL, 1, 0.5, 1), 0);
	}

	@Test
	void failureChanceScalesForEveryKindOfPartAndZeroStopsFailures() {
		scales(v -> Balance.failureChance = v, () -> Wear.failureChance(0.8, 128, 1), 2);
		scales(v -> Balance.failureChance = v, () -> ApexSeals.failureChance(0.8, 192, 1), 2);
		scales(v -> Balance.failureChance = v, () -> TurboWear.failureChance(0.8, 0.5, 1), 2);
		Balance.failureChance = 0;
		assertEquals(0, Wear.failureChance(1, 512, 100), 0);
		assertEquals(0, ApexSeals.failureChance(1, 512, 100), 0);
		assertEquals(0, TurboWear.failureChance(1, 3, 100), 0);
	}

	@Test
	void seizingComesSoonerOrNever() {
		scales(v -> Balance.seizeRate = v, () -> Wear.dryTime(0, 0, 128, 1, false), 2);
		Balance.seizeRate = 0;
		assertEquals(0, Wear.dryTime(0, 0, 128, 1000, false), 0);
	}

	/** Condition lost by a full pan of engine oil over ten revolutions. */
	private static double aged() {
		Lubrication oil = new Lubrication(1);
		oil.age(10, 1);
		return 1 - oil.condition();
	}

	@Test
	void oilIsUsedAndGoesOffByItsSettings() {
		double[] drawn = {0};
		OilSupply supply = mb -> {
			drawn[0] += mb;
			return mb;
		};
		scales(v -> Balance.oilUse = v, () -> {
			drawn[0] = 0;
			new Lubrication(1).update(10, 0.05, 8, supply);
			return drawn[0];
		}, 2);
		scales(v -> Balance.oilAgeRate = v, BalanceTest::aged, 2);
		Balance.oilAgeRate = 0;
		assertEquals(0, aged(), EPS);
	}

	@Test
	void frictionFromColdAndDryScales() {
		scales(v -> Balance.dryFriction = v, () -> Lubrication.staticFactor(0.5) - 1, 2);
		scales(v -> Balance.dryFriction = v, () -> Lubrication.viscousFactor(0.5) - 1, 2);
		scales(v -> Balance.coldFriction = v, () -> new Thermal(0).drag() - 1, 2);
		Balance.dryFriction = 0;
		Balance.coldFriction = 0;
		assertEquals(1, Lubrication.staticFactor(0), 0);
		assertEquals(1, new Thermal(0).drag(), 0);
	}

	/** Fuel dilution an engine's oil picks up running far too rich. */
	private static double diluted() {
		CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		cylinder.fuelSupply = new EngineSimulationTest.Tank(1000);
		cylinder.metering = 2;
		EngineSimulation engine = new EngineSimulation(List.of(cylinder), 3, 0.02);
		double[] first = {0};
		for (int i = 0; i < 600 && first[0] == 0; i++) {
			engine.tickDriven(EngineSimulation.rpmToOmega(64), 1);
			first[0] = engine.lubrication()
				.dilution();
		}
		return first[0];
	}

	@Test
	void richRunningThinsTheOilByItsSetting() {
		scales(v -> Balance.oilDilutionRate = v, BalanceTest::diluted, 2);
	}

	private static CoolantSupply water(double[] drawn) {
		return new CoolantSupply() {
			@Override
			public double draw(double mb) {
				drawn[0] += mb;
				return mb;
			}

			@Override
			public double quality() {
				return 1;
			}
		};
	}

	@Test
	void coolantUseAndRadiatorStrengthScale() {
		double[] drawn = {0};
		scales(v -> Balance.coolantUse = v, () -> {
			drawn[0] = 0;
			new Thermal(1).update(0, 1, 0.05, water(drawn));
			return drawn[0];
		}, 2);
		scales(v -> Balance.coolantUse = v, () -> Radiator.boiled(Wear.CRITICAL, 100, 1, 1), 2);
		scales(v -> Balance.radiatorStrength = v, () -> Radiator.shed(1, 1, 1), 2);
	}

	@Test
	void aSootTrapGathersByItsYield() {
		scales(v -> Balance.sootYield = v, () -> {
			SootCollector trap = new SootCollector();
			trap.add(SootCollector.MB_PER_SOOT / 4);
			return trap.progress();
		}, 2);
		Balance.sootYield = 0;
		SootCollector trap = new SootCollector();
		assertEquals(0, trap.add(SootCollector.MB_PER_SOOT * 5));
	}

	@Test
	void aPlugFoulsByItsRate() {
		scales(v -> Balance.sparkFoulingRate = v, () -> {
			CycleStats rich = new CycleStats();
			rich.result = CycleResult.FIRED;
			rich.fuelInjected = 1;
			rich.fuelBurned = 0.5;
			Soiling soiling = new Soiling();
			soiling.endCycle(rich, true, null);
			return soiling.fouling();
		}, 2);
	}

	@Test
	void roughnessCostsAsMuchAsItsSettingSays() {
		scales(v -> Balance.roughnessPenalty = v, () -> Roughness.loss(0.2), 2);
		Balance.roughnessPenalty = 0;
		assertEquals(0, Roughness.loss(10), 0);
		Balance.roughnessPenalty = 2;
		assertTrue(Roughness.smoothness(10) >= 0, "the worst setting still leaves a rating of zero or more");
	}

	private static Turbocharger turbo() {
		CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		Turbocharger turbo = new Turbocharger(List.of(cylinder), List.of(cylinder), 1);
		turbo.limit = 1.5;
		turbo.energy = 5;
		return turbo;
	}

	@Test
	void turboResponseMakesALighterWheel() {
		// The same energy in a wheel of half the weight is a faster wheel: boost goes with spool squared
		scales(v -> Balance.turboResponse = v, () -> turbo().boost(), 2);
	}

	@Test
	void backPressureAndAntiLagFuelScale() {
		scales(v -> Balance.turboBackPressure = v, () -> turbo().backPressure() - 1, 2);
		scales(v -> Balance.antiLagFuel = v, () -> {
			Turbocharger turbo = turbo();
			turbo.antiLag = 1;
			turbo.offThrottle = true;
			EngineSimulationTest.Tank tank = new EngineSimulationTest.Tank(1000);
			turbo.antiLagFuel = tank;
			turbo.tick(0.05);
			return tank.used;
		}, 2);
	}

	@Test
	void anIntercoolerTakesAsMuchHeatAsItsSettingSays() {
		CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		double[] expected = {0, 1 - Intercooler.EFFECTIVENESS * 1.5, 1};
		double[] settings = {1.5, 1.5, 0};
		for (int i = 1; i < settings.length; i++) {
			Balance.intercooling = settings[i];
			cylinder.intakeTemperature = 1.5;
			new Intercooler(List.of(cylinder)).cool();
			assertEquals(1 + 0.5 * expected[i], cylinder.intakeTemperature, EPS, "at " + settings[i]);
		}
	}

	@Test
	void batteriesFollowTheirSettings() {
		scales(v -> Balance.sparkCost = v, () -> BatteryChemistry.sparkCost(0.5, true), 2);
		scales(v -> Balance.sparkCost = v, () -> BatteryChemistry.sparkCost(0.5, false), 2);
		scales(v -> Balance.crankingDrawRate = v, () -> BatteryChemistry.crankDraw(0, 1), 2);
		scales(v -> Balance.batteryColdLoss = v, () -> 100 - BatteryChemistry.deliverableLimit(100, 0.5, true, 0.4), 2);
		Balance.batteryColdLoss = 0;
		assertEquals(100, BatteryChemistry.deliverableLimit(100, 1, true), 0);
		Balance.batteryColdLoss = 2;
		assertEquals(0, BatteryChemistry.deliverableLimit(100, 1, true, 0.9), 0);
	}

	@Test
	void aColumnRefinesAtItsSpeed() {
		scales(v -> Balance.refiningSpeed = v, () -> RefiningColumn.ratePerTick(2, 4), 2);
	}

	@Test
	void nitrousFollowsItsSettings() {
		scales(v -> Balance.nitrousUse = v, Nitrous::drawPerFiring, 2);
		// The gain is a share of the intake pressure, so the extra charge doubles with the setting
		scales(v -> Balance.nitrousGain = v, () -> nitrousCharge() - 1, 2);
		Balance.nitrousGain = 0;
		assertEquals(1, nitrousCharge(), EPS, "at 0 the gas adds nothing");
		Balance.nitrousUse = 0;
		assertEquals(0, Nitrous.drawPerFiring(), 0, "at 0 the liquid is not used");
	}

	/** The intake pressure of an idle cylinder (1) after a switched-on gas with liquid has acted on it. */
	private static double nitrousCharge() {
		CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		cylinder.intakePressure = 1;
		Nitrous gas = new Nitrous(List.of(cylinder), Nitrous.Feed.UNLIMITED);
		gas.tick(0.05, new java.util.HashSet<>());
		gas.apply();
		return cylinder.intakePressure;
	}
}
