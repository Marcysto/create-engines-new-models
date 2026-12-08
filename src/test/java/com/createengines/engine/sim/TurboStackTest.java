package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Turbos stacked in series on one engine. Each wastegate reads the charge the cylinders get, so a stack holds the highest limit
 * set on it, and together the stack never gives more than {@link Turbocharger#MAX_STACK_BOOST}. Before 2.8.0 each stage's
 * ratio multiplied and its gate read only its own wheel: eight stacked on a twelve-cylinder diesel breathed over 2000 atm and
 * a dynamometer rated it at 89 million SU.
 */
class TurboStackTest {

	private static final double SU_PER_TORQUE = 78.7;
	/** A hair over the ceiling, for rounding in the products. */
	private static final double CEILING = 1 + Turbocharger.MAX_STACK_BOOST + 1e-9;

	/** A twelve-cylinder crude diesel, evenly fired, with a MAF so the shot follows the air: the build stacking paid most on. */
	private static final class Rig {
		final List<CylinderModel> cylinders = new ArrayList<>();
		final List<Turbocharger> turbos = new ArrayList<>();
		final EngineSimulation engine;

		Rig() {
			Camshaft cam = new Camshaft();
			int count = 12;
			double step = 720d / count;
			for (int i = 0; i < count; i++) {
				double fire = i * step;
				CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, fire % 360, cam, fire / 2);
				cylinder.fuelSupply = MixtureTest.unlimited(FuelSpec.DIESEL);
				cylinder.metering = 2;
				cylinder.airMatch = 1;
				cylinders.add(cylinder);
			}
			engine = new EngineSimulation(cylinders, count * 0.35 + 1, (count * 2 + 1) * 0.01);
			for (CylinderModel cylinder : cylinders)
				cylinder.resetGas(0);
		}

		/** Adds a turbo in series on every cylinder, with the full exhaust heat, as the scanner wires a column of them. */
		Rig turbo(double limit) {
			Turbocharger turbo = new Turbocharger(cylinders, cylinders, 1);
			turbo.limit = limit;
			engine.addTurbo(turbo);
			turbos.add(turbo);
			return this;
		}

		Rig turbos(int count, double limit) {
			for (int i = 0; i < count; i++)
				turbo(limit);
			return this;
		}

		/** Best power on the dynamometer, SU. */
		double bestPower() {
			double[] curve = Dynamometer.torqueCurve(engine);
			double best = 0;
			for (int i = 0; i < curve.length; i++)
				best = Math.max(best, curve[i] * Dynamometer.SPEEDS[i] * SU_PER_TORQUE);
			return best;
		}

		/** Drives the crank, and returns the highest charge pressure any cylinder got on any tick. */
		double drive(double rpm, double seconds) {
			double highest = 0;
			for (int i = 0; i < seconds * 20; i++) {
				engine.tickDriven(EngineSimulation.rpmToOmega(rpm), 1);
				for (CylinderModel cylinder : cylinders)
					highest = Math.max(highest, cylinder.intakePressure);
			}
			return highest;
		}

		double charge() {
			return cylinders.getFirst().intakePressure - 1;
		}
	}

	@Test
	void eightStackedTurbosMakeAboutWhatOneAtTheSameLimitDoes() {
		double one = new Rig().turbo(Turbocharger.MAX_LIMIT)
			.bestPower();
		double eight = new Rig().turbos(8, Turbocharger.MAX_LIMIT)
			.bestPower();
		assertTrue(eight < 2 * one, "eight stacked turbos rated " + eight + " SU against one turbo's " + one);
		assertTrue(eight > 0.5 * one, "eight stacked turbos should still run: " + eight + " against " + one);
	}

	@Test
	void noTickOfAStackEverBreathesAboveTheCeiling() {
		for (int count : new int[] {2, 4, 8})
			for (double rpm : new double[] {96, 176, 256}) {
				Rig rig = new Rig().turbos(count, Turbocharger.MAX_LIMIT);
				double highest = rig.drive(rpm, 30);
				assertTrue(highest <= CEILING, count + " turbos at " + rpm + " rpm breathed " + highest + " atm");
			}
	}

	@Test
	void aStackHoldsTheHighestLimitSetOnIt() {
		Rig rig = new Rig().turbo(0.4)
			.turbo(1.0);
		rig.drive(256, 30);
		double charge = rig.charge();
		// Compounding to their limits would have given 1.4 x 2.0 - 1 = 1.8
		assertTrue(charge > 0.85 && charge < 1.15, "a stack set to 0.4 and 1.0 held a charge of " + charge);
		for (Turbocharger turbo : rig.turbos)
			// The gates read the charge as the tick began, the cylinders get it as it ends
			assertEquals(charge, turbo.chargeBoost(), 0.1, "every gate reads the charge the cylinders get");
	}

	@Test
	void aLoneTurboStillReadsItsOwnBoost() {
		Rig rig = new Rig().turbo(1.0);
		rig.drive(200, 20);
		Turbocharger turbo = rig.turbos.getFirst();
		assertTrue(turbo.boost() > 0.3, "the turbo should have spooled: " + turbo.boost());
		assertEquals(turbo.boost(), turbo.chargeBoost(), 0, "with no other turbo on its cylinders a gate reads its own wheel");
	}

	@Test
	void theCeilingHoldsWhateverTheWheelsDo() {
		Rig rig = new Rig().turbos(3, Turbocharger.MAX_LIMIT);
		// Every wheel thrown to its runaway ceiling: alone each would make 2.5 atm, compounded 42 atm. Boost goes with the
		// wheel's energy, so one unit of energy's boost says what energy that takes
		Turbocharger probe = rig.turbos.getFirst();
		probe.energy = 1;
		double perEnergy = probe.boost();
		for (Turbocharger turbo : rig.turbos)
			turbo.energy = Turbocharger.MAX_STACK_BOOST / perEnergy;
		rig.engine.tickDriven(EngineSimulation.rpmToOmega(200), 1);
		double compounded = 1;
		for (Turbocharger turbo : rig.turbos)
			compounded *= 1 + turbo.boost();
		assertTrue(compounded > 10, "the wheels compounded would give " + compounded + " atm");
		for (CylinderModel cylinder : rig.cylinders)
			assertTrue(cylinder.intakePressure <= CEILING, "the stack gave " + cylinder.intakePressure + " atm");
	}

	/** Throws every wheel on the rig to its runaway ceiling, ticks once and returns the highest charge pressure a cylinder got. */
	private static double throwWheels(Rig rig) {
		Turbocharger probe = rig.turbos.getFirst();
		probe.energy = 1;
		double perEnergy = probe.boost();
		for (Turbocharger turbo : rig.turbos)
			turbo.energy = (turbo.limit + 1) / perEnergy;
		rig.engine.tickDriven(EngineSimulation.rpmToOmega(200), 1);
		double highest = 0;
		for (CylinderModel cylinder : rig.cylinders)
			highest = Math.max(highest, cylinder.intakePressure);
		return highest;
	}

	@Test
	void theCeilingScalesWithTheServersBoostStrength() {
		try {
			Tuning.boostStrength = 0.5;
			double highest = throwWheels(new Rig().turbos(3, Turbocharger.MAX_LIMIT));
			assertTrue(highest <= 1 + Turbocharger.MAX_STACK_BOOST * 0.5 + 1e-9,
				"at half boost strength the stack's ceiling is half as high: " + highest + " atm");
			assertTrue(highest > 1 + Turbocharger.MAX_STACK_BOOST * 0.5 - 0.01, "and the stack reaches it: " + highest + " atm");
		} finally {
			Tuning.reset();
		}
	}

	@Test
	void aLoneTurboIsNotHeldToTheStackCeiling() {
		// Only a game panel stops at 1.5 bar; a turbo set past it (an addon, a test) keeps its own runaway ceiling of limit + 1
		Rig rig = new Rig().turbo(3);
		double highest = throwWheels(rig);
		assertTrue(highest > 1 + Turbocharger.MAX_STACK_BOOST + 0.5, "a lone turbo set to 3 bar gave " + highest + " atm");
	}

	@Test
	void turbosSideBySideAreNotHeldToTheStackCeilingTwice() {
		// A bank side by side averages, as it always did: two at the strongest limit give one turbo's boost, not less
		Rig rig = new Rig();
		for (int i = 0; i < 2; i++) {
			Turbocharger turbo = new Turbocharger(rig.cylinders, rig.cylinders, 0.5);
			turbo.limit = Turbocharger.MAX_LIMIT;
			turbo.parallelCompressor = true;
			turbo.parallelTurbine = true;
			turbo.flow = 0.5;
			rig.engine.addTurbo(turbo);
			rig.turbos.add(turbo);
		}
		rig.drive(256, 30);
		assertTrue(rig.charge() > 1.2, "a twin bank at 1.5 should reach about its limit: " + rig.charge());
		assertTrue(rig.charge() <= Turbocharger.MAX_STACK_BOOST, "and no more than one turbo can: " + rig.charge());
	}
}
