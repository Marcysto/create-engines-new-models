package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * An engine loaded from disk has its speed back but not the gas in its cylinders. A throttled idle is slow enough to stop
 * before they have breathed and fired again, unless the crank is carried through those first cycles.
 */
class ResumeTest {

	private static final double MAX_OMEGA = EngineSimulation.rpmToOmega(256);

	/** A V8 on plant oil, with no flywheel, behind a throttle body held at {@code opening}. */
	private static EngineSimulation v8(double opening) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			double fire = i * 90;
			CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.UNLIMITED;
			model.intakeFactor = opening;
			model.fuelTrim = Throttle.fuelTrim(opening);
			models.add(model);
		}
		return new EngineSimulation(models, 4 * 0.35 + 5 * 0.15, 9 * 0.01);
	}

	private static void restore(EngineSimulation sim, double angle, double omega) {
		sim.restore(angle, omega, 1);
		for (CylinderModel model : sim.cylinders())
			model.resetGas(model.pistonAngle(sim.angle(), sim.rotaryAngle(), sim.direction()));
	}

	private static void run(EngineSimulation sim, int seconds) {
		for (int t = 0; t < seconds * 20; t++)
			sim.tickFree(0, MAX_OMEGA);
	}

	/** The engine idling at {@code opening}, after long enough to have settled. */
	private static EngineSimulation idling(double opening) {
		EngineSimulation sim = v8(opening);
		restore(sim, 0, EngineSimulation.rpmToOmega(80));
		run(sim, 600);
		assertTrue(sim.rpm() > 10, "it should idle before it is saved: " + sim.rpm());
		return sim;
	}

	@Test
	void aThrottledIdleKeepsRunningAfterALoad() {
		EngineSimulation before = idling(0.1);

		EngineSimulation bare = v8(0.1);
		restore(bare, before.angle(), before.omega());
		run(bare, 60);
		assertTrue(bare.isStopped(), "without being carried it stops, which is what this guards against: " + bare.rpm());

		EngineSimulation loaded = v8(0.1);
		restore(loaded, before.angle(), before.omega());
		loaded.carryThrough();
		run(loaded, 60);
		assertEquals(before.rpm(), loaded.rpm(), before.rpm() * 0.1);
	}

	@Test
	void theCarryEndsAfterAFewCycles() {
		EngineSimulation sim = v8(0.1);
		for (CylinderModel model : sim.cylinders())
			model.fuelSupply = FuelSupply.NONE;
		restore(sim, 0, EngineSimulation.rpmToOmega(40));
		sim.carryThrough();
		assertTrue(sim.isCarrying());
		sim.tickFree(0, MAX_OMEGA);
		assertEquals(40, sim.rpm(), 1e-6);
		run(sim, 60);
		assertFalse(sim.isCarrying());
		assertTrue(sim.isStopped(), "with no fuel nothing keeps it turning: " + sim.rpm());
	}

	/** At the speed that counts as stopped there is nothing to carry. */
	@Test
	void aCrankAtTheStallSpeedIsNotCarried() {
		EngineSimulation sim = v8(0.1);
		restore(sim, 0, EngineSimulation.rpmToOmega(2));
		sim.carryThrough();
		assertFalse(sim.isCarrying());
	}

	@Test
	void restoringAgainDropsTheCarry() {
		EngineSimulation sim = v8(0.1);
		for (CylinderModel model : sim.cylinders())
			model.fuelSupply = FuelSupply.NONE;
		restore(sim, 0, EngineSimulation.rpmToOmega(80));
		sim.carryThrough();
		restore(sim, 0, EngineSimulation.rpmToOmega(40));
		assertFalse(sim.isCarrying());
		sim.tickFree(0, MAX_OMEGA);
		assertTrue(sim.rpm() < 45, "still held at the speed it was carried at before: " + sim.rpm());
	}

	@Test
	void aStoppedCrankIsNotCarried() {
		EngineSimulation sim = v8(0.1);
		restore(sim, 0, 0);
		sim.carryThrough();
		assertFalse(sim.isCarrying());
		run(sim, 1);
		assertTrue(sim.isStopped());
	}
}
