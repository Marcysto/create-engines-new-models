package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** The Maker's Plate rating, its classes and its stale stamp ({@link PlateClass}). */
class PlateClassTest {

	/** {@code power.stressPerTorque} as shipped, and the margin an engine is rated under. */
	private static final double SU_PER_TORQUE = 78.7;
	private static final double MARGIN = 0.9;

	/** The figures a plate stamps for an in-line engine, evenly fired, as {@code ProgressionBalanceTest} builds one. */
	static PlateFigures stamp(int cylinders, CylinderSpec spec, FuelSpec fuel, boolean spark, int turbos, boolean intercooler) {
		Camshaft cam = new Camshaft();
		List<CylinderModel> models = new ArrayList<>();
		double step = 720d / cylinders;
		for (int i = 0; i < cylinders; i++) {
			double fire = i * step;
			CylinderModel model = new CylinderModel(spec, CamProfile.BASIC, fire % 360, cam, fire / 2);
			model.fuelSupply = MixtureTest.unlimited(fuel);
			model.metering = 2;
			model.airMatch = 1;
			model.ignition = spark ? IgnitionSource.UNLIMITED : IgnitionSource.NONE;
			models.add(model);
		}
		EngineSimulation sim = new EngineSimulation(models, cylinders * 0.35 + 1, (cylinders * 2 + 1) * 0.01);
		for (CylinderModel model : models)
			model.resetGas(0);
		for (int t = 0; t < turbos; t++)
			sim.addTurbo(new Turbocharger(models, models, 1));
		if (intercooler)
			sim.addIntercooler(new Intercooler(models));
		double[] curve = Dynamometer.torqueCurve(sim);
		float[] rpm = new float[curve.length];
		float[] torque = new float[curve.length];
		for (int i = 0; i < curve.length; i++) {
			rpm[i] = (float) Dynamometer.SPEEDS[i];
			torque[i] = (float) (Math.max(0, curve[i]) * SU_PER_TORQUE * MARGIN);
		}
		return PlateFigures.of(rpm, torque);
	}

	static PlateFigures crudeOne() {
		return stamp(1, CylinderSpec.CRUDE, FuelSpec.PLANT_OIL, false, 0, false);
	}

	static PlateFigures preciseThirtyTwo() {
		return stamp(32, CylinderSpec.build(true, true, true, true), FuelSpec.GASOLINE, true, 2, true);
	}

	@Test
	void theTwoPinsAreWhereTheBlendIsScaledFrom() {
		PlateFigures low = crudeOne();
		PlateFigures high = preciseThirtyTwo();
		double lowBlend = PlateClass.blend(low.peakPower(), low.peakTorque());
		double highBlend = PlateClass.blend(high.peakPower(), high.peakTorque());

		assertEquals(lowBlend, PlateClass.LOW, 1e-6, "one crude cylinder on plant oil pins the bottom");
		assertEquals(highBlend, PlateClass.HIGH, 1e-6, "the precision 32 pins the top");
	}

	@Test
	void aSingleCrudeCylinderRatesTheLowestAndThePrecisionThirtyTwoIsX() {
		assertEquals(PlateClass.MIN_RATING, PlateClass.rating(crudeOne(), 1));
		PlateFigures top = preciseThirtyTwo();
		assertEquals(PlateClass.MAX_RATING, PlateClass.rating(top, 1));
		assertEquals(PlateClass.Tier.X, PlateClass.tier(PlateClass.rating(top, 1)));
	}

	@Test
	void everyRatingLandsInExactlyOneClassAndTheClassesClimb() {
		PlateClass.Tier last = null;
		for (int rating = PlateClass.MIN_RATING; rating <= PlateClass.MAX_RATING; rating++) {
			PlateClass.Tier tier = PlateClass.tier(rating);
			int holding = 0;
			for (PlateClass.Tier each : PlateClass.Tier.values()) {
				int next = each.ordinal() + 1 < PlateClass.Tier.values().length ? PlateClass.Tier.values()[each.ordinal() + 1].from
					: Integer.MAX_VALUE;
				if (rating >= each.from && rating < next)
					holding++;
			}
			assertEquals(1, holding, "rating " + rating + " is in exactly one class");
			assertTrue(last == null || tier.ordinal() >= last.ordinal(), "classes never fall as the rating rises: " + rating);
			last = tier;
		}
		assertEquals(PlateClass.Tier.D, PlateClass.tier(100));
		assertEquals(PlateClass.Tier.S2, PlateClass.tier(998));
		assertEquals(PlateClass.Tier.X, PlateClass.tier(999));
		assertNull(PlateClass.tier(0));
	}

	@Test
	void theRatingIsHeldBetweenItsEndsAndANothingRatesNothing() {
		assertEquals(PlateClass.MAX_RATING, PlateClass.rating(1e12, 1e9));
		assertEquals(PlateClass.MIN_RATING, PlateClass.rating(1e-3, 1e-3));
		assertEquals(0, PlateClass.rating(0, 5));
		assertEquals(0, PlateClass.rating(Double.NaN, 5));
		assertEquals(0, PlateClass.rating(PlateFigures.NONE, 1));
	}

	@Test
	void moreOfEitherNeverLowersTheRating() {
		int base = PlateClass.rating(20000, 100);
		assertTrue(PlateClass.rating(30000, 100) > base);
		assertTrue(PlateClass.rating(20000, 200) > base);
		// Power weighs more than torque
		assertTrue(PlateClass.rating(40000, 100) > PlateClass.rating(20000, 200));
	}

	@Test
	void rpmScaleDoesNotMoveTheRating() {
		// At rpmScale 2 the shaft turns twice as fast with half the torque per RPM, at the same power
		PlateFigures atOne = new PlateFigures(200, 96, 30000, 192);
		PlateFigures atTwo = new PlateFigures(100, 192, 30000, 384);
		assertEquals(PlateClass.rating(atOne, 1), PlateClass.rating(atTwo, 2));
	}

	@Test
	void aStampGoesStaleWhenPowerOrTorqueMovesMoreThanTwoPercentEitherWay() {
		PlateFigures stamped = new PlateFigures(100, 96, 20000, 192);
		assertFalse(PlateClass.stale(stamped, stamped));
		assertFalse(PlateClass.stale(stamped, new PlateFigures(101.9f, 96, 20390, 192)), "a wobble is not a change");
		assertTrue(PlateClass.stale(stamped, new PlateFigures(100, 96, 20500, 192)), "more power");
		assertTrue(PlateClass.stale(stamped, new PlateFigures(100, 96, 19500, 192)), "less power");
		assertTrue(PlateClass.stale(stamped, new PlateFigures(97, 96, 20000, 192)), "less torque");
		assertFalse(PlateClass.stale(PlateFigures.NONE, stamped), "a blank plate has nothing to go stale");
		assertFalse(PlateClass.stale(stamped, PlateFigures.NONE), "an engine that cannot be read leaves the stamp as it is");
	}

	@Test
	void wearDoesNotMoveTheAsNewCurveButAPartDoes() {
		CylinderModel cylinder = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, new Camshaft(), 0);
		cylinder.fuelSupply = MixtureTest.unlimited(FuelSpec.DIESEL);
		cylinder.metering = 2;
		cylinder.airMatch = 1;
		EngineSimulation sim = new EngineSimulation(List.of(cylinder), 1.35, 0.03);
		cylinder.resetGas(0);
		cylinder.wear = Wear.withRod(Wear.of(0, Wear.Gasket.RUBBER, 0, true), Wear.Rod.LIGHT);
		double[] fresh = Dynamometer.asNewTorqueCurve(sim, Dynamometer.DEFAULT_MAX_RPM);
		double[] live = Dynamometer.torqueCurve(sim);
		cylinder.wear = Wear.warped(Wear.withPlug(Wear.withRod(Wear.of(0.8, Wear.Gasket.RUBBER, 0.9, true), Wear.Rod.LIGHT), 0.7));
		sim.thermal()
			.setTemperature(Thermal.HOT);
		sim.setAmbientDensity(0.7);
		double[] worn = Dynamometer.asNewTorqueCurve(sim, Dynamometer.DEFAULT_MAX_RPM);
		double[] wornLive = Dynamometer.torqueCurve(sim);
		double peakFresh = max(fresh);
		assertEquals(peakFresh, max(worn), 1e-9, "worn, hot and high up, the engine as new is the same engine");
		assertTrue(max(wornLive) < 0.95 * max(live), "while what it makes now falls");
		cylinder.wear = Wear.withRod(Wear.of(0, Wear.Gasket.COPPER, 0, true), Wear.Rod.LIGHT);
		assertTrue(Math.abs(max(Dynamometer.asNewTorqueCurve(sim, Dynamometer.DEFAULT_MAX_RPM)) - peakFresh) > 1e-6,
			"a better gasket is a different engine");
	}

	private static double max(double[] values) {
		double best = 0;
		for (double value : values)
			best = Math.max(best, value);
		return best;
	}

	@Test
	void figuresTakenAtAScaleKeepTheirRatingAndStampWhenItChanges() {
		PlateFigures atOne = new PlateFigures(100, 96, 20000, 192);
		PlateFigures atEight = new PlateFigures(12.5f, 768, 20000, 1536).at(8);
		assertEquals(PlateClass.rating(atOne, 1), PlateClass.rating(atEight, 1));
		assertEquals(PlateClass.rating(atOne, 1), PlateClass.rating(atEight, 8));
		// Figures that do not say are read at the scale in force, as before
		assertEquals(PlateClass.rating(atOne, 1), PlateClass.rating(atEight.at(0), 8));
		assertFalse(PlateClass.stale(atEight, atOne.at(1)));
		assertTrue(PlateClass.stale(atEight, atOne.at(0)));
	}
}
