package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.DoubleUnaryOperator;

import org.junit.jupiter.api.Test;

/** The sliding mean against crank movement given to it directly: steady on a ripple, and never more than a cycle behind. */
class SlidingSpeedTest {

	private static final double DT = EngineSimulation.TICK;

	/** A crank whose speed is a function of where it is in the cycle, stepped as the simulation steps it. */
	private static final class Crank {
		final SlidingSpeed mean = new SlidingSpeed();
		double angle;
		double rpm;

		/** Turns one tick at {@code speed}, RPM against crank angle, and returns the mean at its end. */
		double tick(DoubleUnaryOperator speed) {
			double left = DT;
			while (left > 1e-12) {
				rpm = speed.applyAsDouble(angle);
				double degrees = Math.min(3, rpm * 6 * left);
				double dt = degrees / (rpm * 6);
				mean.turn(degrees, dt);
				angle += degrees;
				left -= dt;
			}
			mean.update(rpm, true);
			return mean.rpm();
		}

		void run(double speed, int ticks) {
			for (int i = 0; i < ticks; i++)
				tick(angle -> speed);
		}
	}

	@Test
	void aConstantSpeedGivesItself() {
		Crank crank = new Crank();
		for (int i = 0; i < 1200; i++)
			assertEquals(120, crank.tick(angle -> 120), 1e-9);
	}

	@Test
	void aRippleThatRepeatsInTheCycleCancelsWhereverTheTickLandsOnIt() {
		// One, two and four surges in the cycle are one, two and four cylinders firing
		for (int surges : new int[] {1, 2, 4})
			for (double base : new double[] {30, 93, 250}) {
				DoubleUnaryOperator speed = angle -> base * (1 + 0.3 * Math.sin(2 * Math.PI * surges * angle / SimMath.CYCLE));
				Crank crank = new Crank();
				// The mean of a speed over time, not over angle
				double whole = base * Math.sqrt(1 - 0.09);
				for (int i = 0; i < 600; i++) {
					double mean = crank.tick(speed);
					if (crank.angle > 2 * SimMath.CYCLE)
						assertEquals(whole, mean, whole * 0.003, surges + " surges at " + base + ", tick " + i);
				}
			}
	}

	@Test
	void itAnswersAtOnceAndHasAllOfAChangeWithinACycle() {
		for (double next : new double[] {180, 80}) {
			Crank crank = new Crank();
			crank.run(120, 100);
			double last = crank.mean.rpm();
			// A whole cycle at the new speed, in ticks, and one more for the slice already under way
			int ticks = (int) Math.ceil(SimMath.CYCLE / (next * 6 * DT)) + 1;
			for (int i = 0; i < ticks; i++) {
				double mean = crank.tick(angle -> next);
				assertTrue(next > 120 ? mean > last - 1e-9 && mean <= next + 1e-9 : mean < last + 1e-9 && mean >= next - 1e-9,
					"tick " + i + ": " + mean);
				if (i == 0)
					assertTrue(Math.abs(mean - 120) > 1, "the first tick of the new speed is already in it: " + mean);
				last = mean;
			}
			assertEquals(next, last, 1e-9);
		}
	}

	@Test
	void withLessThanACycleToGoByItIsTheInstantSpeed() {
		Crank crank = new Crank();
		// A cycle at 120 RPM is 20 ticks
		crank.run(120, 19);
		crank.mean.update(150, true);
		assertEquals(150, crank.mean.rpm(), 0);
	}

	@Test
	void aCrankThatIsNotTurningItselfForgetsTheWindow() {
		Crank crank = new Crank();
		crank.run(120, 40);
		crank.mean.update(90, false);
		assertEquals(90, crank.mean.rpm(), 0);
		crank.run(60, 1);
		assertEquals(60, crank.mean.rpm(), 1e-9, "nothing of the old window is left");
	}

	@Test
	void nothingThatIsNotANumberGetsIn() {
		double[] bad = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0, -1, Double.MIN_VALUE, Double.MAX_VALUE};
		for (double first : bad)
			for (double second : bad) {
				Crank crank = new Crank();
				crank.run(100, 40);
				crank.mean.turn(first, second);
				crank.mean.update(first, true);
				assertTrue(Double.isFinite(crank.mean.rpm()), first + " " + second);
				crank.run(100, 80);
				assertEquals(100, crank.mean.rpm(), 1e-6, first + " " + second);
			}
	}

	/** The speed of a crank with {@code surges} even surges in the cycle, of 30%, plus a lone one of {@code odd}. */
	private static DoubleUnaryOperator rippled(double base, int surges, double odd) {
		return angle -> base * (1 + 0.3 * Math.sin(2 * Math.PI * surges * angle / SimMath.CYCLE)
			+ odd * Math.sin(2 * Math.PI * angle / SimMath.CYCLE));
	}

	@Test
	void anEvenlyFiringCrankIsAveragedOverOneOfItsSurges() {
		for (int surges : new int[] {2, 3, 4, 6, 8, 12})
			for (double base : new double[] {30, 93, 250}) {
				Crank crank = new Crank();
				DoubleUnaryOperator speed = rippled(base, surges, 0);
				double whole = base * Math.sqrt(1 - 0.09);
				for (int i = 0; i < 1200; i++)
					crank.tick(speed);
				assertEquals(72 / surges, crank.mean.window(), surges + " surges at " + base);
				for (int i = 0; i < 100; i++)
					assertEquals(whole, crank.tick(speed), whole * 0.003, surges + " surges at " + base + ", tick " + i);
			}
	}

	@Test
	void aLoneCylinderOrAnUnevenOneKeepsTheWholeCycle() {
		// One surge is one cylinder; four with a lone one on top are four cylinders, one of them weaker
		for (double[] crankRipple : new double[][] {{1, 0}, {4, 0.02}})
			for (double base : new double[] {30, 93, 250}) {
				Crank crank = new Crank();
				DoubleUnaryOperator speed = rippled(base, (int) crankRipple[0], crankRipple[1]);
				for (int i = 0; i < 1200; i++)
					crank.tick(speed);
				assertEquals(72, crank.mean.window(), crankRipple[0] + " surges and " + crankRipple[1] + " at " + base);
			}
	}

	@Test
	void aShorterWindowHasAllOfAChangeWithinOneSurgeAndKeepsItThroughTheClimb() {
		Crank crank = new Crank();
		crank.run(120, 200);
		assertEquals(6, crank.mean.window(), "a level crank needs the shortest window");
		DoubleUnaryOperator before = rippled(120, 4, 0), after = rippled(180, 4, 0);
		for (int i = 0; i < 400; i++)
			crank.tick(before);
		assertEquals(18, crank.mean.window());
		double whole = 180 * Math.sqrt(1 - 0.09);
		// A quarter cycle at the new speed, in ticks, and one more for the slice already under way
		int ticks = (int) Math.ceil(SimMath.CYCLE / 4 / (180 * 0.7 * 6 * DT)) + 1;
		for (int i = 0; i < ticks; i++) {
			crank.tick(after);
			assertEquals(18, crank.mean.window(), "a cycle that is not steady keeps the window, tick " + i);
		}
		assertEquals(whole, crank.mean.rpm(), whole * 0.003, "all of the change is in within a quarter cycle");
	}

	@Test
	void forgettingTheWindowGoesBackToTheWholeCycle() {
		Crank crank = new Crank();
		crank.run(120, 200);
		assertEquals(6, crank.mean.window());
		SlidingSpeed copy = new SlidingSpeed();
		copy.copyFrom(crank.mean);
		assertEquals(6, copy.window(), "a copy keeps the window");
		crank.mean.update(90, false);
		assertEquals(72, crank.mean.window());
		crank.run(120, 30);
		assertEquals(72, crank.mean.window(), "one cycle is not yet a steady one");
	}

	@Test
	void anEngineStillSettlingIsJudgedWithItsDriftTakenOut() {
		// An even four whose speed creeps up by half a percent a cycle, as an engine does while it warms
		for (double base : new double[] {30, 93, 250}) {
			Crank crank = new Crank();
			DoubleUnaryOperator speed = angle -> base * (1 + 0.005 * angle / SimMath.CYCLE)
				* (1 + 0.3 * Math.sin(2 * Math.PI * 4 * angle / SimMath.CYCLE));
			for (int i = 0; i < 300; i++)
				crank.tick(speed);
			assertEquals(18, crank.mean.window(), "at " + base);
		}
	}

	@Test
	void aCycleThatIsNotSteadyLeavesTheWindowAlone() {
		// Fast enough a climb (2% a cycle) is a throttle change, not a drift: the whole cycle stays
		Crank crank = new Crank();
		DoubleUnaryOperator speed = angle -> 93 * (1 + 0.02 * angle / SimMath.CYCLE)
			* (1 + 0.3 * Math.sin(2 * Math.PI * 4 * angle / SimMath.CYCLE));
		for (int i = 0; i < 100; i++)
			crank.tick(speed);
		assertEquals(72, crank.mean.window());
	}

	/** Feeds whole cycles of slices taking the given seconds each, slice {@code j} of them all taking {@code time.apply(j)}. */
	private static SlidingSpeed slices(int cycles, java.util.function.IntToDoubleFunction time) {
		SlidingSpeed mean = new SlidingSpeed();
		for (int j = 0; j < cycles * 72; j++)
			mean.turn(10, time.applyAsDouble(j));
		return mean;
	}

	@Test
	void aCycleOneTenthOfAPercentInsideSteadyIsSteady() {
		// Slices lengthening evenly, the cycle 1% (to the nearest tenth) longer than the one before: steady, and with the
		// drift taken out perfectly level
		SlidingSpeed mean = slices(2, j -> 0.01 * (1 + 0.01 / 72 * j));
		assertEquals(6, mean.window());
		// 1.1% is not steady, and a drift that is not taken out leaves no window level
		assertEquals(72, slices(2, j -> 0.01 * (1 + 0.011 / 72 * j)).window());
	}

	@Test
	void aQuietCycleWithNoWindowLevelGoesBackToTheWholeCycle() {
		// Level cycles, then one with a single slow slice 0.5% longer in all (steady, not quiet: the window stays), then
		// the same 0.2% longer (quiet, but the first), then the same again (the second quiet one): only then the whole cycle
		java.util.function.IntToDoubleFunction time = j -> j < 144 ? 0.01
			: (j % 72 == 30 ? 0.01 + 0.0036 : 0.01) * (j < 216 ? 1 : 1.002);
		SlidingSpeed mean = new SlidingSpeed();
		for (int j = 0; j < 216; j++)
			mean.turn(10, time.applyAsDouble(j));
		assertEquals(6, mean.window(), "a cycle 0.5% longer keeps the window it had");
		for (int j = 216; j < 288; j++)
			mean.turn(10, time.applyAsDouble(j));
		assertEquals(6, mean.window(), "one quiet cycle may be the start of a climb");
		for (int j = 288; j < 360; j++)
			mean.turn(10, time.applyAsDouble(j));
		assertEquals(72, mean.window(), "a second quiet one goes back to the whole cycle");
		SlidingSpeed copy = new SlidingSpeed();
		copy.copyFrom(mean);
		assertEquals(72, copy.window());
	}

	@Test
	void aWindowWhoseMeanMovesFourTenthsOfAPercentIsLevel() {
		// One slice longer by 2.4% of a slice: six slices move 0.4% as they take it in, eight 0.3%
		assertEquals(6, slices(3, j -> j % 72 == 40 ? 0.01 * 1.024 : 0.01).window());
		assertEquals(8, slices(3, j -> j % 72 == 40 ? 0.01 * 1.028 : 0.01).window());
	}

	@Test
	void onlyQuietCyclesLengthenTheWindow() {
		// Level cycles (the shortest window), then a four's ripple, its cycle 0.5% longer: steady, so the window could only
		// shorten and stays; then two cycles of the same ripple, quiet: now it is the four's quarter cycle
		java.util.function.IntToDoubleFunction time = j -> j < 144 ? 0.01
			: 0.01 * 1.005 * (1 + 0.2 * Math.sin(2 * Math.PI * 4 * (j % 72) / 72.0));
		SlidingSpeed mean = new SlidingSpeed();
		for (int j = 0; j < 216; j++)
			mean.turn(10, time.applyAsDouble(j));
		assertEquals(6, mean.window(), "a steady cycle does not lengthen it");
		for (int j = 216; j < 360; j++)
			mean.turn(10, time.applyAsDouble(j));
		assertEquals(18, mean.window(), "two quiet ones do");
	}

	@Test
	void aClimbIsCarriedForwardToWhereTheCrankIsNow() {
		// One surge a cycle keeps the whole cycle as the window, which lags most
		double whole = Math.sqrt(1 - 0.09);
		Crank crank = new Crank();
		double[] speed = {60};
		DoubleUnaryOperator ripple = angle -> speed[0] * (1 + 0.3 * Math.sin(2 * Math.PI * angle / SimMath.CYCLE));
		for (int i = 0; i < 400; i++)
			crank.tick(ripple);
		double worstMean = 0, worstLead = 0;
		for (int i = 0; i < 100; i++) {
			speed[0] += 2;
			crank.tick(ripple);
			if (i > 20) {
				worstMean = Math.max(worstMean, Math.abs(crank.mean.rpm() - speed[0] * whole));
				worstLead = Math.max(worstLead, Math.abs(crank.mean.leadRpm() - speed[0] * whole));
			}
		}
		assertTrue(worstMean > 3, "the plain mean lags a climb: " + worstMean);
		assertTrue(worstLead < worstMean * 0.6, "the lead cuts the lag: " + worstLead + " against " + worstMean);
	}

	@Test
	void aLevelSpeedHasNoLead() {
		Crank crank = new Crank();
		crank.run(120, 600);
		assertEquals(crank.mean.rpm(), crank.mean.leadRpm(), 1e-9);
	}
}
