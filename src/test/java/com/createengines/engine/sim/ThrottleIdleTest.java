package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

/** A throttle's linkage never leaves a plug-lit cylinder too lean to light, which stalled a slow throttled engine. */
class ThrottleIdleTest {

	/** The shipped idle stop of a Throttle Body with no signal. */
	private static final double IDLE = 0.2;

	private static final Consumer<CylinderModel> PLAIN = model -> {
	};

	private static EngineSimulation four(FuelSpec fuel, double opening, Consumer<CylinderModel> fit) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180;
			CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(fuel);
			model.ignition = fuel.needsSpark() ? IgnitionSource.UNLIMITED : IgnitionSource.NONE;
			model.intakeFactor = opening;
			model.fuelTrim = Throttle.fuelTrim(opening);
			fit.accept(model);
			models.add(model);
		}
		EngineSimulation engine = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		return engine;
	}

	/** The first cylinder's figures with the engine held at {@code rpm}. */
	private static CycleStats at(double rpm, FuelSpec fuel, double opening, Consumer<CylinderModel> fit) {
		EngineSimulation engine = four(fuel, opening, fit);
		for (int tick = 0; tick < 400; tick++)
			engine.tickDriven(EngineSimulation.rpmToOmega(rpm), 1);
		return engine.cylinders()
			.get(0)
			.lastCycle();
	}

	@Test
	void aThrottledSparkEngineStartedSlowlyKeepsRunning() {
		double max = EngineSimulation.rpmToOmega(256);
		for (FuelSpec fuel : new FuelSpec[] {FuelSpec.GASOLINE, FuelSpec.ETHANOL}) {
			EngineSimulation engine = four(fuel, IDLE, PLAIN);
			for (int tick = 0; tick < 200; tick++)
				engine.tickCranked(0, max, EngineSimulation.rpmToOmega(32), 1);
			for (int tick = 0; tick < 1200; tick++)
				engine.tickFree(0, max);
			assertFalse(engine.isStopped(), "stopped on " + fuel);
			assertTrue(engine.rpm() > 60, "only " + engine.rpm() + " RPM on " + fuel);
		}
	}

	@Test
	void aSlowThrottledShotIsJustRichEnoughToLight() {
		CycleStats cycle = at(32, FuelSpec.GASOLINE, IDLE, PLAIN);
		assertTrue(cycle.result.fired(), "result " + cycle.result);
		assertTrue(cycle.equivalence >= 0.5 && cycle.equivalence < 0.52, "mixture " + cycle.equivalence);
	}

	@Test
	void aCoiledSparkIsGivenOnlyAsMuchAsItNeeds() {
		CycleStats coiled = at(32, FuelSpec.GASOLINE, 0.1, model -> model.coil = IgnitionCoil.UNLIMITED);
		assertTrue(coiled.result.fired(), "result " + coiled.result);
		assertEquals(0.5 * IgnitionCoil.LEAN * 1.01, coiled.equivalence, 0.002);
	}

	@Test
	void aCoilWithNoChargeIsGivenAsMuchAsAPlainPlug() {
		CycleStats dry = at(32, FuelSpec.GASOLINE, 0.1, model -> model.coil = new IgnitionCoil() {
			@Override
			public boolean installed() {
				return true;
			}

			@Override
			public boolean powered() {
				return false;
			}

			@Override
			public boolean fire() {
				return false;
			}
		});
		assertTrue(dry.result.fired(), "result " + dry.result);
		assertEquals(0.5 * 1.01, dry.equivalence, 0.002);
	}

	/** Metering turned too far down is the player's to fix: the linkage gives back no more than it took. */
	@Test
	void aShotTooLeanWithNoThrottleStaysTooLean() {
		Consumer<CylinderModel> starved = model -> model.metering = 0.3;
		CycleStats open = at(32, FuelSpec.GASOLINE, 1, starved);
		CycleStats throttled = at(32, FuelSpec.GASOLINE, IDLE, starved);
		assertFalse(open.result.fired());
		assertFalse(throttled.result.fired());
		assertEquals(open.fuelInjected * Throttle.fuelTrim(IDLE), throttled.fuelInjected, 1e-12);
	}

	@Test
	void aCompressionEngineAndAMafSensorTakeTheShotTheyDid() {
		CycleStats diesel = at(32, FuelSpec.DIESEL, IDLE, PLAIN);
		CycleStats open = at(32, FuelSpec.DIESEL, 1, PLAIN);
		assertEquals(open.fuelInjected * Throttle.fuelTrim(IDLE), diesel.fuelInjected, 1e-12);
		CycleStats maf = at(32, FuelSpec.GASOLINE, IDLE, model -> model.airMatch = 0.4);
		assertEquals(0.4, maf.equivalence, 1e-3);
	}

	@Test
	void onlyAShotTooLeanBehindAPartClosedThrottleChanges() {
		// No throttle, and a shut one
		assertEquals(0.5, Throttle.keptLightable(0.5, 1, 0.8), 0);
		assertEquals(0.5, Throttle.keptLightable(0.5, 0, 0.8), 0);
		// Lights as it is, however close to the limit
		assertEquals(0.5, Throttle.keptLightable(0.5, 0.5, 0.4), 0);
		assertEquals(0.5, Throttle.keptLightable(0.5, 0.5, 0.5), 0);
		// Too lean for the throttle's sake only
		assertEquals(0.808, Throttle.keptLightable(0.5, 0.5, 0.8), 1e-12);
		// Too lean even with the whole shot
		assertEquals(0.5, Throttle.keptLightable(0.5, 0.5, 2), 0);
		// The whole shot would reach the limit but not the margin over it
		assertEquals(0.5, Throttle.keptLightable(0.5, 0.5, 1), 0);
		// The whole shot is exactly what it is raised to
		assertEquals(1.01, Throttle.keptLightable(0.505, 0.5, 1), 0);
	}
}
