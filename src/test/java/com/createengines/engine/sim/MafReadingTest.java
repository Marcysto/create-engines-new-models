package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * A throttle's linkage moves the metered shot at once, but the air already in a cylinder was drawn through the valve as
 * it was. A MAF sensor's reading compares the two as they were when the breath was taken.
 */
class MafReadingTest {

	private static final double CLOSED = 0.2;
	/** The share of the shot goggles start naming. */
	private static final double SLACK = 0.02;

	private static EngineSimulation four(double opening) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180;
			CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.ignition = IgnitionSource.UNLIMITED;
			model.airMatch = 1;
			models.add(model);
		}
		EngineSimulation engine = new EngineSimulation(models, 2.4, 0.09);
		for (CylinderModel model : models)
			model.resetGas(0);
		set(engine, opening);
		return engine;
	}

	private static void set(EngineSimulation engine, double opening) {
		for (CylinderModel model : engine.cylinders()) {
			model.intakeFactor = opening;
			model.fuelTrim = Throttle.fuelTrim(opening);
		}
	}

	/** Cut less added, the signed reading, before the pedal moves and of each cycle the first cylinder finishes after. */
	private static List<Double> readings(double from, double to, double rpm, int settleTicks) {
		EngineSimulation engine = four(from);
		double omega = EngineSimulation.rpmToOmega(rpm);
		for (int tick = 0; tick < settleTicks; tick++)
			engine.tickDriven(omega, 1);
		CycleStats last = engine.cylinders()
			.get(0)
			.lastCycle();
		List<Double> seen = new ArrayList<>();
		seen.add(last.mafCut - last.mafAdded);
		set(engine, to);
		double previous = last.freshAirAtInjection;
		for (int tick = 0; tick < 200; tick++) {
			engine.tickDriven(omega, 1);
			if (last.freshAirAtInjection != previous) {
				previous = last.freshAirAtInjection;
				seen.add(last.mafCut - last.mafAdded);
			}
		}
		return seen;
	}

	/**
	 * Every moment of the cycle the pedal can move at, at speeds where the throttle matters. Opening it never reads as
	 * more cutting than before or after, and closing it never as more adding.
	 */
	@Test
	void aMovedPedalNeverReadsAsTheShotMovingTheWrongWay() {
		for (double rpm : new double[] {32, 64, 128, 256})
			for (int settle = 400; settle < 440; settle++) {
				List<Double> opening = readings(CLOSED, 1, rpm, settle);
				double mostCut = Math.max(0, Math.max(opening.get(0), opening.get(opening.size() - 1)));
				for (double reading : opening)
					assertTrue(reading <= mostCut + SLACK, "opening at " + rpm + " RPM, tick " + settle + ": " + opening);
				List<Double> closing = readings(1, CLOSED, rpm, settle);
				double mostAdded = Math.min(0, Math.min(closing.get(0), closing.get(closing.size() - 1)));
				for (double reading : closing)
					assertTrue(reading >= mostAdded - SLACK, "closing at " + rpm + " RPM, tick " + settle + ": " + closing);
			}
	}
}
