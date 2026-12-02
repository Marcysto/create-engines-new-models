package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The brakes' own numbers: what the valves do, what a braking engine takes from the crank, and what a network is charged. */
class BrakeTest {

	private static EngineSimulation pistons(int cylinders) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < cylinders; i++) {
			double fire = i * 720d / cylinders;
			CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.DIESEL);
			models.add(model);
		}
		return started(models);
	}

	private static EngineSimulation rotors(int rotors) {
		List<CylinderModel> models = new ArrayList<>();
		for (int rotor = 0; rotor < rotors; rotor++)
			for (int chamber = 0; chamber < 3; chamber++) {
				CylinderModel model = CylinderModel.rotary(CylinderSpec.ROTARY, CamProfile.ROTARY, rotor * 360d / rotors, chamber);
				model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
				models.add(model);
			}
		return started(models);
	}

	private static EngineSimulation started(List<CylinderModel> models) {
		EngineSimulation sim = new EngineSimulation(models, 1 + models.size() * 0.35, (models.size() * 2 + 1) * 0.01);
		for (CylinderModel model : models) {
			model.resetGas(0);
			model.rack = 0;
		}
		return sim;
	}

	/** Turns the engine at {@code rpm} until every cylinder has been through whole cycles, and says what the brake takes. */
	private static double taken(EngineSimulation sim, double rpm) {
		for (int t = 0; t < (int) (20 * 60 * 7 / rpm) + 40; t++)
			sim.tickDriven(EngineSimulation.rpmToOmega(rpm), 1);
		return BrakeLoad.torque(sim.cylinders());
	}

	private static double compression(EngineSimulation sim, int signal, double rpm) {
		for (CylinderModel cylinder : sim.cylinders())
			cylinder.brake = CompressionBrake.strength(signal, true);
		return taken(sim, rpm);
	}

	private static double exhaust(EngineSimulation sim, int signal, double rpm) {
		for (CylinderModel cylinder : sim.cylinders())
			cylinder.choke = ExhaustBrake.strength(signal);
		return taken(sim, rpm);
	}

	@Test
	void aCompressionBrakeIsOffWithTheFuelOnOrNoSignal() {
		for (int signal = -3; signal <= 20; signal++)
			assertEquals(0, CompressionBrake.strength(signal, false), 0, "fuel on, signal " + signal);
		assertEquals(0, CompressionBrake.strength(0, true), 0);
		assertEquals(0, CompressionBrake.strength(-4, true), 0);
		assertEquals(5 / 15d, CompressionBrake.strength(5, true), 1e-12);
		assertEquals(1, CompressionBrake.strength(15, true), 0);
		assertEquals(1, CompressionBrake.strength(Integer.MAX_VALUE, true), 0);
		assertEquals(0, ExhaustBrake.strength(Integer.MIN_VALUE), 0);
		assertEquals(1, ExhaustBrake.strength(Integer.MAX_VALUE), 0);
		assertEquals(0, ExhaustBrake.backPressure(-1), 0);
		assertEquals(ExhaustBrake.PRESSURE, ExhaustBrake.backPressure(9), 0);
	}

	/** The release is later the weaker the brake, always around the top of compression, and never negative. */
	@Test
	void theValveIsLiftedNearTheTopOfCompressionAndLaterWhenWeaker() {
		assertEquals(0, CompressionBrake.lift(0, 1), 0);
		assertEquals(0, CompressionBrake.lift(200, 1), 0);
		assertEquals(CompressionBrake.LIFT, CompressionBrake.lift(CompressionBrake.OPEN + CompressionBrake.DURATION / 2, 1), 1e-9);
		double half = CompressionBrake.OPEN + CompressionBrake.LATEST / 2 + CompressionBrake.DURATION / 2;
		assertEquals(CompressionBrake.LIFT / 2, CompressionBrake.lift(half, 0.5), 1e-9);
		for (double angle = 0; angle < 720; angle += 0.5)
			for (double strength : new double[] {0.07, 0.5, 1})
				assertTrue(CompressionBrake.lift(angle, strength) >= 0);
	}

	/** The release's own shape: a half sine of the brake's length, lifted by its strength, shut again at its end. */
	@Test
	void theReleaseIsAHalfSineAsBigAsTheBrakeIsOn() {
		double quarter = CompressionBrake.OPEN + CompressionBrake.DURATION / 4;
		assertEquals(CompressionBrake.LIFT * Math.sin(Math.PI / 4), CompressionBrake.lift(quarter, 1), 1e-9);
		assertEquals(0, CompressionBrake.lift(CompressionBrake.OPEN + CompressionBrake.DURATION, 1), 0);
		assertEquals(0, CompressionBrake.lift(CompressionBrake.OPEN - 0.001, 1), 0);
		assertEquals(0, CompressionBrake.lift(quarter, 0), 0);
	}

	/** What is taken is each braked cylinder's work over its own cycle's turning: two turns for a piston, three for a rotor. */
	@Test
	void theTorqueTakenIsTheWorkSpreadOverTheCycle() {
		for (boolean rotary : new boolean[] {false, true}) {
			EngineSimulation sim = rotary ? rotors(1) : pistons(2);
			double torque = rotary ? exhaust(sim, 15, 64) : compression(sim, 15, 64);
			double expected = 0;
			for (CylinderModel cylinder : sim.cylinders()) {
				assertTrue(cylinder.lastCycle().work < 0, "a braked cylinder takes work: " + cylinder.lastCycle().work);
				expected -= cylinder.lastCycle().work / Math.toRadians(rotary ? 1080 : 720);
			}
			assertEquals(expected, torque, 1e-12);
		}
	}

	@Test
	void aCrankAtRestOrNegativeFiguresAreChargedNothing() {
		assertEquals(0, BrakeLoad.impact(1, 80, 1000, 0), 0);
		assertEquals(0, BrakeLoad.impact(-1, -80, 1000, 64), 0);
		assertEquals(0, BrakeLoad.impact(-1, 80, 1000, 64), 0);
		assertEquals(0, BrakeLoad.impact(1, -80, 1000, 64), 0);
		assertEquals(0, BrakeLoad.impact(1, 80, -1000, 64), 0);
		assertEquals(0, BrakeLoad.impact(1, 80, 1000, Double.POSITIVE_INFINITY), 0);
	}

	@Test
	void nothingIsTakenWithNoBrakeOrWithTheFuelOn() {
		EngineSimulation sim = pistons(4);
		assertEquals(0, taken(sim, 64), 0, "no brake");
		for (CylinderModel cylinder : sim.cylinders()) {
			cylinder.rack = 1;
			cylinder.metering = 1;
			cylinder.brake = 1;
		}
		assertEquals(0, taken(sim, 128), 0, "a cycle with fuel in it is not the brake's");
	}

	@Test
	void aCompressionBrakeTakesMoreTheHigherTheSignalAndTheBiggerTheEngine() {
		for (double rpm : new double[] {16, 64, 128, 256}) {
			double last = 0;
			for (int signal : new int[] {1, 5, 10, 15}) {
				double torque = compression(pistons(4), signal, rpm);
				assertTrue(torque > last, "signal " + signal + " at " + rpm + " RPM took " + torque + " after " + last);
				last = torque;
			}
		}
		double one = compression(pistons(1), 15, 64);
		double twelve = compression(pistons(12), 15, 64);
		assertTrue(twelve > one * 8, "twelve cylinders " + twelve + " against one " + one);
	}

	@Test
	void aBoostedEngineBrakesHarder() {
		EngineSimulation boosted = pistons(4);
		for (CylinderModel cylinder : boosted.cylinders())
			cylinder.brake = 1;
		for (int t = 0; t < 400; t++) {
			for (CylinderModel cylinder : boosted.cylinders())
				cylinder.setIntakePressure(2);
			boosted.tickDriven(EngineSimulation.rpmToOmega(64), 1);
		}
		double plain = compression(pistons(4), 15, 64);
		assertTrue(BrakeLoad.torque(boosted.cylinders()) > plain * 1.5,
			"a charge at twice the pressure " + BrakeLoad.torque(boosted.cylinders()) + " against " + plain);
	}

	@Test
	void anExhaustBrakeTakesMoreFromARotorTheHigherTheSignal() {
		for (double rpm : new double[] {32, 64, 128, 256}) {
			double last = 0;
			for (int signal : new int[] {1, 5, 10, 15}) {
				double torque = exhaust(rotors(2), signal, rpm);
				assertTrue(torque > last, "signal " + signal + " at " + rpm + " RPM took " + torque + " after " + last);
				last = torque;
			}
		}
	}

	/** An engine left to coast stops sooner with the brake on, whichever it is. */
	@Test
	void aBrakedEngineCoastsDownSooner() {
		for (boolean rotary : new boolean[] {false, true}) {
			int[] ticks = new int[2];
			for (int braked = 0; braked < 2; braked++) {
				EngineSimulation sim = rotary ? rotors(2) : pistons(4);
				sim.restore(0, EngineSimulation.rpmToOmega(150), 1);
				for (CylinderModel cylinder : sim.cylinders())
					if (rotary)
						cylinder.choke = braked;
					else
						cylinder.brake = braked;
				while (!sim.isStopped() && ticks[braked] < 20_000) {
					sim.tickFree(0, EngineSimulation.rpmToOmega(1024));
					ticks[braked]++;
				}
			}
			assertTrue(ticks[1] < ticks[0] * 0.8, (rotary ? "rotary " : "pistons ") + ticks[1] + " ticks against " + ticks[0]);
		}
	}

	/** The network is charged the torque as stress, rising with the speed it is turned at, and cut to what it can spare. */
	@Test
	void theLoadRisesWithSpeedAndStopsAtTheSpareCapacity() {
		double scale = 80;
		double last = 0;
		for (double rpm : new double[] {1, 8, 64, 256}) {
			double stress = BrakeLoad.impact(1, scale, 1e9, rpm) * rpm;
			assertTrue(stress > last, "at " + rpm + " RPM " + stress);
			last = stress;
		}
		assertEquals(scale, BrakeLoad.impact(1, scale, 1e9, -64), 1e-9, "either way round");
		double capped = BrakeLoad.impact(1, scale, 1000, 64) * 64;
		assertEquals(1000 * BrakeLoad.SPARE_SHARE, capped, 1e-6);
		assertTrue(capped < 1000);
	}

	@Test
	void noInputMakesAnOddLoad() {
		double[] odd = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -1, 0, 1e-300, 1, 1e300};
		for (double torque : odd)
			for (double scale : odd)
				for (double spare : odd)
					for (double rpm : odd) {
						double impact = BrakeLoad.impact(torque, scale, spare, rpm);
						assertTrue(Double.isFinite(impact) && impact >= 0,
							torque + " " + scale + " " + spare + " " + rpm + " gave " + impact);
					}
	}

	/** Prints the table of figures docs/DESIGN.md gives, so they are measured and not guessed. */
	@Test
	void theStrengthTable() {
		for (String name : new String[] {"1 cylinder", "4 cylinders", "12 cylinders", "2 rotors"}) {
			boolean rotary = name.endsWith("rotors");
			int size = Integer.parseInt(name.substring(0, name.indexOf(' ')));
			double rated = 0;
			for (double v : Dynamometer.torqueCurve(fuelled(rotary, size)))
				rated = Math.max(rated, v);
			StringBuilder line = new StringBuilder(String.format("[brake table] %s, rated %.2f:", name, rated));
			for (double rpm : new double[] {32, 64, 128, 256}) {
				line.append(String.format("  %.0f RPM", rpm));
				for (int signal : new int[] {5, 10, 15}) {
					double torque = rotary ? exhaust(rotors(size), signal, rpm) : compression(pistons(size), signal, rpm);
					line.append(String.format(" %.2f (%.0f%%)", torque, 100 * torque / rated));
				}
			}
			System.out.println(line);
		}
	}

	private static EngineSimulation fuelled(boolean rotary, int size) {
		EngineSimulation sim = rotary ? rotors(size) : pistons(size);
		for (CylinderModel cylinder : sim.cylinders()) {
			cylinder.rack = 1;
			cylinder.airMatch = 1;
			cylinder.metering = 1.5;
			cylinder.ignition = rotary ? IgnitionSource.UNLIMITED : IgnitionSource.NONE;
		}
		return sim;
	}
}
