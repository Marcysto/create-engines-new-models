package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;


import org.junit.jupiter.api.Test;

/**
 * The combustion an addon gets from {@link Chamber} (API 1.5): a two-stroke chamber on a 360 degree cycle, two pistons in one bore,
 * run with nothing but its geometry and a feed, burns diesel, stalls without it and answers boost.
 */
class ChamberTest {

	/** Two opposed pistons in one bore on a 360 degree cycle, with ports open either side of outer dead centre. */
	private static final Chamber.Geometry OPPOSED = new Chamber.Geometry() {
		@Override
		public double volume(double angle) {
			// Outer dead centre at 0 and 360, where the ports are open, and inner dead centre at 180: a burn is never cut by the cycle ending
			return 1 / 14d + (1 + Math.cos(Math.toRadians(angle))) / 2;
		}

		@Override
		public double intakeOpening(double angle) {
			return angle < 60 || angle > 300 ? 1 : 0;
		}

		@Override
		public double exhaustOpening(double angle) {
			return angle < 65 || angle > 295 ? 1 : 0;
		}
	};

	private static final class Tank implements FuelFeed, FuelSupply {
		double amount;
		double drawn;

		@Override
		public String fuelId() {
			return amount > 0 ? "test:diesel" : null;
		}

		@Override
		public double energyPerMb() {
			return amount > 0 ? FuelSpec.DIESEL.energyPerMb() : 0;
		}

		@Override
		public double draw(double mb) {
			double taken = Math.min(mb, amount);
			amount -= taken;
			drawn += taken;
			return taken;
		}

		@Override
		public FuelSpec fuel() {
			return amount > 0 ? FuelSpec.DIESEL : null;
		}
	}

	private static Chamber chamber(Tank tank) {
		// Injection a little before inner dead centre (at 180), at the crude cylinder's flow and timing
		Chamber chamber = new Chamber(OPPOSED, 360, 172, Double.NaN, 25, 25, 0.5, 0.016, 0.047);
		chamber.setFuelFeed(tank);
		// The blower that sweeps the burnt gas out through the exhaust ports
		chamber.setScavengePressure(1.3);
		return chamber;
	}

	/** Turns the chamber at 240 RPM for {@code turns} turns and returns the work it did. */
	private static double run(Chamber chamber, int turns, double boost) {
		double work = 0;
		double dt = 2d / (4 * 360);
		chamber.setIntakePressure(boost);
		for (int i = 0; i < turns * 360 / 2; i++)
			work += chamber.step(i * 2 % 360, 2, dt);
		return work;
	}

	@Test
	void aTwoStrokeChamberOnATankFiresEveryTurnAndBurnsFromIt() {
		Tank tank = new Tank();
		tank.amount = 1000;
		Chamber chamber = chamber(tank);
		double work = run(chamber, 40, 1);
		assertTrue(chamber.fired(), "it lights its charge: " + chamber.lastCycle().result);
		assertTrue(work > 0, "and makes work over many turns: " + work);
		assertTrue(tank.drawn > 0 && tank.amount < 1000, "the tank paid for it");
		assertTrue(chamber.availableWork() > 0, "and reports what a full shot would do");
	}

	@Test
	void aChamberTurnedTooFastForTheFlameCountsTheLateFuelAsLateNotWashedIntoTheOil() {
		Tank tank = new Tank();
		tank.amount = 1e6;
		// A small shot, so the air is not what runs out
		Chamber chamber = new Chamber(OPPOSED, 360, 172, Double.NaN, 25, 25, 0.02, 0.016, 0.047);
		chamber.setFuelFeed(tank);
		chamber.setScavengePressure(1.3);
		// 480 RPM: twice as fast as run() turns it, so the flame is still going as the cycle ends
		double dt = 2d / (4 * 360) / 2;
		chamber.setIntakePressure(1.6);
		for (int i = 0; i < 100 * 360 / 2; i++)
			chamber.step(i * 2 % 360, 2, dt);
		CycleStats cycle = chamber.lastCycle();
		assertTrue(cycle.fuelLate > 0, "fuel was still burning: " + cycle.fuelLate + " inj " + cycle.fuelInjected + " burned " + cycle.fuelBurned + " " + cycle.result + " air " + cycle.freshAirAtInjection);
		assertEquals(Math.max(0, 1 - (cycle.fuelBurned + cycle.fuelLate) / cycle.fuelInjected), chamber.unburnedFraction(), 1e-12);
		assertTrue(chamber.unburnedFraction() < cycle.unburnedFraction() - 0.05, "less washes the oil than failed to burn");
	}

	@Test
	void withoutFuelItNeverFiresAndMakesNoWork() {
		Tank tank = new Tank();
		Chamber chamber = chamber(tank);
		double work = run(chamber, 40, 1);
		assertFalse(chamber.fired());
		assertTrue(work <= 0, "a chamber with nothing to burn only pumps: " + work);
		assertEquals(-1, chamber.unburnedFraction(), "and counts neither for nor against the oil");
	}

	@Test
	void aFeedThatIsNotTheEnginesGivesNoFuel() {
		Chamber chamber = new Chamber(OPPOSED, 360, 172, Double.NaN, 25, 25, 0.5, 0.016, 0.047);
		chamber.setFuelFeed(FuelFeed.NONE);
		run(chamber, 20, 1);
		assertFalse(chamber.fired());
	}

	@Test
	void boostPutsMoreAirInAndSoMoreWorkOutOfTheSameChamber() {
		Tank plain = new Tank();
		plain.amount = 1e6;
		Tank boosted = new Tank();
		boosted.amount = 1e6;
		double natural = run(chamber(plain), 60, 1);
		double blown = run(chamber(boosted), 60, 1.6);
		assertTrue(blown > natural * 1.05, "boost helps: " + natural + " against " + blown);
	}

	@Test
	void theCopyForTheDynamometerBurnsWithoutEmptyingTheRealTank() {
		Tank tank = new Tank();
		tank.amount = 1000;
		Chamber real = chamber(tank);
		Chamber copy = real.copy(true);
		run(copy, 40, 1);
		assertTrue(copy.fired(), "the copy fires");
		assertEquals(1000, tank.amount, 0, "and the real tank is untouched");
	}

	@Test
	void theCycleRepeatsEvery360Degrees() {
		Tank tank = new Tank();
		tank.amount = 1000;
		Chamber chamber = chamber(tank);
		run(chamber, 30, 1);
		// One turn is one cycle: a whole turn's steps leave exactly one new cycle on the books
		double injected = chamber.lastCycle().fuelInjected;
		assertTrue(injected > 0 && injected <= 0.5 * 1.01, "one shot a turn, within the full shot: " + injected);
	}
}
