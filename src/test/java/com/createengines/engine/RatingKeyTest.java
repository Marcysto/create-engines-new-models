package com.createengines.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import com.createengines.engine.sim.CamProfile;
import com.createengines.engine.sim.Camshaft;
import com.createengines.engine.sim.CylinderModel;
import com.createengines.engine.sim.CylinderSpec;
import com.createengines.engine.sim.EngineSimulation;
import com.createengines.engine.sim.FuelSpec;
import com.createengines.engine.sim.FuelSupply;
import com.createengines.engine.sim.IgnitionSource;
import com.createengines.engine.sim.Intercooler;
import com.createengines.engine.sim.Supercharger;
import com.createengines.engine.sim.Thermal;
import com.createengines.engine.sim.Turbocharger;
import com.createengines.engine.sim.Wear;

/** Everything that changes what an engine can deliver changes its rating key, so its rating is measured again. */
class RatingKeyTest {

	private static final class Engine {
		final CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		final EngineSimulation sim = new EngineSimulation(List.of(cylinder), 1, 0.1);
		final Turbocharger turbo = new Turbocharger(List.of(cylinder), List.of(cylinder), 1);
		final Supercharger blower = new Supercharger(List.of(cylinder));

		Engine() {
			sim.addTurbo(turbo);
			sim.addSupercharger(blower);
		}

		List<Object> key() {
			List<Object> key = new ArrayList<>();
			RatingKey.add(key, sim);
			return key;
		}

		List<Object> buildKey() {
			List<Object> key = new ArrayList<>();
			RatingKey.addBuild(key, sim);
			return key;
		}
	}

	@Test
	void theBuildKeyIgnoresWearHeatOilAndAir() {
		Engine engine = new Engine();
		engine.cylinder.wear = Wear.withRod(Wear.of(0, Wear.Gasket.RUBBER, 0, true), Wear.Rod.LIGHT);
		List<Object> before = engine.buildKey();
		engine.cylinder.wear = Wear.warped(Wear.withPlug(Wear.withRod(Wear.of(0.8, Wear.Gasket.RUBBER, 0.9, true), Wear.Rod.LIGHT), 0.6));
		engine.sim.thermal()
			.setTemperature(Thermal.HOT);
		engine.sim.setAmbientDensity(0.6);
		engine.sim.lubrication()
			.setCondition(0.2);
		engine.turbo.output = 0.3;
		assertEquals(before, engine.buildKey(), "the engine as new is the same engine");
	}

	@Test
	void theBuildKeyCountsPartsAndFuel() {
		Engine engine = new Engine();
		List<Object> before = engine.buildKey();
		engine.cylinder.wear = Wear.fitted(Wear.Gasket.COPPER);
		assertNotEquals(before, engine.buildKey(), "a gasket fitted");
		engine.cylinder.wear = Wear.withRod(Wear.NONE, Wear.Rod.HEAVY);
		assertNotEquals(before, engine.buildKey(), "a heavy rod");
		engine.cylinder.wear = Wear.NONE;
		engine.cylinder.fuelSupply = supplying(FuelSpec.GASOLINE);
		assertNotEquals(before, engine.buildKey(), "a fuel");
	}

	private static FuelSupply supplying(FuelSpec fuel) {
		return new FuelSupply() {
			@Override
			public double draw(double mb) {
				return mb;
			}

			@Override
			public FuelSpec fuel() {
				return fuel;
			}
		};
	}

	private static void counts(String what, Consumer<Engine> change) {
		Engine engine = new Engine();
		List<Object> before = engine.key();
		change.accept(engine);
		assertNotEquals(before, engine.key(), what + " changes what the engine can deliver");
	}

	@Test
	void anEngineLeftAloneKeepsItsKey() {
		Engine engine = new Engine();
		assertEquals(engine.key(), engine.key());
	}

	@Test
	void aDriftSmallerThanAStepKeepsIt() {
		Engine engine = new Engine();
		List<Object> before = engine.key();
		engine.sim.setAmbientDensity(0.99);
		engine.sim.setAirTemperature(1.01);
		engine.cylinder.metering = 1.01;
		assertEquals(before, engine.key());
	}

	@Test
	void theAirWhereTheEngineIsCounts() {
		counts("thinner air", e -> e.sim.setAmbientDensity(0.7));
		counts("warmer air", e -> e.sim.setAirTemperature(1.2));
	}

	@Test
	void theBlockAndItsOilCount() {
		counts("an overheating block", e -> e.sim.thermal()
			.setTemperature(Thermal.CRITICAL));
		counts("a cold block", e -> e.sim.thermal()
			.setTemperature(0));
		counts("a cool block", e -> e.sim.thermal()
			.setTemperature(Thermal.COOL_FULL));
		counts("a dry engine", e -> e.sim.lubrication()
			.setFilm(0));
		counts("spent oil", e -> e.sim.lubrication()
			.setCondition(0));
	}

	@Test
	void whatACylinderIsFedAndBreathesCounts() {
		counts("a fuel", e -> e.cylinder.fuelSupply = supplying(FuelSpec.GASOLINE));
		counts("a pilot fuel", e -> e.cylinder.pilotSupply = supplying(FuelSpec.DIESEL));
		counts("the metering", e -> e.cylinder.metering = 1.5);
		counts("a throttle", e -> e.cylinder.intakeFactor = 0.5);
		counts("the throttle's linkage", e -> e.cylinder.fuelTrim = 0.5);
		counts("a MAF sensor", e -> e.cylinder.airMatch = 1);
		counts("a spark", e -> e.cylinder.ignition = IgnitionSource.UNLIMITED);
	}

	@Test
	void wornPartsCount() {
		counts("a worn piston and gasket", e -> e.cylinder.wear = Wear.of(1, Wear.Gasket.STOCK, 1));
		counts("a piston that only drags", e -> e.cylinder.wear = new Wear.State() {
			@Override
			public double seal() {
				return 1;
			}

			@Override
			public double drag() {
				return 1.5;
			}
		});
		counts("a worn plug", e -> e.cylinder.wear = Wear.withPlug(Wear.NONE, 1));
	}

	@Test
	void forcedInductionCounts() {
		counts("a turbo's limit", e -> e.turbo.limit = 1.2);
		counts("a worn turbo", e -> e.turbo.output = 0.5);
		counts("a blower's limit", e -> e.blower.limit = 1.2);
		counts("a blower's gearing", e -> e.blower.driveRatio = 2);
		counts("a variable drive", e -> e.blower.variableDrive = true);
		counts("an intercooler", e -> e.sim.addIntercooler(new Intercooler(List.of(e.cylinder))));
	}

	@Test
	void theWayItTurnsCounts() {
		counts("turning the other way", e -> e.sim.setDirection(-1));
	}
}
