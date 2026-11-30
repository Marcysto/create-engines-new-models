package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** {@code crankshaft.revResponse}: how quickly a crank speeds up and slows down. */
class RevResponseTest {

	private static final double MAX_OMEGA = EngineSimulation.rpmToOmega(256);

	@AfterEach
	void restore() {
		Tuning.reset();
	}

	private static EngineSimulation engine(double inertia) {
		CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		cylinder.fuelSupply = new EngineSimulationTest.Tank(1000);
		return new EngineSimulation(List.of(cylinder), inertia, 0.02);
	}

	/** Speed after coasting down for half a second from 200 RPM against a load, with no cylinders. */
	private static double coasted(double inertia, double response) {
		Tuning.revResponse = response;
		EngineSimulation engine = new EngineSimulation(List.of(), inertia, 0);
		engine.restore(0, EngineSimulation.rpmToOmega(200), 1);
		for (int i = 0; i < 10; i++)
			engine.tickFree(10, MAX_OMEGA);
		return engine.rpm();
	}

	@Test
	void shipsAtOne() {
		assertEquals(1, Tuning.revResponse, 0);
		Tuning.revResponse = 3;
		Tuning.reset();
		assertEquals(1, Tuning.revResponse, 0);
	}

	@Test
	void atTwoACrankSlowsAsOneOfHalfTheMass() {
		double heavy = coasted(4, 1);
		double quick = coasted(4, 2);
		assertTrue(quick < heavy - 1, quick + " should have slowed further than " + heavy);
		assertEquals(coasted(2, 1), quick, 1e-9);
		assertTrue(coasted(4, 0.5) > heavy + 1, "below 1 it is lazier");
	}

	@Test
	void theMassItReportsDoesNotChange() {
		double mass = engine(2).inertia();
		Tuning.revResponse = 4;
		EngineSimulation quick = engine(2);
		quick.tickCranked(0, MAX_OMEGA, EngineSimulation.rpmToOmega(32), 1);
		assertEquals(mass, quick.inertia(), 0);
	}

	/** Seconds of free running, after the same cranking, until the engine first passes {@code rpm}. */
	private static double secondsToReach(double rpm, double response) {
		Tuning.revResponse = response;
		EngineSimulation engine = engine(3);
		for (int i = 0; i < 200; i++)
			engine.tickCranked(0, MAX_OMEGA, EngineSimulation.rpmToOmega(32), 1);
		for (int i = 1; i <= 2000; i++) {
			engine.tickFree(0, MAX_OMEGA);
			if (engine.rpm() >= rpm)
				return i * EngineSimulation.TICK;
		}
		return Double.POSITIVE_INFINITY;
	}

	@Test
	void aRunningEngineRevsUpSooner() {
		double stock = secondsToReach(100, 1);
		double quick = secondsToReach(100, 2);
		assertTrue(stock < Double.POSITIVE_INFINITY, "the stock engine should get there");
		assertTrue(quick < stock * 0.75, "at 2 it took " + quick + " s against " + stock + " s");
	}

	@Test
	void theRippleAReadingPredictsGrowsWithIt() {
		EngineSimulation engine = engine(3);
		engine.trackSwing();
		for (int i = 0; i < 100; i++)
			engine.tickDriven(EngineSimulation.rpmToOmega(64), 1);
		double stock = engine.predictedRipple();
		assertTrue(stock > 0);
		Tuning.revResponse = 2;
		assertEquals(stock * 2, engine.predictedRipple(), stock * 1e-9);
	}
}
