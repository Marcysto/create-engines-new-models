package com.createengines.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.content.pack.PackSize;
import com.createengines.engine.sim.CylinderSpec;
import com.createengines.engine.sim.Radiator;

/** A packed engine's size as the cylinders and radiators see it (benchtop designer, docs/ROADMAP-3.0.md). */
class EngineScaleTest {

	/** Radiators that remember what they were told. */
	private static final class Recording implements Radiator.Supply {
		double shed;
		double boiled;

		@Override
		public int count() {
			return 2;
		}

		@Override
		public double quality(int i) {
			return i == 0 ? 1 : 0;
		}

		@Override
		public double airflow(int i) {
			return 1.5;
		}

		@Override
		public void ran(int i, double shed, double boiled) {
			this.shed = shed;
			this.boiled = boiled;
		}
	}

	@Test
	void fullSizeChangesNothingAndHandsBackWhatItWasGiven() {
		CylinderSpec spec = CylinderSpec.CRUDE;
		Recording radiators = new Recording();
		assertSame(spec, EngineScale.FULL.apply(spec));
		assertSame(radiators, EngineScale.FULL.cool(radiators));
		assertTrue(EngineScale.FULL.isFull());
	}

	@Test
	void aSizeScalesSweptVolumeShotAndFrictionAndLeavesTheRest() {
		EngineScale scale = new EngineScale(0.5, 0.6, 0.4);
		CylinderSpec spec = CylinderSpec.CRUDE;
		CylinderSpec scaled = scale.apply(spec);
		assertEquals(spec.displacement() * 0.5, scaled.displacement(), 1e-12);
		assertEquals(spec.maxFuelPerShot() * 0.5, scaled.maxFuelPerShot(), 1e-12);
		assertEquals(spec.frictionStatic() * 0.6, scaled.frictionStatic(), 1e-12);
		assertEquals(spec.frictionViscous() * 0.6, scaled.frictionViscous(), 1e-12);
		assertEquals(spec.compressionRatio(), scaled.compressionRatio(), 1e-12);
		assertEquals(spec.inertia(), scaled.inertia(), 1e-12);
		assertEquals(spec.intakeFlow(), scaled.intakeFlow(), 1e-12);
	}

	@Test
	void coolingScalesQualityAndTellsTheRadiatorWhatItShedAgainstItsOwnHeat() {
		Recording radiators = new Recording();
		Radiator.Supply cooled = new EngineScale(1, 1, 0.25).cool(radiators);
		assertNotSame(radiators, cooled);
		assertEquals(2, cooled.count());
		assertEquals(0.25, cooled.quality(0), 1e-12);
		assertEquals(0, cooled.quality(1), 0, "An empty radiator stays empty");
		assertEquals(1.5, cooled.airflow(0), 0);

		// Shedding is linear in quality, so a quarter of the quality sheds a quarter of the heat
		double full = Radiator.shed(100, 1, 1.5);
		assertEquals(full * 0.25, Radiator.shed(100, cooled.quality(0), 1.5), 1e-9);

		// Boiling divides by quality: the radiator is told the boil of the heat it really shed, not four times that
		double t = 130;
		double shed = Radiator.shed(t, cooled.quality(0), 1.5);
		double boiled = Radiator.boiled(t, shed, cooled.quality(0), 1);
		cooled.ran(0, shed, boiled);
		assertEquals(shed, radiators.shed, 0);
		assertEquals(Radiator.boiled(t, shed, 1, 1), radiators.boiled, 1e-9,
			"Per unit of heat shed, a small radiator boils what a full one does");
	}

	@Test
	void everySizeOfAPackIsAValidScaleThatShrinksWithSize() {
		EngineScale previous = EngineScale.FULL;
		for (PackSize size : PackSize.values()) {
			EngineScale scale = size.scale();
			assertTrue(scale.output() < previous.output(), size + " makes less than the size above it");
			assertTrue(scale.cooling() < previous.cooling(), size + " sheds less than the size above it");
			assertEquals(size.output(), scale.output(), 0);
			assertEquals(size.cooling(), scale.cooling(), 0);
			assertEquals(size.output() * size.fuel(), scale.friction(), 1e-12);
			previous = scale;
		}
	}

	@Test
	void aScaleOutsideWhatAnEngineCanBeIsRefused() {
		assertThrows(IllegalArgumentException.class, () -> new EngineScale(0, 1, 1));
		assertThrows(IllegalArgumentException.class, () -> new EngineScale(1.5, 1, 1));
		assertThrows(IllegalArgumentException.class, () -> new EngineScale(0.5, 0, 1));
		assertThrows(IllegalArgumentException.class, () -> new EngineScale(0.5, 1, 0));
		assertThrows(IllegalArgumentException.class, () -> new EngineScale(0.5, 1, 2));
		assertThrows(IllegalArgumentException.class, () -> new EngineScale(Double.NaN, 1, 1));
	}
}
