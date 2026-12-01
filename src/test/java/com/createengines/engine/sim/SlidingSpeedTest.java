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
}
