package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class NitrousTest {

	private static final double SU_PER_TORQUE = 78.7;

	/** A tank of a given size that counts what it is asked for. */
	private static final class Tank implements Nitrous.Feed {
		boolean on = true;
		int liquid;
		int drawn;

		Tank(int liquid) {
			this.liquid = liquid;
		}

		@Override
		public boolean ready() {
			return on && liquid > 0;
		}

		@Override
		public int draw(int millibuckets) {
			int taken = Math.min(millibuckets, liquid);
			liquid -= taken;
			drawn += taken;
			return taken;
		}
	}

	private static CylinderModel cylinder(double pressure, double temperature) {
		CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		cylinder.intakePressure = pressure;
		cylinder.intakeTemperature = temperature;
		return cylinder;
	}

	@Test
	void gasAddsChargeAndCoolsIt() {
		CylinderModel cylinder = cylinder(1.5, 1.4);
		Nitrous gas = new Nitrous(List.of(cylinder), new Tank(500));
		gas.tick(0.05, new HashSet<>());
		gas.apply();
		assertEquals(1.5 * (1 + Nitrous.OXYGEN_GAIN), cylinder.intakePressure, 1e-12);
		assertEquals(1.4 * (1 - Nitrous.CHARGE_COOLING), cylinder.intakeTemperature, 1e-12);
		assertTrue(gas.active());
	}

	@Test
	void noLiquidOrSwitchedOffLeavesTheAirAlone() {
		for (Tank tank : new Tank[] {new Tank(0), new Tank(500)}) {
			tank.on = tank.liquid > 0 ? false : true;
			CylinderModel cylinder = cylinder(1.25, 1.1);
			Nitrous gas = new Nitrous(List.of(cylinder), tank);
			gas.tick(0.05, new HashSet<>());
			gas.apply();
			assertFalse(gas.active());
			assertEquals(1.25, cylinder.intakePressure, 0);
			assertEquals(1.1, cylinder.intakeTemperature, 0);
		}
	}

	@Test
	void cylindersOffTheVaporiserAreNotTouched() {
		CylinderModel on = cylinder(1, 1);
		CylinderModel off = cylinder(1, 1);
		Nitrous gas = new Nitrous(List.of(on), new Tank(500));
		gas.tick(0.05, new HashSet<>());
		gas.apply();
		assertTrue(on.intakePressure > 1);
		assertEquals(1, off.intakePressure, 0);
	}

	/** One firing: the cylinder burns for a tick, then is quiet for a tick. */
	private static void fire(CylinderModel cylinder, Nitrous gas) {
		cylinder.burned(1);
		cylinder.endTick();
		gas.tick(0.05, new HashSet<>());
		cylinder.endTick();
		gas.tick(0.05, new HashSet<>());
	}

	@Test
	void liquidIsUsedPerFiringAndNotWhileNothingBurns() {
		Tank tank = new Tank(500);
		CylinderModel cylinder = cylinder(1, 1);
		Nitrous gas = new Nitrous(List.of(cylinder), tank);
		for (int i = 0; i < 400; i++)
			gas.tick(0.05, new HashSet<>());
		assertEquals(0, tank.drawn, "a gas that nothing burns costs nothing");
		for (int i = 0; i < 10; i++)
			fire(cylinder, gas);
		assertEquals(10 * Nitrous.DRAW_PER_FIRING, tank.drawn, 1);
	}

	@Test
	void aBurnThatLastsSeveralTicksIsOneFiring() {
		Tank tank = new Tank(500);
		CylinderModel cylinder = cylinder(1, 1);
		Nitrous gas = new Nitrous(List.of(cylinder), tank);
		for (int i = 0; i < 5; i++) {
			cylinder.burned(1);
			cylinder.endTick();
			gas.tick(0.05, new HashSet<>());
		}
		assertEquals(Nitrous.DRAW_PER_FIRING, tank.drawn, 1);
	}

	@Test
	void aV8OnAFullVaporiserLastsAboutAMinuteAt128Rpm() {
		// Eight cylinders, each firing once every two turns: 8.53 firings a second
		double seconds = 1000 / (Nitrous.DRAW_PER_FIRING * 8 * 128 / 120);
		assertTrue(seconds > 45 && seconds < 75, "lasts " + seconds + " s");
	}

	@Test
	void theGasStopsWithTheLiquid() {
		Tank tank = new Tank(3);
		CylinderModel cylinder = cylinder(1, 1);
		Nitrous gas = new Nitrous(List.of(cylinder), tank);
		boolean ran = false;
		for (int i = 0; i < 20 && tank.liquid > 0; i++) {
			fire(cylinder, gas);
			ran |= gas.active();
		}
		fire(cylinder, gas);
		assertTrue(ran);
		assertFalse(gas.active());
		assertEquals(0, tank.liquid);
	}

	@Test
	void aCopyKeepsOnlyTheCylindersItWasMappedTo() {
		CylinderModel original = cylinder(1, 1);
		CylinderModel unmapped = cylinder(1, 1);
		CylinderModel copy = cylinder(1, 1);
		Nitrous copied = new Nitrous(List.of(original, unmapped), new Tank(1)).copyOnto(Map.of(original, copy), Nitrous.Feed.UNLIMITED);
		assertEquals(List.of(copy), copied.charge());
	}

	/** Peak power with the gas on or off, for one cylinder spec and one fuel metering. */
	private static double peak(CylinderSpec spec, double metering, boolean gas) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double fire = i * 180;
			CylinderModel model = new CylinderModel(spec, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.metering = metering;
			model.airMatch = 1;
			model.ignition = IgnitionSource.UNLIMITED;
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, 4 * 0.35 + 1, 9 * 0.01);
		for (CylinderModel model : models)
			model.resetGas(0);
		if (gas) {
			sim.addNitrous(new Nitrous(models, Nitrous.Feed.UNLIMITED));
			sim.setRatingWithNitrous(true);
		}
		double[] torque = Dynamometer.torqueCurve(sim);
		double best = Double.NEGATIVE_INFINITY;
		for (int i = 0; i < torque.length; i++)
			best = Math.max(best, torque[i] * Dynamometer.SPEEDS[i] * SU_PER_TORQUE);
		return best;
	}

	private static CylinderSpec high() {
		return CylinderSpec.build(false, false, false, false, PartEffects.Part.HIGH_COMPRESSION, List.of());
	}

	private static CylinderSpec low() {
		return CylinderSpec.build(false, false, false, false, PartEffects.Part.LOW_COMPRESSION, List.of());
	}

	@Test
	void theRatingIgnoresTheGasUnlessAskedToMeasureIt() {
		CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		EngineSimulation sim = new EngineSimulation(List.of(model), 2, 0.05);
		sim.addNitrous(new Nitrous(List.of(model), new Tank(500)));
		assertFalse(sim.ratingWithNitrous());
		assertEquals(1, sim.nitrous().size());
	}

	@Test
	void theDynoTable() {
		StringBuilder table = new StringBuilder("\nNitrous dyno (4 cylinders, gasoline, peak SU): off -> on\n");
		for (Object[] row : new Object[][] {{"crude", CylinderSpec.CRUDE}, {"low compression", low()}, {"high compression", high()}})
			for (double metering : new double[] {2}) {
				double off = peak((CylinderSpec) row[1], metering, false);
				double on = peak((CylinderSpec) row[1], metering, true);
				table.append(String.format("%-17s metering %.1f: %8.0f -> %8.0f (%+.1f%%)%n", row[0], metering, off, on, 100 * (on / off - 1)));
			}
		System.out.println(table);
	}

	@Test
	void gasMakesPowerOnARichEngine() {
		assertTrue(peak(CylinderSpec.CRUDE, 2, true) > peak(CylinderSpec.CRUDE, 2, false) * 1.02);
	}

	@Test
	void highCompressionTakesTheGasWorseThanLow() {
		double lowGain = peak(low(), 2, true) / peak(low(), 2, false);
		double highGain = peak(high(), 2, true) / peak(high(), 2, false);
		assertTrue(highGain < lowGain, "high " + highGain + " low " + lowGain);
	}

	@Test
	void everyResultIsFiniteAndNeverNegative() {
		for (double pressure : new double[] {0, 0.3, 1, 3, 12})
			for (double temperature : new double[] {0, 0.5, 1, 4}) {
				CylinderModel cylinder = cylinder(pressure, temperature);
				Nitrous gas = new Nitrous(List.of(cylinder), new Tank(500));
				gas.tick(0.05, new HashSet<>());
				gas.apply();
				assertTrue(Double.isFinite(cylinder.intakePressure) && cylinder.intakePressure >= 0);
				assertTrue(Double.isFinite(cylinder.intakeTemperature) && cylinder.intakeTemperature >= 0);
			}
	}

	/** A feed that always says it is ready and gives at most {@code gives} of what it is asked for, counting the asks. */
	private static final class Stubborn implements Nitrous.Feed {
		final int gives;
		int asked;

		Stubborn(int gives) {
			this.gives = gives;
		}

		@Override
		public boolean ready() {
			return true;
		}

		@Override
		public int draw(int millibuckets) {
			asked++;
			return Math.min(millibuckets, gives);
		}
	}

	@Test
	void theTankIsAskedOnlyWhenLiquidIsOwedAndTheGasStopsOnlyWhenItGaveShort() {
		CylinderModel cylinder = cylinder(1, 1);
		Stubborn exact = new Stubborn(2);
		Nitrous gas = new Nitrous(List.of(cylinder), exact);
		gas.tick(0.05, new HashSet<>());
		assertEquals(0, exact.asked, "nothing burned, so nothing is owed and nothing is asked for");
		cylinder.burned(1);
		cylinder.endTick();
		gas.tick(0.05, new HashSet<>());
		assertEquals(1, exact.asked);
		assertTrue(gas.active(), "a tank that gave all it was asked for keeps the gas on");

		Stubborn short1 = new Stubborn(1);
		CylinderModel other = cylinder(1, 1);
		Nitrous starved = new Nitrous(List.of(other), short1);
		other.burned(1);
		other.endTick();
		starved.tick(0.05, new HashSet<>());
		assertFalse(starved.active(), "a tank that gave less than it was asked for stops the gas");
	}

	@Test
	void anUnlimitedFeedIsAlwaysReadyAndGivesWhatIsAsked() {
		assertTrue(Nitrous.Feed.UNLIMITED.ready());
		assertEquals(7, Nitrous.Feed.UNLIMITED.draw(7));
	}

	@Test
	void manyVaporisersOnOneCylinderGiveItOneDoseAndOneTankPays() {
		CylinderModel cylinder = cylinder(1, 1);
		Tank first = new Tank(500), second = new Tank(500);
		EngineSimulation sim = new EngineSimulation(List.of(cylinder), 2, 0.05);
		sim.addNitrous(new Nitrous(List.of(cylinder), first));
		sim.addNitrous(new Nitrous(List.of(cylinder), second));
		for (int i = 0; i < 28; i++)
			sim.addNitrous(new Nitrous(List.of(cylinder), Nitrous.Feed.UNLIMITED));
		for (int i = 0; i < 3; i++) {
			cylinder.burned(1);
			sim.tickDriven(0, 1);
		}
		assertEquals(1 + Nitrous.OXYGEN_GAIN, cylinder.intakePressure, 1e-12);
		assertEquals(1 - Nitrous.CHARGE_COOLING, cylinder.intakeTemperature, 1e-12);
		assertEquals(0, second.drawn, "only the vaporiser feeding the cylinder spends liquid");
	}

	@Test
	void anotherVaporiserTakesOverFromADryOne() {
		CylinderModel cylinder = cylinder(1, 1);
		Tank next = new Tank(500);
		Nitrous dry = new Nitrous(List.of(cylinder), new Stubborn(0));
		Nitrous spare = new Nitrous(List.of(cylinder), next);
		cylinder.burned(1);
		cylinder.endTick();
		HashSet<Breather> fed = new HashSet<>();
		dry.tick(0.05, fed);
		spare.tick(0.05, fed);
		dry.apply();
		spare.apply();
		assertFalse(dry.active());
		assertTrue(spare.active());
		assertEquals(1 + Nitrous.OXYGEN_GAIN, cylinder.intakePressure, 1e-12);
		assertEquals(Nitrous.DRAW_PER_FIRING, next.drawn, 1);
	}

	/** A spark cylinder under three hard-driven blowers, which puts its MAF sensor's shot close to the lean limit. */
	private static CycleStats boosted(boolean gas) {
		CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		cylinder.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
		cylinder.ignition = IgnitionSource.UNLIMITED;
		cylinder.airMatch = 1;
		EngineSimulation sim = new EngineSimulation(List.of(cylinder), 1, 0.02);
		for (int i = 0; i < 3; i++) {
			Supercharger blower = new Supercharger(List.of(cylinder));
			blower.rpm = 100;
			sim.addSupercharger(blower);
		}
		if (gas)
			sim.addNitrous(new Nitrous(List.of(cylinder), Nitrous.Feed.UNLIMITED));
		cylinder.resetGas(0);
		for (int i = 0; i < 400; i++)
			sim.tickDriven(EngineSimulation.rpmToOmega(64), 1);
		return cylinder.lastCycle();
	}

	@Test
	void theGasNeverLeansAFiringEngineOutOfItsSpark() {
		CycleStats without = boosted(false);
		CycleStats with = boosted(true);
		assertTrue(without.result.fired(), "off: " + without.result);
		assertTrue(with.equivalence < 0.5, "the case needs a charge past the lean limit: " + with.equivalence);
		assertTrue(with.result.fired(), "on: " + with.result);
	}
}
