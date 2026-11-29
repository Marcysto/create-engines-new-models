package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.createengines.engine.topology.PrecisionParts;

import org.junit.jupiter.api.Test;

/**
 * The lightweight and precision rotors, and what every rotor that is a choice does for a turbo and a heat exchanger. The stock
 * rotor stays exactly as it was. The figures are printed, so a retune shows what it moved.
 */
class RotorVariantTest {

	private static final int STOCK = PrecisionParts.INJECTOR;
	private static final int LIGHT = STOCK | PrecisionParts.LIGHTWEIGHT_ROTOR;
	private static final int PRECISION = STOCK | PrecisionParts.PRECISION_ROTOR;
	private static final int HIGH = STOCK | PrecisionParts.HIGH_COMPRESSION;
	private static final int LOW = STOCK | PrecisionParts.LOW_COMPRESSION;
	private static final int[] CHOICES = {LIGHT, PRECISION, HIGH, LOW};

	private static List<CylinderModel> chambers(int parts) {
		Camshaft eccentric = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		for (int chamber = 0; chamber < 3; chamber++) {
			CylinderModel model = CylinderModel.rotary(PrecisionParts.rotarySpec(parts), CamProfiles.rotary(), 0, chamber);
			model.fuelSupply = MixtureTest.unlimited(FuelSpec.GASOLINE);
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = IgnitionSource.UNLIMITED;
			PrecisionParts.fitRotor(model, parts);
			models.add(model);
		}
		return models;
	}

	private static EngineSimulation engine(List<CylinderModel> models) {
		double inertia = 0.5;
		for (CylinderModel model : models)
			inertia += model.spec.inertia() / 3;
		return new EngineSimulation(models, inertia, 0.05);
	}

	private static double[] curve(int parts) {
		return Dynamometer.torqueCurve(engine(chambers(parts)));
	}

	private static double peak(int parts) {
		double[] torque = curve(parts);
		double best = 0;
		for (int i = 0; i < torque.length; i++)
			best = Math.max(best, torque[i] * Dynamometer.SPEEDS[i]);
		assertTrue(Double.isFinite(best) && best > 0, "a rotor makes finite power: " + best);
		return best;
	}

	/** Boost after {@code ticks} at 256 RPM with one turbo, from a wheel at rest. */
	private static double boostAfter(int parts, int ticks) {
		List<CylinderModel> models = chambers(parts);
		EngineSimulation sim = engine(models);
		Turbocharger turbo = new Turbocharger(models, models, 1);
		turbo.limit = 3;
		sim.addTurbo(turbo);
		double omega = EngineSimulation.rpmToOmega(256);
		sim.restore(0, omega, 1);
		for (int i = 0; i < ticks; i++)
			sim.tickFree(0, omega);
		assertTrue(Double.isFinite(turbo.boost()));
		return turbo.boost();
	}

	/** Ticks an unloaded engine takes from 96 to 192 RPM. */
	private static int ticksToRev(int parts) {
		EngineSimulation sim = engine(chambers(parts));
		sim.restore(0, EngineSimulation.rpmToOmega(96), 1);
		for (int i = 1; i <= 2000; i++) {
			sim.tickFree(0, EngineSimulation.rpmToOmega(256));
			if (sim.rpm() >= 192)
				return i;
		}
		throw new AssertionError("never reached 192 RPM, at " + sim.rpm());
	}

	@Test
	void theStockRotorIsExactlyAsBefore() {
		assertEquals(CylinderSpec.ROTARY, PrecisionParts.rotarySpec(0));
		assertEquals(CylinderSpec.buildRotary(true), PrecisionParts.rotarySpec(STOCK));
		assertNull(PrecisionParts.rotor(STOCK));
		assertEquals(1.0, PrecisionParts.rotorExhaustEnergy(0));
		assertEquals(1.0, PrecisionParts.rotorExhaustEnergy(PrecisionParts.ALL));
	}

	@Test
	void theLightweightRotorMovesOnlyInertia() {
		CylinderSpec stock = PrecisionParts.rotarySpec(STOCK);
		CylinderSpec light = PrecisionParts.rotarySpec(LIGHT);
		assertEquals(new CylinderSpec(stock.compressionRatio(), stock.rodRatio(), stock.intakeFlow(), stock.exhaustFlow(),
			stock.maxFuelPerShot(), stock.ignitionDelay(), stock.burnDuration(), stock.frictionStatic(), stock.frictionViscous(),
			stock.inertia() * CylinderSpec.PRECISION_PISTON_INERTIA, stock.displacement(), stock.injectorFlow()), light);
	}

	@Test
	void thePrecisionRotorMovesInertiaAndDragOnly() {
		CylinderSpec stock = PrecisionParts.rotarySpec(STOCK);
		CylinderSpec precision = PrecisionParts.rotarySpec(PRECISION);
		assertEquals(new CylinderSpec(stock.compressionRatio(), stock.rodRatio(), stock.intakeFlow(), stock.exhaustFlow(),
			stock.maxFuelPerShot(), stock.ignitionDelay(), stock.burnDuration(),
			stock.frictionStatic() * CylinderSpec.PRECISION_PISTON_STATIC,
			stock.frictionViscous() * CylinderSpec.PRECISION_PISTON_VISCOUS,
			stock.inertia() * CylinderSpec.PRECISION_PISTON_INERTIA, stock.displacement(), stock.injectorFlow()), precision);
		assertEquals(0.0, PrecisionParts.rotorEarlyLoss(PRECISION));
		assertEquals(0.0, PrecisionParts.rotorBoostGain(PRECISION));
	}

	@Test
	void theCompressionRotorsStillTakeOnlyCompression() {
		CylinderSpec stock = PrecisionParts.rotarySpec(STOCK);
		for (int parts : new int[] {HIGH, LOW}) {
			CylinderSpec other = PrecisionParts.rotarySpec(parts);
			assertEquals(stock.inertia(), other.inertia());
			assertEquals(stock.frictionStatic(), other.frictionStatic());
			assertEquals(stock.frictionViscous(), other.frictionViscous());
		}
	}

	@Test
	void theRotorPartsChangeNothingInACylinder() {
		for (int parts = 0; parts <= PrecisionParts.ALL; parts++)
			assertEquals(PrecisionParts.spec(parts), PrecisionParts.spec(parts | PrecisionParts.PRECISION_ROTOR));
	}

	@Test
	void aLighterRotorRevsSooner() {
		int stock = ticksToRev(STOCK);
		assertTrue(ticksToRev(LIGHT) < stock, "lightweight " + ticksToRev(LIGHT) + " against " + stock);
		assertTrue(ticksToRev(PRECISION) <= ticksToRev(LIGHT), "precision revs no slower than lightweight");
	}

	@Test
	void thePrecisionRotorMakesMorePowerThanStockAndLightweight() {
		assertTrue(peak(PRECISION) > peak(STOCK) * 1.005);
		assertEquals(peak(STOCK), peak(LIGHT), peak(STOCK) * 0.005);
	}

	@Test
	void everyChosenRotorSendsMoreHeatOutAndACopyKeepsIt() {
		for (int parts : CHOICES) {
			assertEquals(CylinderSpec.ROTOR_EXHAUST_ENERGY, PrecisionParts.rotorExhaustEnergy(parts), 1e-12);
			CylinderModel model = chambers(parts).get(0);
			assertEquals(model.exhaustEnergy, model.copyOnto(new Camshaft()).exhaustEnergy);
		}
		List<CylinderModel> plain = chambers(LIGHT);
		List<CylinderModel> hot = chambers(LIGHT);
		for (CylinderModel model : plain)
			model.exhaustEnergy = 1;
		double[] heat = new double[2];
		int i = 0;
		for (List<CylinderModel> models : List.of(plain, hot)) {
			EngineSimulation sim = engine(models);
			double omega = EngineSimulation.rpmToOmega(128);
			sim.restore(0, omega, 1);
			for (int tick = 0; tick < 100; tick++) {
				sim.tickFree(0, omega);
				for (CylinderModel model : models)
					heat[i] += model.exhaustHeatLastTick();
			}
			i++;
		}
		assertTrue(heat[0] > 0);
		assertEquals(heat[0] * CylinderSpec.ROTOR_EXHAUST_ENERGY, heat[1], heat[0] * 1e-9);
	}

	@Test
	void aTurboSpoolsSoonerOnAChosenRotor() {
		double stock = boostAfter(STOCK, 40);
		assertTrue(boostAfter(LIGHT, 40) > stock, "lightweight " + boostAfter(LIGHT, 40) + " against " + stock);
		assertTrue(boostAfter(PRECISION, 40) > stock);
	}

	@Test
	void printTheDynoTable() throws java.io.IOException {
		StringBuilder table = new StringBuilder("Rotors against the stock rotor (one rotor, precision injector, gasoline)\n");
		double stockPeak = peak(STOCK);
		for (Object[] row : new Object[][] {{"stock", STOCK}, {"lightweight", LIGHT}, {"precision", PRECISION}, {"high", HIGH}, {"low", LOW}}) {
			int parts = (Integer) row[1];
			table.append(String.format(Locale.ROOT, "%-12s peak %+.1f%%, 96 to 192 RPM %d ticks, turbo boost after 2 s %.3f, after 10 s %.3f%n",
				row[0], 100 * (peak(parts) / stockPeak - 1), ticksToRev(parts), boostAfter(parts, 40), boostAfter(parts, 200)));
		}
		System.out.println(table);
		java.nio.file.Files.createDirectories(java.nio.file.Path.of("build/art"));
		java.nio.file.Files.writeString(java.nio.file.Path.of("build/art/rotors.txt"), table);
	}
}
