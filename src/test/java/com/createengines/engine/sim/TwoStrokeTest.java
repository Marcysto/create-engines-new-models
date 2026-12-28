package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The two two-strokes (3.0): a crankcase engine with both ports in its barrel, and a blown uniflow one with exhaust valves. */
class TwoStrokeTest {

	/** The boost limit a blower is set to unless a test says otherwise. */
	static final double LIMIT = 0.5;

	enum Kind {
		FOUR_STROKE(FuelSpec.DIESEL, 0), CRANKCASE(FuelSpec.PLANT_OIL, 0), UNIFLOW(FuelSpec.DIESEL, LIMIT);

		private final FuelSpec fuel;
		private final double blower;

		Kind(FuelSpec fuel, double blower) {
			this.fuel = fuel;
			this.blower = blower;
		}
	}

	/** A built engine and the fuel it has drawn. */
	static final class Engine {
		final EngineSimulation sim;
		private final double[] drawn;

		private Engine(EngineSimulation sim, double[] drawn) {
			this.sim = sim;
			this.drawn = drawn;
		}

		CylinderModel cylinder() {
			return sim.cylinders()
				.get(0);
		}

		double drawn() {
			return drawn[0];
		}

		/** Turns the crank at {@code rpm} for {@code ticks}. */
		void run(double rpm, int ticks) {
			for (int t = 0; t < ticks; t++)
				sim.tickDriven(EngineSimulation.rpmToOmega(rpm), 1);
		}

		/** How many shots were drawn over {@code ticks} at {@code rpm}. */
		int shotsOver(double rpm, int ticks) {
			double[] count = new double[1];
			FuelSupply tank = cylinder().fuelSupply;
			cylinder().fuelSupply = new FuelSupply() {
				@Override
				public double draw(double mb) {
					count[0]++;
					return tank.draw(mb);
				}

				@Override
				public FuelSpec fuel() {
					return tank.fuel();
				}
			};
			run(rpm, ticks);
			cylinder().fuelSupply = tank;
			return (int) count[0];
		}

		/** Net torque of a whole cycle with the crank held at {@code rpm}, turning {@code direction}. */
		double torque(double rpm, int direction) {
			for (int t = 0; t < 200; t++)
				sim.tickDriven(EngineSimulation.rpmToOmega(rpm), direction);
			return sim.netTorque();
		}

		/**
		 * Whether a stone cold engine that a starter turns for five seconds then runs on by itself, with nothing on it: faster
		 * than the starter turned it, as a heavy crank that only coasts never is. A blower is turned with the crank.
		 */
		boolean startsCold() {
			sim.thermal()
				.setTemperature(0);
			double floor = EngineSimulation.rpmToOmega(48);
			for (int t = 0; t < 100; t++) {
				driveBlowers();
				sim.tickCranked(0, EngineSimulation.rpmToOmega(256), floor, 1);
			}
			for (int t = 0; t < 200; t++) {
				driveBlowers();
				sim.tickFree(0, EngineSimulation.rpmToOmega(256));
			}
			return sim.rpm() > 64;
		}

		private void driveBlowers() {
			for (Supercharger blower : sim.superchargers())
				blower.rpm = sim.rpm();
		}
	}

	static Engine build(Kind kind, FuelSpec fuel, int cylinders) {
		return build(kind, fuel, cylinders, kind.blower);
	}

	static Engine build(Kind kind, FuelSpec fuel, int cylinders, double blowerLimit) {
		return build(kind, CylinderSpec.CRUDE, fuel, cylinders, blowerLimit);
	}

	/**
	 * Cylinders on one crank, evenly spaced, as each kind of engine.
	 *
	 * @param blowerLimit the boost a supercharger on the engine is held to, 0 for no supercharger
	 */
	static Engine build(Kind kind, CylinderSpec spec, FuelSpec fuel, int cylinders, double blowerLimit) {
		Camshaft cam = new Camshaft();
		if (kind == Kind.UNIFLOW)
			cam.ratio = 1;
		double[] drawn = new double[1];
		FuelSupply tank = new FuelSupply() {
			@Override
			public double draw(double mb) {
				drawn[0] += mb;
				return mb;
			}

			@Override
			public FuelSpec fuel() {
				return fuel;
			}
		};
		List<CylinderModel> models = new ArrayList<>();
		for (int i = 0; i < cylinders; i++) {
			CylinderModel model = switch (kind) {
				case FOUR_STROKE -> {
					double fire = i * 720d / cylinders;
					yield new CylinderModel(spec, CamProfile.BASIC, fire % 360, cam, fire / 2);
				}
				case CRANKCASE -> CylinderModel.crankcase(spec, i * 360d / cylinders);
				case UNIFLOW -> CylinderModel.uniflow(spec, i * 360d / cylinders, cam, i * 360d / cylinders);
			};
			model.fuelSupply = tank;
			// Sized by the air, as a tuned engine is: the most a shot can be, held to the mixture by a sensor
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = fuel.needsSpark() ? IgnitionSource.UNLIMITED : IgnitionSource.NONE;
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, cylinders * 0.35 + 1, (cylinders * 2 + 1) * 0.01);
		for (CylinderModel model : models)
			model.resetGas(model.pistonAngle(0, 1));
		if (blowerLimit > 0) {
			Supercharger blower = new Supercharger(models);
			blower.limit = blowerLimit;
			// A held-speed run turns the blower at its design speed, as the balance sweep does
			blower.rpm = Supercharger.DESIGN_RPM;
			sim.addSupercharger(blower);
		}
		return new Engine(sim, drawn);
	}

	@Test
	void aTwoStrokeFiresEveryTurnAndAFourStrokeEveryOther() {
		for (Kind kind : Kind.values()) {
			Engine engine = build(kind, kind.fuel, 1);
			engine.run(128, 40);
			double before = engine.drawn();
			int shots = engine.shotsOver(128, 200);
			double turns = 200 * 128 / 1200d;
			double each = kind == Kind.FOUR_STROKE ? turns / 2 : turns;
			assertEquals(each, shots, 1, kind + " injections in " + turns + " turns");
			CycleStats cycle = engine.cylinder().lastCycle();
			assertTrue(cycle.result.fired(), kind + " " + cycle.result);
			// One cycle holds one shot: a cycle that ran on over two turns would hold two
			assertEquals((engine.drawn() - before) / shots, cycle.fuelInjected, 0.2 * cycle.fuelInjected, kind.name());
		}
	}

	@Test
	void theCycleOfATwoStrokeIsOneTurn() {
		CylinderModel crankcase = CylinderModel.crankcase(CylinderSpec.CRUDE, 0);
		Camshaft cam = new Camshaft();
		CylinderModel uniflow = CylinderModel.uniflow(CylinderSpec.CRUDE, 0, cam, 0);
		for (CylinderModel model : List.of(crankcase, uniflow)) {
			assertEquals(360, model.cycleDegrees(), 0);
			assertEquals(1, model.angleScale(), 0);
			assertFalse(model.sparkOnly(), "a two-stroke can light by compression");
		}
		assertTrue(crankcase.ported());
		assertTrue(crankcase.isTimed());
		assertFalse(uniflow.ported(), "the uniflow engine has a camshaft");
		assertEquals(0, CylinderModel.uniflow(CylinderSpec.CRUDE, 0, null, 0).camCycleAngle(), 0);
		assertFalse(CylinderModel.uniflow(CylinderSpec.CRUDE, 0, null, 0).isTimed());
	}

	@Test
	void theTwoShippedDrivesPushTheAirAsTheyAreBuilt() {
		PortedDrive crankcase = PortedDrive.CRANKCASE;
		PortedDrive uniflow = PortedDrive.uniflow(3.2, 1.15);
		assertEquals(PortedDrive.UNIFLOW, uniflow);
		assertEquals(PortedDrive.CYCLE, uniflow.cycleDegrees(), 0);
		assertEquals(1.43, crankcase.push(1, 0), 1e-12);
		assertEquals(2.86, crankcase.push(2, 1), 1e-12);
		assertEquals(1.15, uniflow.push(1, 1), 1e-12);
		assertEquals(2, uniflow.push(2, 1), 1e-12);
		assertEquals(1, uniflow.push(1, 0.5), 1e-12, "thin air is pushed from where it is");
		assertEquals(crankcase.portFlow(), crankcase.intakeFlow(0), 0);
		assertEquals(0, uniflow.intakeFlow(0), 0);
		assertEquals(uniflow.portFlow(), uniflow.intakeFlow(1), 0);
	}

	@Test
	void aCamshaftLocksAtCrankSpeedForTwoStrokeCylindersOnly() {
		Camshaft plain = new Camshaft();
		plain.ratio = 1;
		new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, plain, 0);
		assertFalse(plain.locksAtCrankSpeed(), "a four-stroke on a 1:1 cam drifts as it always has");
		assertFalse(plain.isPhaseLocked());

		Camshaft cam = new Camshaft();
		CylinderModel uniflow = CylinderModel.uniflow(CylinderSpec.CRUDE, 0, cam, 0);
		assertFalse(uniflow.isTimed(), "geared 1:2, a two-stroke's cam turns half as fast as it should");
		cam.ratio = 1;
		assertTrue(uniflow.isTimed());
		assertTrue(cam.rig().locksAtCrankSpeed(), "a rating's camshaft is geared as the engine needs");
		cam.sync(540);
		assertEquals(180, cam.angle(), 1e-9);
	}

	@Test
	void aTwoStrokeCamIsTimedByItsAngleItselfAndAFourStrokeCamByTwiceIt() {
		Camshaft cam = new Camshaft();
		cam.ratio = 1;
		CylinderModel uniflow = CylinderModel.uniflow(CylinderSpec.CRUDE, 100, cam, 107.5);
		assertEquals(7.5, uniflow.timingError(1), 1e-9);
		assertEquals(107.5, uniflow.firingRotorAngle(), 1e-9);
		// Turning the other way it reaches top dead centre at the mirror angle
		assertEquals(-152.5, uniflow.timingError(-1), 1e-9);

		CylinderModel four = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 100, new Camshaft(), 53.75);
		assertEquals(7.5, four.timingError(1), 1e-9);
		assertEquals(107.5, four.firingRotorAngle(), 1e-9);
	}

	@Test
	void aCrankcaseTwoStrokeFiresAsItsPistonReachesTheTopWhicheverWayItTurns() {
		CylinderModel crankcase = CylinderModel.crankcase(CylinderSpec.CRUDE, 100);
		assertTrue(crankcase.twoStroke());
		assertEquals(100, crankcase.firingRotorAngle(), 1e-9);
		crankcase.setDirection(-1);
		assertEquals(260, crankcase.firingRotorAngle(), 1e-9);
		assertFalse(new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0).twoStroke());
		assertFalse(CylinderModel.rotary(CylinderSpec.ROTARY, CamProfile.ROTARY, 0, 0).twoStroke());
	}

	/** A compression brake opens an exhaust valve, and a crankcase engine's exhaust is a hole in the barrel. */
	@Test
	void aCompressionBrakeWorksABlownTwoStrokeAndNothingOnACrankcaseOne() {
		for (Kind kind : new Kind[] { Kind.CRANKCASE, Kind.UNIFLOW }) {
			double[] work = new double[2];
			for (int braked = 0; braked < 2; braked++) {
				Engine engine = build(kind, kind.fuel, 4);
				for (CylinderModel cylinder : engine.sim.cylinders()) {
					cylinder.rack = 0;
					cylinder.brake = braked;
				}
				engine.run(64, 200);
				for (CylinderModel cylinder : engine.sim.cylinders())
					work[braked] += cylinder.lastCycle().work;
			}
			if (kind == Kind.CRANKCASE)
				assertEquals(work[0], work[1], 0, "no valve to open");
			else
				assertTrue(work[1] < 5 * Math.min(work[0], -1e-9), "braked " + work[1] + " against " + work[0]);
		}
	}

	@Test
	void aSharedLobeFiresEachTwoStrokeAtItsOwnTopDeadCentre() {
		Camshaft cam = new Camshaft();
		cam.ratio = 1;
		CylinderModel follower = CylinderModel.uniflow(CylinderSpec.CRUDE, 90, cam, 0);
		follower.shareLobe(0);
		assertEquals(90, follower.lobeShift(), 1e-9);
		assertEquals(0, follower.timingError(1), 1e-9);
		// Reversed, its top dead centre comes the other way round from the first one's
		follower.setDirection(-1);
		assertEquals(270, follower.lobeShift(), 1e-9);
		assertEquals(0, follower.timingError(-1), 1e-9);
	}

	@Test
	void aCamshaftIsInTimeForWhatItServes() {
		Camshaft plain = new Camshaft();
		new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, plain, 0);
		assertFalse(plain.servesTwoStroke());
		assertTrue(plain.inTime());
		plain.ratio = 1;
		assertFalse(plain.inTime());

		Camshaft ported = new Camshaft();
		CylinderModel.uniflow(CylinderSpec.CRUDE, 0, ported, 0);
		assertTrue(ported.servesTwoStroke());
		assertFalse(ported.inTime(), "half speed is half of what a two-stroke needs");
		ported.ratio = 1;
		assertTrue(ported.inTime());
	}

	@Test
	void aUniflowCamshaftGearedHalfSpeedInjectsEveryOtherTurn() {
		Engine engine = build(Kind.UNIFLOW, FuelSpec.DIESEL, 1);
		engine.cylinder().camshaft().ratio = 0.5;
		engine.run(96, 40);
		assertEquals(200 * 96 / 1200d / 2, engine.shotsOver(96, 200), 1);
	}

	@Test
	void theCrankcaseEngineStartsColdOnPlantOilAlone() {
		Engine engine = build(Kind.CRANKCASE, FuelSpec.PLANT_OIL, 1);
		assertFalse(engine.cylinder().ignition.installed());
		assertTrue(engine.startsCold(), "no plug, no battery and a stone cold block");
	}

	@Test
	void theCrankcaseEngineRunsOnGasolineWithAPlugAndNotWithout() {
		assertTrue(build(Kind.CRANKCASE, FuelSpec.GASOLINE, 1).startsCold());
		Engine unplugged = build(Kind.CRANKCASE, FuelSpec.GASOLINE, 1);
		unplugged.cylinder().ignition = IgnitionSource.NONE;
		assertFalse(unplugged.startsCold());
	}

	@Test
	void theCrankcaseEngineRunsEitherWayRound() {
		double forwards = build(Kind.CRANKCASE, FuelSpec.PLANT_OIL, 1).torque(96, 1);
		double backwards = build(Kind.CRANKCASE, FuelSpec.PLANT_OIL, 1).torque(96, -1);
		assertTrue(forwards > 0);
		assertEquals(forwards, backwards, forwards * 0.01);
	}

	@Test
	void theUniflowEngineDoesNotRunWithoutABlowerAndStartsColdWithOne() {
		Engine bare = build(Kind.UNIFLOW, FuelSpec.DIESEL, 1, 0);
		assertFalse(bare.startsCold(), "nothing moves air through it");
		assertEquals(0, bare.cylinder().lastCycle().freshAirAtInjection, 1e-9);
		assertTrue(build(Kind.UNIFLOW, FuelSpec.DIESEL, 1).startsCold());
	}

	@Test
	void aBlowerScavengesAUniflowEngineEvenWhereTheServerLetsItBoostNothing() {
		boolean induction = Tuning.forcedInduction;
		try {
			Tuning.forcedInduction = false;
			assertTrue(build(Kind.UNIFLOW, FuelSpec.DIESEL, 1).startsCold());
		} finally {
			Tuning.forcedInduction = induction;
		}
	}

	@Test
	void aTurboAloneCannotStartAUniflowEngine() {
		Engine engine = build(Kind.UNIFLOW, FuelSpec.DIESEL, 1, 0);
		engine.sim.addTurbo(new Turbocharger(engine.sim.cylinders(), engine.sim.cylinders(), 1));
		assertFalse(engine.startsCold());
	}

	@Test
	void aUniflowEngineWithNoCamshaftDrawsNothingIn() {
		CylinderModel model = CylinderModel.uniflow(CylinderSpec.CRUDE, 0, null, 0);
		EngineSimulation sim = new EngineSimulation(List.of(model), 1.35, 0.03);
		Supercharger blower = new Supercharger(List.of(model));
		blower.rpm = Supercharger.DESIGN_RPM;
		sim.addSupercharger(blower);
		for (int t = 0; t < 40; t++)
			sim.tickDriven(EngineSimulation.rpmToOmega(96), 1);
		assertEquals(0, model.charge.fresh, 0);
	}

	@Test
	void aBlowerThatStopsTurningStopsScavenging() {
		Engine engine = build(Kind.UNIFLOW, FuelSpec.DIESEL, 1);
		engine.run(96, 5);
		assertEquals(1, engine.cylinder().scavengeDensity, 0);
		engine.sim.superchargers()
			.get(0).rpm = 0;
		engine.run(96, 1);
		assertEquals(0, engine.cylinder().scavengeDensity, 0);
	}

	@Test
	void onlyASparkFuelInACrankcaseEngineLosesPartOfItsShotOutOfThePort() {
		Engine gasoline = build(Kind.CRANKCASE, FuelSpec.GASOLINE, 1);
		gasoline.run(192, 80);
		CycleStats cycle = gasoline.cylinder().lastCycle();
		// 192 RPM is past the speed the port is tuned for, so only the explicit share is lost
		assertEquals(PortedDrive.CRANKCASE.shortCircuit() * cycle.fuelInjected, cycle.fuelShort, 1e-9);
		assertTrue(cycle.unburnedFraction() >= PortedDrive.CRANKCASE.shortCircuit() - 1e-9, "it is soot and pollution");
		assertTrue(cycle.washedFraction() < cycle.unburnedFraction(), "it never touched the oil");
		assertTrue(cycle.chargeUnburnedFraction() < cycle.unburnedFraction(), "and the plug is not judged by it");

		for (Kind kind : Kind.values()) {
			Engine oil = build(kind, kind == Kind.UNIFLOW ? FuelSpec.DIESEL : FuelSpec.PLANT_OIL, 1);
			oil.run(96, 80);
			assertEquals(0, oil.cylinder().lastCycle().fuelShort, 0, kind + " loses no injected oil");
		}
	}

	@Test
	void halfWayToItsTunedSpeedACrankcaseEngineLosesAQuarterMoreOfASparkLitCharge() {
		PortedDrive drive = PortedDrive.CRANKCASE;
		assertEquals(drive.offTune(), drive.offTuneLoss(0), 0);
		assertEquals(0, drive.offTuneLoss(PortedDrive.TUNED_RPM), 0);
		assertEquals(0, drive.offTuneLoss(1000), 0);
		assertEquals(0, PortedDrive.UNIFLOW.offTuneLoss(0), 0);
		Engine engine = build(Kind.CRANKCASE, FuelSpec.GASOLINE, 1);
		engine.run(PortedDrive.TUNED_RPM / 2, 200);
		CycleStats cycle = engine.cylinder().lastCycle();
		double out = drive.shortCircuit();
		double expected = cycle.fuelInjected * (out + (1 - out) * drive.offTune() / 2);
		assertEquals(expected, cycle.fuelShort, 1e-9);
		assertTrue(cycle.fuelBurned + cycle.fuelShort <= cycle.fuelInjected + 1e-9, "what is lost cannot burn too");
	}

	@Test
	void theFuelAPortLetOutIsNotTheFlamesSurplus() {
		double air = 0.5;
		PortedDrive steady = PortedDrive.crankcase(2, 1.43, 0.3, 0, 3);
		CycleStats rich = litButUnburnt(steady, air);
		assertEquals(0.3 * rich.fuelInjected, rich.fuelShort, 1e-12);
		// A rich shot: the flame is late on what there is air for, and the rest is surplus
		assertEquals(air / FuelSpec.GASOLINE.airPerMb(), rich.fuelLate, 1e-12);

		// Standing still and off its tune, half of what stayed is lost as well, and all the rest is late
		CycleStats slow = litButUnburnt(PortedDrive.crankcase(2, 1.43, 0.3, 0.5, 3), air);
		assertEquals(0.5 * 0.7 * slow.fuelInjected, slow.fuelLate, 1e-12);
		assertEquals(slow.fuelInjected, slow.fuelShort + slow.fuelLate, 1e-12);
	}

	/** One crankcase cylinder's shot into {@code air}, sparked and ended before any of it burns. */
	private static CycleStats litButUnburnt(PortedDrive drive, double air) {
		CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.CRANKCASE, 0, null, 0, drive);
		model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
		model.ignition = IgnitionSource.UNLIMITED;
		Charge charge = new Charge();
		charge.moles = 1;
		charge.temperature = 3;
		charge.fresh = air;
		CycleStats stats = new CycleStats();
		Combustion combustion = new Combustion(new CylinderInputs(model), charge, stats, new Soiling());
		combustion.inject();
		combustion.spark();
		combustion.settle();
		return stats;
	}

	@Test
	void thePlugIsJudgedByTheFuelThatStayed() {
		CycleStats cycle = new CycleStats();
		assertEquals(0, cycle.chargeUnburnedFraction(), 0, "no fuel is none unburned");
		cycle.fuelInjected = 10;
		cycle.fuelShort = 3;
		cycle.oilBled = 1;
		cycle.fuelBurned = 4;
		assertEquals(0.5, cycle.chargeUnburnedFraction(), 1e-12);
	}

	@Test
	void theWorkATwoStrokeHasToGiveScalesByTheFuelThatCouldHaveStayedAndBurned() {
		Engine engine = build(Kind.CRANKCASE, FuelSpec.GASOLINE, 1);
		CylinderModel model = engine.cylinder();
		model.airMatch = 0;
		model.metering = 1;
		model.rack = 0.7;
		engine.run(PortedDrive.TUNED_RPM / 2, 200);
		CycleStats cycle = model.lastCycle();
		assertTrue(cycle.result.fired(), cycle.result.name());
		double fullShot = model.usualShot(FuelSpec.GASOLINE) * (1 - PortedDrive.CRANKCASE.offTune() / 2);
		double airLimit = cycle.freshAirAtInjection / FuelSpec.GASOLINE.airPerMb();
		assertTrue(fullShot < airLimit, "the shot sets the figure, not the air: " + fullShot + " " + airLimit);
		double scale = Math.max(1, fullShot / cycle.fuelBurned);
		assertTrue(scale > 1.2, "part of a rack leaves work to be had: " + scale);
		// Two of its cycles to a four-stroke's one
		assertEquals(cycle.work * scale * 2, model.availableWork(), 1e-9);
	}

	@Test
	void aChargeLitByCompressionBurnsSlowlyInACrankcaseEngineAndASparkLitOneDoesNot() {
		PortedDrive usual = PortedDrive.CRANKCASE;
		PortedDrive quick = PortedDrive.crankcase(usual.portFlow(), usual.pumping(), usual.shortCircuit(), usual.offTune(), 1);
		assertTrue(torqueOf(quick, FuelSpec.PLANT_OIL) > torqueOf(usual, FuelSpec.PLANT_OIL) + 0.05,
			"a slow burn costs torque at speed");
		assertEquals(torqueOf(quick, FuelSpec.GASOLINE), torqueOf(usual, FuelSpec.GASOLINE), 1e-9);
	}

	/** One crankcase cylinder driven by {@code drive}, at 128 RPM. */
	private static double torqueOf(PortedDrive drive, FuelSpec fuel) {
		CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.CRANKCASE, 0, null, 0, drive);
		model.fuelSupply = MixtureTest.unlimited(fuel);
		model.metering = 2;
		model.airMatch = 1;
		model.ignition = fuel.needsSpark() ? IgnitionSource.UNLIMITED : IgnitionSource.NONE;
		EngineSimulation sim = new EngineSimulation(List.of(model), 1.35, 0.03);
		model.resetGas(0);
		for (int t = 0; t < 200; t++)
			sim.tickDriven(EngineSimulation.rpmToOmega(128), 1);
		return sim.netTorque();
	}

	@Test
	void aMistimedUniflowLobeCostsTorqueAndTheIntakePortsStayWithThePiston() {
		Engine timed = build(Kind.UNIFLOW, FuelSpec.DIESEL, 1);
		Camshaft cam = new Camshaft();
		cam.ratio = 1;
		CylinderModel late = CylinderModel.uniflow(CylinderSpec.CRUDE, 0, cam, 60);
		late.fuelSupply = timed.cylinder().fuelSupply;
		late.metering = 2;
		late.airMatch = 1;
		EngineSimulation sim = new EngineSimulation(List.of(late), 1.35, 0.03);
		late.resetGas(0);
		Supercharger blower = new Supercharger(List.of(late));
		blower.rpm = Supercharger.DESIGN_RPM;
		sim.addSupercharger(blower);
		for (int t = 0; t < 200; t++)
			sim.tickDriven(EngineSimulation.rpmToOmega(96), 1);
		assertTrue(timed.torque(96, 1) > sim.netTorque() + 0.5, "timed " + timed.torque(96, 1) + " late " + sim.netTorque());
		assertTrue(late.lastCycle().freshAirAtInjection > 0, "the blower still fills it through its ports");
	}

	@Test
	void aCrankcaseEngineBurnsItsOilAndTheOthersKeepIt() {
		assertTrue(CylinderModel.crankcase(CylinderSpec.CRUDE, 0).burntOilParts() > 0);
		assertEquals(0, CylinderModel.uniflow(CylinderSpec.CRUDE, 0, new Camshaft(), 0).burntOilParts(), 0);
		assertEquals(0, new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, null, 0).burntOilParts(), 0);
		assertEquals(0, CylinderModel.rotary(CylinderSpec.ROTARY, CamProfile.ROTARY, 0, 0).burntOilParts(), 0);
	}

	@Test
	void rotorsStillLightByTheSparkAloneAndAFourStrokeByEither() {
		assertTrue(CylinderModel.rotary(CylinderSpec.ROTARY, CamProfile.ROTARY, 0, 0).sparkOnly());
		assertFalse(new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, null, 0).sparkOnly());
	}

	@Test
	void aDynamometerRunCopiesATwoStrokeAndTakesNothingFromIt() {
		for (Kind kind : List.of(Kind.CRANKCASE, Kind.UNIFLOW)) {
			Engine engine = build(kind, kind.fuel, 4);
			double drawn = engine.drawn();
			double[] curve = Dynamometer.torqueCurve(engine.sim);
			assertTrue(Dynamometer.peakTorque(curve, 256) > 0, kind + " is rated");
			assertEquals(drawn, engine.drawn(), 0);
		}
	}

	@Test
	void aRotorIsGivenACycleLongerThanAPistonToSettleOnTheDynamometer() {
		List<CylinderModel> chambers = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			CylinderModel chamber = CylinderModel.rotary(CylinderSpec.ROTARY, CamProfile.ROTARY, 0, i);
			chamber.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			chamber.ignition = IgnitionSource.UNLIMITED;
			chambers.add(chamber);
		}
		EngineSimulation rotor = new EngineSimulation(chambers, 2, 0.05);
		double[] curve = Dynamometer.torqueCurve(rotor);
		double omega = EngineSimulation.rpmToOmega(Dynamometer.speed(3));
		double perTick = Math.toDegrees(omega * EngineSimulation.TICK);
		for (int cycles : new int[] {2, 3}) {
			EngineSimulation rig = Dynamometer.rig(rotor, false);
			for (int t = 0; t < (int) Math.ceil(cycles * 720 / perTick) + 1; t++)
				rig.tickDriven(omega, rotor.direction());
			if (cycles == 3)
				assertEquals(rig.netTorque(), curve[3], 0);
			else
				assertTrue(rig.netTorque() != curve[3], "two cycles read otherwise, so the third is what is measured");
		}
	}
}
