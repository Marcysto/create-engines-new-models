package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The quicker mean's window on whole engines: an even four answers within a quarter cycle, one with a dead cylinder keeps the cycle. */
class SlidingWindowEngineTest {

	private static final double MAX_OMEGA = EngineSimulation.rpmToOmega(256);
	private static final double LOAD = 1;

	/** An inline four firing every 180 degrees; {@code dead} cylinders get no fuel. */
	private static EngineSimulation four(int dead) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180d;
			CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = i < dead ? new EngineSimulationTest.Tank(0, FuelSpec.DIESEL) : MixtureTest.unlimited(FuelSpec.DIESEL);
			model.airMatch = 1;
			model.metering = 1.5;
			model.ignition = IgnitionSource.NONE;
			models.add(model);
		}
		EngineSimulation engine = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		engine.restore(0, EngineSimulation.rpmToOmega(50), 1);
		for (int i = 0; i < 3000; i++)
			engine.tickFree(LOAD, MAX_OMEGA);
		return engine;
	}

	private static int window(EngineSimulation engine) {
		try {
			java.lang.reflect.Field field = EngineSimulation.class.getDeclaredField("slidingSpeed");
			field.setAccessible(true);
			return ((SlidingSpeed) field.get(engine)).window();
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	@Test
	void anEvenFourIsAveragedOverAQuarterCycleOrLessAndStaysLevel() {
		EngineSimulation engine = four(0);
		// A quarter cycle cancels its ripple; with the flywheel smoothing it, a shorter window can hold as level
		assertTrue(window(engine) <= 18, window(engine) + " slices at " + engine.rpm() + " RPM");
		double least = Double.MAX_VALUE, most = 0, slowest = Double.MAX_VALUE, fastest = 0;
		for (int i = 0; i < 400; i++) {
			engine.tickFree(LOAD, MAX_OMEGA);
			least = Math.min(least, engine.slidingRpm());
			most = Math.max(most, engine.slidingRpm());
			slowest = Math.min(slowest, engine.rpm());
			fastest = Math.max(fastest, engine.rpm());
		}
		assertTrue(most - least <= most * 0.005, "the quicker mean holds level: " + least + " to " + most
			+ ", the crank " + slowest + " to " + fastest);
		assertEquals(engine.meanRpm(), engine.slidingRpm(), engine.meanRpm() * 0.01);
	}

	@Test
	void aDeadCylinderKeepsTheWholeCycle() {
		EngineSimulation engine = four(1);
		assertTrue(engine.rpm() > 10, "three cylinders still run it: " + engine.rpm());
		assertEquals(72, window(engine));
		double least = Double.MAX_VALUE, most = 0;
		for (int i = 0; i < 400; i++) {
			engine.tickFree(LOAD, MAX_OMEGA);
			least = Math.min(least, engine.slidingRpm());
			most = Math.max(most, engine.slidingRpm());
		}
		assertTrue(most - least <= most * 0.005, "still level: " + least + " to " + most);
	}

	@Test
	void anEvenFourShowsALoadDropWithinAQuarterCycleOfTheCrank() {
		EngineSimulation engine = four(0);
		double before = engine.slidingRpm();
		int crank = -1, shown = -1;
		for (int i = 1; i <= 400 && shown < 0; i++) {
			engine.tickFree(0, MAX_OMEGA);
			if (crank < 0 && engine.rpm() >= before * 1.03)
				crank = i;
			if (shown < 0 && engine.slidingRpm() >= before * 1.03)
				shown = i;
		}
		// A quarter cycle at the speed it started from, in ticks, and one more for the slice under way
		int quarter = (int) Math.ceil(SimMath.CYCLE / 4 / (before * 6 * EngineSimulation.TICK)) + 1;
		System.out.println("[slidingwindow] " + before + " RPM: crank " + crank + " ticks, shown " + shown + ", quarter " + quarter);
		assertTrue(crank > 0 && shown > 0 && shown <= crank + quarter,
			"crank 3% up after " + crank + " ticks, shown after " + shown + ", a quarter cycle is " + quarter);
	}
}
