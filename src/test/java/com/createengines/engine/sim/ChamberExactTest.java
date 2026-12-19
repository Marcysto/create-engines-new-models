package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Exact figures from {@link Chamber}, so that a changed sign, boundary or call shows (the loose runs are in {@link ChamberTest}). */
class ChamberExactTest {

	/** Ports at outer dead centre, 0 and 360, open; inner dead centre at 180. */
	private static final Chamber.Geometry BORE = new Chamber.Geometry() {
		@Override
		public double volume(double angle) {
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

	private static final Chamber.Geometry SHUT = new Chamber.Geometry() {
		@Override
		public double volume(double angle) {
			return BORE.volume(angle);
		}

		@Override
		public double intakeOpening(double angle) {
			return 0;
		}

		@Override
		public double exhaustOpening(double angle) {
			return 0;
		}
	};

	private static final class Tank implements FuelFeed, FuelSupply {
		final FuelSpec spec;
		double amount = 1e9;

		Tank(FuelSpec spec) {
			this.spec = spec;
		}

		@Override
		public String fuelId() {
			return "test:fuel";
		}

		@Override
		public double energyPerMb() {
			return spec.energyPerMb();
		}

		@Override
		public double draw(double mb) {
			double taken = Math.min(mb, amount);
			amount -= taken;
			return taken;
		}

		@Override
		public FuelSpec fuel() {
			return spec;
		}
	}

	private static Chamber chamber(Chamber.Geometry geometry, double injection, double spark, double shot, Tank tank) {
		Chamber chamber = new Chamber(geometry, 360, injection, spark, 25, 25, shot, 0.016, 0.047);
		chamber.setFuelFeed(tank);
		chamber.setScavengePressure(1.3);
		return chamber;
	}

	private static void turns(Chamber chamber, int turns) {
		double dt = 2d / (4 * 360);
		for (int i = 0; i < turns * 180; i++)
			chamber.step(i * 2 % 360, 2, dt);
	}

	@Test
	void aChamberWithShutPortsDoesTheWorkOfAnAdiabaticSqueezeOfItsOwnAir() {
		Chamber chamber = new Chamber(SHUT, 360, Double.NaN, Double.NaN, 25, 25, 0.5, 0.016, 0.047);
		// A new chamber holds ambient gas for the volume at angle 0, so squeezing it from 90 degrees on has a known pressure each end
		double v0 = SHUT.volume(90);
		double v1 = SHUT.volume(100);
		double moles = SHUT.volume(0);
		double p0 = moles / v0;
		double p1 = moles * Math.pow(v0 / v1, CylinderModel.HEATING_EXPONENT) / v1;
		assertEquals((0.5 * (p0 + p1) - 1) * (v1 - v0), chamber.step(90, 10, 0.001), 1e-12);
	}

	@Test
	void aStepThatCrossesTheEndOfTheCycleWrapsItsAngles() {
		Chamber chamber = new Chamber(SHUT, 360, Double.NaN, Double.NaN, 25, 25, 0.5, 0.016, 0.047);
		double v0 = SHUT.volume(350);
		double v1 = SHUT.volume(10);
		double moles = SHUT.volume(0);
		double p0 = moles / v0;
		double p1 = moles * Math.pow(v0 / v1, CylinderModel.HEATING_EXPONENT) / v1;
		assertEquals((0.5 * (p0 + p1) - 1) * (v1 - v0), chamber.step(350, 20, 0.001), 1e-12);
		// And an angle given past the cycle's end is the same angle round again
		Chamber again = new Chamber(SHUT, 360, Double.NaN, Double.NaN, 25, 25, 0.5, 0.016, 0.047);
		assertEquals((0.5 * (p0 + p1) - 1) * (v1 - v0), again.step(710, 20, 0.001), 1e-12);
	}

	@Test
	void resettingTheGasPutsAmbientGasForTheAngleBackAndForgetsTheBurn() {
		Tank tank = new Tank(FuelSpec.DIESEL);
		Chamber chamber = chamber(BORE, 172, Double.NaN, 0.5, tank);
		turns(chamber, 3);
		chamber.resetGas(90);
		Chamber fresh = new Chamber(SHUT, 360, Double.NaN, Double.NaN, 25, 25, 0.5, 0.016, 0.047);
		fresh.resetGas(90);
		double reset = chamber.step(90, 10, 0.001);
		double expected = fresh.step(90, 10, 0.001);
		assertEquals(expected, reset, 1e-12);
	}

	@Test
	void theSettingsReadBackAndTheExhaustHoldsWithinItsLimits() {
		Chamber chamber = new Chamber(BORE, 360, 172, Double.NaN, 25, 25, 0.5, 0.016, 0.047);
		chamber.setIntakePressure(1.7);
		chamber.setIntakeTemperature(1.2);
		chamber.setExhaustPressure(2.5);
		assertEquals(1.7, chamber.intakePressure());
		assertEquals(1.2, chamber.intakeTemperature());
		assertEquals(2.5, chamber.exhaustPressure());
		chamber.setExhaustPressure(100);
		assertEquals(8, chamber.exhaustPressure(), "the turbine cannot hold it past the limit");
		chamber.setExhaustPressure(-3);
		assertEquals(0, chamber.exhaustPressure());
	}

	@Test
	void aCycleLengthThatIsNotPositiveIsRefused() {
		assertThrows(IllegalArgumentException.class, () -> new Chamber(BORE, 0, 1, 2, 25, 25, 0.5, 0.016, 0.047));
		assertThrows(IllegalArgumentException.class, () -> new Chamber(BORE, -360, 1, 2, 25, 25, 0.5, 0.016, 0.047));
	}

	@Test
	void aSparkFuelNeedsThePlugAndAPlugLightsIt() {
		Tank without = new Tank(FuelSpec.GASOLINE);
		Chamber bare = chamber(BORE, 172, 176, 0.5, without);
		turns(bare, 30);
		assertFalse(bare.fired(), "gasoline will not light by compression alone: " + bare.lastCycle().result);
		Tank with = new Tank(FuelSpec.GASOLINE);
		Chamber plugged = chamber(BORE, 172, 176, 0.5, with);
		plugged.setSparkPlug(true);
		turns(plugged, 30);
		assertTrue(plugged.fired(), "a plug lights it: " + plugged.lastCycle().result);
		plugged.setSparkPlug(false);
		turns(plugged, 30);
		assertFalse(plugged.fired(), "and without it again it does not");
	}

	@Test
	void aPlugOnAChamberThatHasNoSparkAngleDoesNothing() {
		Tank tank = new Tank(FuelSpec.GASOLINE);
		Chamber chamber = chamber(BORE, 172, Double.NaN, 0.5, tank);
		chamber.setSparkPlug(true);
		turns(chamber, 30);
		assertFalse(chamber.fired());
	}

	@Test
	void theFirstShotIsTheFullShotOfTheFuelAndTheThrottleScalesIt() {
		Tank tank = new Tank(FuelSpec.DIESEL);
		Chamber chamber = chamber(BORE, 172, Double.NaN, 0.5, tank);
		turns(chamber, 3);
		assertEquals(0.5 * FuelSpec.DIESEL.injectorFlow(), chamber.lastCycle().fuelInjected, 1e-9);
		Tank half = new Tank(FuelSpec.DIESEL);
		Chamber throttled = chamber(BORE, 172, Double.NaN, 0.5, half);
		throttled.setThrottle(0.5);
		turns(throttled, 3);
		assertEquals(0.25 * FuelSpec.DIESEL.injectorFlow(), throttled.lastCycle().fuelInjected, 1e-9);
		throttled.setThrottle(7);
		turns(throttled, 3);
		assertEquals(0.5 * FuelSpec.DIESEL.injectorFlow(), throttled.lastCycle().fuelInjected, 1e-9, "a throttle past 1 is 1");
	}

	@Test
	void theStepThatInjectsReportsTheFuelItTookAndOtherStepsReportNone() {
		Tank tank = new Tank(FuelSpec.DIESEL);
		Chamber chamber = chamber(BORE, 172, Double.NaN, 0.5, tank);
		double dt = 2d / (4 * 360);
		double total = 0;
		int injecting = 0;
		for (int i = 0; i < 180 * 3; i++) {
			chamber.step(i * 2 % 360, 2, dt);
			if (chamber.fuelUsedLastStep() > 0)
				injecting++;
			total += chamber.fuelUsedLastStep();
		}
		assertEquals(3, injecting, "one shot a turn");
		assertEquals(3 * 0.5 * FuelSpec.DIESEL.injectorFlow(), total, 1e-9);
	}

	@Test
	void theExhaustHeatOfATickIsKeptUntilTheNextTickEndsAndAHotColdBlockBurnsLess() {
		Tank tank = new Tank(FuelSpec.DIESEL);
		Chamber chamber = chamber(BORE, 172, Double.NaN, 0.5, tank);
		turns(chamber, 20);
		assertEquals(0, chamber.exhaustHeatLastTick(), "nothing is reported until a tick is closed");
		chamber.endTick();
		assertTrue(chamber.exhaustHeatLastTick() > 0, "a chamber that has been burning sends heat out of its exhaust");
		chamber.endTick();
		assertEquals(0, chamber.exhaustHeatLastTick(), "and the next tick, with no steps in it, sent none");
		Tank coldTank = new Tank(FuelSpec.DIESEL);
		Chamber cold = chamber(BORE, 172, Double.NaN, 0.5, coldTank);
		cold.setColdness(1);
		Chamber warm = chamber(BORE, 172, Double.NaN, 0.5, new Tank(FuelSpec.DIESEL));
		double coldWork = 0;
		double warmWork = 0;
		double dt = 2d / (4 * 360);
		for (int i = 0; i < 180 * 30; i++) {
			coldWork += cold.step(i * 2 % 360, 2, dt);
			warmWork += warm.step(i * 2 % 360, 2, dt);
		}
		assertTrue(coldWork < warmWork, "a stone cold block quenches some of the burn: " + coldWork + " against " + warmWork);
	}

	@Test
	void whatTheChamberReportsAboutItsLastCycle() {
		Chamber dry = new Chamber(BORE, 360, 172, Double.NaN, 25, 25, 0.5, 0.016, 0.047);
		turns(dry, 5);
		assertEquals(-1, dry.unburnedFraction(), "it took nothing in");
		assertEquals(2 * dry.lastCycle().work, dry.availableWork(), 1e-12, "a dry chamber is not credited with a shot it has no fuel for");
		Tank tank = new Tank(FuelSpec.DIESEL);
		Chamber burning = chamber(BORE, 172, Double.NaN, 0.5, tank);
		turns(burning, 30);
		double unburned = burning.unburnedFraction();
		assertTrue(unburned > 0 && unburned < 1, "it burned some of what it took: " + unburned);
		assertEquals(unburned, burning.lastCycle().unburnedFraction(), 1e-12);
		// Half throttle would do twice as much at full rack, over a 360 degree cycle that is two cycles of the engine's 720
		Chamber lean = chamber(BORE, 172, Double.NaN, 0.1, new Tank(FuelSpec.DIESEL));
		lean.setThrottle(0.2);
		turns(lean, 30);
		double worked = lean.lastCycle().work;
		assertTrue(lean.availableWork() > 2 * worked * 1.1, "at full rack it would do more: " + lean.availableWork() + " against " + 2 * worked);
		assertTrue(lean.availableWork() < 2 * worked * 6, "but not more than the full shot: " + lean.availableWork());
	}

	@Test
	void aRichChamberThrowsOffSootAndTheCountIsEmptiedWhenTaken() {
		Tank tank = new Tank(FuelSpec.DIESEL);
		Chamber chamber = chamber(BORE, 172, Double.NaN, 40, tank);
		turns(chamber, 40);
		double soot = chamber.takeSoot();
		assertTrue(soot > 0, "a shot far past what the air can burn leaves soot: " + soot);
		assertEquals(0, chamber.takeSoot(), "taken once");
	}

	@Test
	void aCopyIsANewChamberOfTheSameShapeAndSettings() {
		Tank tank = new Tank(FuelSpec.GASOLINE);
		Chamber real = chamber(BORE, 172, 176, 0.5, tank);
		real.setSparkPlug(true);
		real.setThrottle(0.5);
		real.setColdness(0.3);
		real.setIntakePressure(1.5);
		real.setIntakeTemperature(1.1);
		real.setExhaustPressure(1.2);
		real.setScavengePressure(1.4);
		turns(real, 5);
		Chamber copy = real.copy(false);
		assertEquals(1.5, copy.intakePressure());
		assertEquals(1.1, copy.intakeTemperature());
		assertEquals(1.2, copy.exhaustPressure());
		turns(copy, 30);
		assertTrue(copy.fired(), "the copy has the plug");
		assertEquals(0.25 * FuelSpec.GASOLINE.injectorFlow(), copy.lastCycle().fuelInjected, 1e-9, "and the throttle");
		double before = tank.amount;
		Chamber unlimited = real.copy(true);
		turns(unlimited, 30);
		assertEquals(before, tank.amount, 0, "an unlimited copy draws nothing from the tank");
		assertTrue(unlimited.fired());
		Chamber dryCopy = new Chamber(BORE, 360, 172, Double.NaN, 25, 25, 0.5, 0.016, 0.047).copy(true);
		turns(dryCopy, 30);
		assertFalse(dryCopy.fired(), "a copy of a chamber with no fuel has none to ask for");
	}

	/** Remembers the angles it is asked about. */
	private static final class Recording implements Chamber.Geometry {
		final java.util.List<Double> volumes = new java.util.ArrayList<>();
		final java.util.List<Double> intakes = new java.util.ArrayList<>();
		final java.util.List<Double> exhausts = new java.util.ArrayList<>();

		@Override
		public double volume(double angle) {
			volumes.add(angle);
			return 1;
		}

		@Override
		public double intakeOpening(double angle) {
			intakes.add(angle);
			return 0;
		}

		@Override
		public double exhaustOpening(double angle) {
			exhausts.add(angle);
			return 0;
		}
	}

	@Test
	void theValvesAreReadAtTheMiddleOfTheStepAndTheVolumeAtItsEnds() {
		Recording geometry = new Recording();
		Chamber chamber = new Chamber(geometry, 360, Double.NaN, Double.NaN, 25, 25, 0.5, 0.016, 0.047);
		geometry.volumes.clear();
		chamber.step(100, 10, 0.001);
		assertEquals(java.util.List.of(100d, 110d), geometry.volumes);
		assertEquals(java.util.List.of(105d), geometry.intakes);
		assertEquals(java.util.List.of(105d), geometry.exhausts);
		geometry.intakes.clear();
		chamber.step(355, 10, 0.001);
		assertEquals(java.util.List.of(0d), geometry.intakes, "the middle of a step across the end of the cycle is wrapped");
	}

	@Test
	void aSparkIsFiredOncePerCycleAndOnlyWhereTheAngleSays() {
		Chamber chamber = chamber(BORE, 172, 176, 0.5, new Tank(FuelSpec.GASOLINE));
		chamber.setSparkPlug(true);
		turns(chamber, 5);
		assertEquals(1, chamber.lastCycle().sparks);
		Chamber late = chamber(BORE, 172, 359, 0.5, new Tank(FuelSpec.GASOLINE));
		late.setSparkPlug(true);
		turns(late, 5);
		assertEquals(1, late.lastCycle().sparks, "a spark at the end of the cycle is still one");
	}

	@Test
	void theFuelsOwnInjectorFlowAndExhaustFactorCount() {
		FuelSpec thin = FuelSpec.ETHANOL;
		assertTrue(thin.injectorFlow() > 1);
		Tank tank = new Tank(thin);
		Chamber chamber = chamber(BORE, 172, 176, 0.2, tank);
		chamber.setSparkPlug(true);
		turns(chamber, 3);
		assertEquals(0.2 * thin.injectorFlow(), chamber.lastCycle().fuelInjected, 1e-9, "a thin fuel needs a bigger shot");
		Chamber plain = chamber(BORE, 172, Double.NaN, 0.5, new Tank(FuelSpec.DIESEL));
		Chamber doubled = chamber(BORE, 172, Double.NaN, 0.5, new Tank(FuelSpec.DIESEL.withExhaustFactor(2)));
		turns(plain, 30);
		turns(doubled, 30);
		plain.endTick();
		doubled.endTick();
		assertEquals(2 * plain.exhaustHeatLastTick(), doubled.exhaustHeatLastTick(), 1e-9);
	}

	@Test
	void whatAvailableWorkGrowsTheLastCycleByIsTheShotTheAirAndTheFuelAllow() {
		// {fuel, shot, throttle, plug, growth expected}: the full shot binds, the air binds (and is not a share of 1), a thin fuel's
		// injector flow binds, and a rich chamber that already burns all its air has none
		Object[][] cases = {
			{ FuelSpec.DIESEL, 0.1, 0.2, false, true }, { FuelSpec.DIESEL, 1.0, 0.03, false, true },
			{ FuelSpec.GASOLINE, 0.3, 1.0, true, false }, { FuelSpec.DIESEL, 0.5, 1.0, false, false } };
		for (Object[] one : cases) {
			FuelSpec fuel = (FuelSpec) one[0];
			double shot = (Double) one[1];
			Chamber chamber = chamber(BORE, 172, 176, shot, new Tank(fuel));
			chamber.setSparkPlug((Boolean) one[3]);
			chamber.setThrottle((Double) one[2]);
			turns(chamber, 30);
			CycleStats last = chamber.lastCycle();
			double airLimit = last.freshAirAtInjection / fuel.airPerMb();
			double full = shot * fuel.injectorFlow();
			double scale = Math.max(1, Math.min(full, airLimit) / last.fuelBurned);
			assertEquals(2 * last.work * scale, chamber.availableWork(), 1e-9, fuel + " " + shot);
			assertEquals((Boolean) one[4], scale > 1.5, "room to grow: " + scale + " for " + fuel + " " + shot);
		}
	}

	@Test
	void whatTheChamberIsToldAboutItselfIsItsOwnSettingsAndPlainDefaults() {
		Chamber chamber = new Chamber(BORE, 360, 172, 176, 25, 25, 0.5, 0.016, 0.047);
		CombustionInputs in = chamber.inputs();
		FuelSpec fuel = FuelSpec.ETHANOL;
		chamber.setIntakePressure(1.8);
		chamber.setColdness(0.4);
		chamber.setThrottle(0.6);
		assertEquals(0.5 * fuel.injectorFlow(), in.usualShot(fuel), 1e-12);
		assertEquals(0.5 * fuel.injectorFlow() * CylinderModel.INJECTOR_CAPACITY, in.injectorLimit(fuel), 1e-12);
		assertEquals(0.6, in.rack());
		assertEquals(1, in.metering());
		assertEquals(1, in.fuelTrim());
		assertEquals(1, in.governor());
		assertEquals(1, in.governedFuel());
		assertEquals(0, in.airMatch());
		assertEquals(0, in.drawSealOil());
		assertEquals(1, in.lightingHeat());
		assertEquals(0.016, in.ignitionDelay());
		assertEquals(0.047, in.burnDuration());
		assertEquals(1.8, in.intakePressure());
		assertEquals(0.4, in.coldness());
		assertEquals(0, in.hotness());
		assertEquals(1, in.ringSeal());
		assertEquals(0, in.rotorEarlyLoss());
		assertEquals(0, in.rotorBoostGain());
		assertFalse(in.ported());
		assertFalse(in.missesSpark(1));
		assertTrue(in.sealFuel() == null);
		assertTrue(in.assist() == InjectorAssist.NONE);
		assertTrue(in.coil() == IgnitionCoil.NONE);
		assertTrue(in.pilotSupply() == FuelSupply.NONE);
		assertTrue(in.wear() == Wear.NONE);
		assertTrue(in.ignition() == IgnitionSource.NONE);
		chamber.setSparkPlug(true);
		assertTrue(in.ignition() == IgnitionSource.UNLIMITED);
		assertTrue(in.fuelSupply() == FuelSupply.NONE);
		in.burned(5);
	}

	@Test
	void theCompressionTemperatureOfACycleIsPinnedForTwoBurnSpeeds() {
		Chamber slow = chamber(BORE, 172, Double.NaN, 0.1, new Tank(FuelSpec.DIESEL));
		slow.setThrottle(0.2);
		Chamber abrupt = new Chamber(BORE, 360, 172, Double.NaN, 25, 25, 0.1, 0.016, 0.0005);
		abrupt.setFuelFeed(new Tank(FuelSpec.DIESEL));
		abrupt.setScavengePressure(1.3);
		abrupt.setThrottle(0.2);
		turns(slow, 30);
		turns(abrupt, 30);
		assertEquals(3.0898145134021244, slow.lastCycle().compressionTemp, 1e-6, "a pinned figure for this bore");
		assertEquals(2.800323621250606, abrupt.lastCycle().compressionTemp, 1e-6, "and for a quick burn");
	}

	@Test
	void aResetForgetsTheGasWaitingInThePorts() {
		Chamber used = chamber(BORE, 172, Double.NaN, 0.5, new Tank(FuelSpec.DIESEL));
		turns(used, 3);
		used.resetGas(100);
		Chamber fresh = chamber(BORE, 172, Double.NaN, 0.5, new Tank(FuelSpec.DIESEL));
		fresh.resetGas(100);
		used.setExhaustPressure(3);
		fresh.setExhaustPressure(3);
		used.setIntakePressure(0.5);
		fresh.setIntakePressure(0.5);
		double dt = 2d / (4 * 360);
		double a = 0;
		double b = 0;
		for (int i = 0; i < 125; i++) {
			a += used.step(100 + i * 2, 2, dt);
			b += fresh.step(100 + i * 2, 2, dt);
		}
		assertEquals(b, a, 1e-9);
	}

	@Test
	void theIgnitionDelayAndTheBurnTimeCountInSeconds() {
		Chamber quick = new Chamber(BORE, 360, 172, Double.NaN, 25, 25, 0.5, 0.016, 0.047);
		quick.setFuelFeed(new Tank(FuelSpec.DIESEL));
		quick.setScavengePressure(1.3);
		Chamber slow = new Chamber(BORE, 360, 172, Double.NaN, 25, 25, 0.5, 1, 0.047);
		slow.setFuelFeed(new Tank(FuelSpec.DIESEL));
		slow.setScavengePressure(1.3);
		turns(quick, 20);
		turns(slow, 20);
		assertTrue(quick.fired());
		assertFalse(slow.fired(), "a second's delay is past the end of the cycle");
		Chamber abrupt = new Chamber(BORE, 360, 172, Double.NaN, 25, 25, 0.5, 0.016, 0.0005);
		abrupt.setFuelFeed(new Tank(FuelSpec.DIESEL));
		abrupt.setScavengePressure(1.3);
		turns(abrupt, 20);
		assertTrue(quick.lastCycle().work < abrupt.lastCycle().work * 0.99,
			"a slower burn does less: " + quick.lastCycle().work + " against " + abrupt.lastCycle().work);
	}

	@Test
	void resettingMidBurnLeavesTheChamberAsNewForTheRestOfTheTurn() {
		Chamber used = chamber(BORE, 172, Double.NaN, 0.5, new Tank(FuelSpec.DIESEL));
		double dt = 2d / (4 * 360);
		for (int i = 0; i < 180 * 3 + 98; i++)
			used.step(i * 2 % 360, 2, dt);
		// 98 steps into the turn is 196 degrees: the shot is burning
		used.resetGas(196);
		Chamber fresh = chamber(BORE, 172, Double.NaN, 0.5, new Tank(FuelSpec.DIESEL));
		fresh.resetGas(196);
		double a = 0;
		double b = 0;
		for (int i = 0; i < 82; i++) {
			a += used.step(196 + i * 2, 2, dt);
			b += fresh.step(196 + i * 2, 2, dt);
		}
		assertEquals(b, a, 1e-9);
	}

	@Test
	void aSourceKeepsTheFeedItIsGivenAndNoneWhenGivenNothing() {
		AbstractTorqueSource source = new AbstractTorqueSource() {
			@Override
			public double advance(double angle, double rotaryAngle, int direction, double delta, double dt) {
				return 0;
			}

			@Override
			public double fuelUsedLastStep() {
				return 0;
			}

			@Override
			public void endTick() {
			}

			@Override
			public double exhaustHeatLastTick() {
				return 0;
			}

			@Override
			public double unburnedFraction() {
				return -1;
			}

			@Override
			public double availableWork() {
				return 0;
			}
		};
		assertTrue(source.fuelFeed() == FuelFeed.NONE, "none until told");
		Tank tank = new Tank(FuelSpec.DIESEL);
		source.setFuelFeed(tank);
		assertTrue(source.fuelFeed() == tank);
		source.setFuelFeed(null);
		assertTrue(source.fuelFeed() == FuelFeed.NONE, "a null feed is none");
		assertEquals(0, FuelFeed.NONE.draw(5));
		assertEquals(0, FuelFeed.NONE.energyPerMb());
		assertTrue(FuelFeed.NONE.fuelId() == null);
	}
}
