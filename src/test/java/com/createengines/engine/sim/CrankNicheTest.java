package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

/**
 * Each crank throw is the best at something: whole engines of one throw type are rated as the game rates them (torque curve,
 * roughness and flex) and revved. The figures are printed, so a retune shows what it moved.
 */
class CrankNicheTest {

	/** The default inertia of a standard throw and a journal, and of two Create Flywheels (no config on this classpath). */
	private static final double THROW = 0.2;
	private static final double JOURNAL = 0.15;
	private static final double FLYWHEELS = 5;

	/** An inline of {@code count} cylinders on one line, one throw each, with {@code flywheel} inertia on the shaft. */
	private static EngineSimulation build(int count, CrankType type, double flywheel) {
		List<CylinderModel> list = new ArrayList<>();
		Camshaft cam = new Camshaft();
		for (int i = 0; i < count; i++) {
			double fire = 720.0 * i / count;
			double tdc = fire % 360;
			int revolution = fire >= 360 ? 1 : 0;
			CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, tdc, cam, tdc / 2 + 180 * revolution);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.DIESEL);
			model.throwFriction = type.friction;
			list.add(model);
		}
		for (CylinderModel model : list)
			model.resetGas(model.pistonAngle(0, 1));
		return new EngineSimulation(list, 2 * JOURNAL + count * THROW * type.inertia + flywheel, 0.01 * (2 + count));
	}

	/** The torque the engine is rated for on a network turning at {@code rpm}. */
	private static double rating(int count, CrankType type, double flywheel, double rpm) {
		Dynamometer.Measurement measurement = new Dynamometer.Measurement(build(count, type, flywheel), rpm);
		while (!measurement.advance()) {
		}
		double flex = Torsion.loss(new int[] {count}, new double[] {count * type.flex});
		return Dynamometer.ratedTorque(measurement.curve(), measurement.ripples(), rpm) * Torsion.stiffness(flex);
	}

	/** Ticks an unloaded engine takes from 48 to 128 RPM. */
	private static int ticksToRev(int count, CrankType type) {
		EngineSimulation sim = build(count, type, 0);
		sim.restore(0, EngineSimulation.rpmToOmega(48), 1);
		for (int i = 1; i <= 3000; i++) {
			sim.tickFree(0, EngineSimulation.rpmToOmega(256));
			if (sim.rpm() >= 128)
				return i;
		}
		throw new AssertionError("never reached 128 RPM, at " + sim.rpm());
	}

	private static void best(CrankType winner, int count, double flywheel, double rpm) {
		double won = rating(count, winner, flywheel, rpm);
		for (CrankType other : CrankType.values())
			if (other != winner) {
				double lost = rating(count, other, flywheel, rpm);
				assertTrue(won > lost * 1.005, winner + " should beat " + other + " on " + count + ": " + won + " against " + lost);
			}
	}

	@Test
	void aLightweightThrowRevsSoonestAndAHeavyOneLast() {
		for (int count : new int[] {1, 4, 8}) {
			int standard = ticksToRev(count, CrankType.STANDARD);
			assertTrue(ticksToRev(count, CrankType.LIGHT) < standard * 0.95);
			assertTrue(ticksToRev(count, CrankType.HEAVY) > standard * 1.1);
		}
	}

	@Test
	void lightweightIsBestOnAShortSmoothEngine() {
		for (int count : new int[] {1, 2, 4, 5})
			best(CrankType.LIGHT, count, FLYWHEELS, 256);
	}

	@Test
	void heavyDutyIsBestOnARoughOneAndALongOne() {
		best(CrankType.HEAVY, 1, 0, 64);
		best(CrankType.HEAVY, 2, 0, 64);
		best(CrankType.HEAVY, 12, 0, 256);
	}

	@Test
	void theStandardThrowIsBestInTheMiddle() {
		best(CrankType.STANDARD, 6, 0, 256);
		best(CrankType.STANDARD, 8, 0, 256);
	}

	@Test
	void aCylinderAlwaysKeepsSomeFriction() {
		for (CrankType type : CrankType.values())
			assertTrue(CylinderSpec.CRUDE.frictionStatic() * CylinderSpec.PRECISION_PISTON_STATIC + type.friction > 0);
	}

	@Test
	void theThrowsFrictionIsReadTheSameEverywhereAndKeptByACopy() {
		CylinderModel plain = build(1, CrankType.STANDARD, 0).cylinders().get(0);
		CylinderModel heavy = build(1, CrankType.HEAVY, 0).cylinders().get(0);
		assertEquals(CylinderSpec.CRUDE.frictionStatic(), plain.frictionStatic());
		assertEquals(plain.frictionStatic() + CrankType.HEAVY.friction, heavy.frictionStatic(), 1e-12);
		// Dry as well as oiled: the throw's share is bearing friction, so a lost film raises it like the rest
		assertTrue(Lubrication.staticFactor(0) > Lubrication.staticFactor(1));
		for (double film : new double[] {0, 0.5, 1})
			assertEquals(plain.frictionAt(10, film) + CrankType.HEAVY.friction * Lubrication.staticFactor(film),
				heavy.frictionAt(10, film), 1e-12);
		assertEquals(heavy.throwFriction, heavy.copyOnto(new Camshaft()).throwFriction);
	}

	@Test
	void printTheTable() throws java.io.IOException {
		StringBuilder table = new StringBuilder("Rating against the standard throw (crude diesel inline), and ticks from 48 to 128 RPM\n");
		for (double rpm : new double[] {64, 256}) for (double flywheel : new double[] {0, FLYWHEELS})
			for (int count : new int[] {1, 2, 4, 5, 6, 8, 12}) {
				double standard = rating(count, CrankType.STANDARD, flywheel, rpm);
				table.append(String.format(Locale.ROOT, "%3.0f RPM, %2d cylinders, flywheel %.0f: light %+.1f%%, heavy %+.1f%%", rpm, count, flywheel,
					100 * (rating(count, CrankType.LIGHT, flywheel, rpm) / standard - 1),
					100 * (rating(count, CrankType.HEAVY, flywheel, rpm) / standard - 1)));
				if (flywheel == 0 && rpm == 256)
					table.append(String.format(Locale.ROOT, ", revs light %d standard %d heavy %d", ticksToRev(count, CrankType.LIGHT),
						ticksToRev(count, CrankType.STANDARD), ticksToRev(count, CrankType.HEAVY)));
				table.append('\n');
			}
		System.out.println(table);
		java.nio.file.Files.createDirectories(java.nio.file.Path.of("build/art"));
		java.nio.file.Files.writeString(java.nio.file.Path.of("build/art/cranks.txt"), table);
	}
}
