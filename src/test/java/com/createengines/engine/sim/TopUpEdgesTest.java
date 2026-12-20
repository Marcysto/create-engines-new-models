package com.createengines.engine.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The top-up a throttle opened further gives trapped air, at its edges, called directly with chosen numbers. */
class TopUpEdgesTest {

	/** A closed-intake angle between the intake closing (220) and the spark (350) of {@link CamProfile#BASIC}. */
	private static final double MID = 300;

	@BeforeEach
	@AfterEach
	void reset() {
		Tuning.reset();
	}

	private static void set(CylinderModel model, String name, double value) throws ReflectiveOperationException {
		Field field = CylinderModel.class.getDeclaredField(name);
		field.setAccessible(true);
		field.setDouble(model, value);
	}

	/** Runs the top-up on a cylinder holding {@code moles} (fresh share {@code fresh}); returns it afterwards. */
	private static CylinderModel topUp(double mid, double intakeFactor, double governor, IgnitionSource ignition, double airDrawnWith,
		double molesDrawn, double pressureDrawn, double moles, double fresh, double manifold) throws ReflectiveOperationException {
		CylinderModel model = new CylinderModel(CylinderSpec.CRUDE, CamProfile.BASIC, 0, null, 0);
		model.ignition = ignition;
		model.governor = governor;
		model.intakeFactor = intakeFactor;
		set(model, "airDrawnWith", airDrawnWith);
		set(model, "molesDrawn", molesDrawn);
		set(model, "pressureDrawn", pressureDrawn);
		model.charge.moles = moles;
		model.charge.temperature = 300;
		model.charge.fresh = fresh;
		Method method = CylinderModel.class.getDeclaredMethod("topUp", double.class, double.class, double.class);
		method.setAccessible(true);
		method.invoke(model, mid, 1d, manifold);
		return model;
	}

	@Test
	void aGovernedSparkEngineIsToppedUpToItsThrottleTimesTheGovernor() throws Exception {
		// governor 0 leaves the intake at the governor's least opening, 0.03; drawn at 0.02, so a half more
		CylinderModel model = topUp(MID, 1, 0, IgnitionSource.UNLIMITED, 0.02, 10, 1, 1, 0.5, 1);
		assertEquals(0.03, Governor.opening(0), 1e-12);
		assertEquals(1.5, model.charge.moles, 1e-9);
		assertEquals(2d / 3, model.charge.fresh, 1e-9);
	}

	@Test
	void aCompressionEngineIsNotGoverned() throws Exception {
		CylinderModel model = topUp(MID, 0.5, 0, IgnitionSource.NONE, 0.25, 10, 1, 1, 1, 1);
		assertEquals(2, model.charge.moles, 1e-9);
	}

	@Test
	void theTopUpStopsWhereTheIntakeWouldHaveFilledItToTheHeldMoles() throws Exception {
		// Drawn to 2 moles at pressure 1; holds 1.5 now, the room is 0.5 though the opening asks for 13.5 more
		CylinderModel model = topUp(MID, 1, 1, IgnitionSource.NONE, 0.1, 2, 1, 1.5, 1, 1);
		assertEquals(2, model.charge.moles, 1e-9);
	}

	@Test
	void aHigherManifoldPressureMakesMoreRoom() throws Exception {
		CylinderModel model = topUp(MID, 1, 1, IgnitionSource.NONE, 0.1, 2, 1, 1.5, 1, 2);
		assertEquals(4, model.charge.moles, 1e-9);
	}

	@Test
	void airDrawnAtNoPressureLeavesNoRoom() throws Exception {
		CylinderModel model = topUp(MID, 1, 1, IgnitionSource.NONE, 0.1, 2, 0, 1.5, 1, 1);
		assertEquals(1.5, model.charge.moles, 1e-12);
	}

	@Test
	void anEmptyCylinderStaysEmptyAndItsFreshShareIsAShare() throws Exception {
		CylinderModel model = topUp(MID, 1, 1, IgnitionSource.NONE, 0.1, 2, 1, 0, 0.5, 1);
		assertEquals(0, model.charge.moles, 0);
		assertEquals(0.5, model.charge.fresh, 0);
	}

	@Test
	void theIntakeClosingAngleItselfStillTopsUp() throws Exception {
		CylinderModel model = topUp(CamProfile.BASIC.intakeClose(), 1, 1, IgnitionSource.NONE, 0.5, 10, 1, 1, 1, 1);
		assertEquals(2, model.charge.moles, 1e-9);
	}

	@Test
	void theSparkAngleItselfDoesNot() throws Exception {
		CylinderModel model = topUp(CamProfile.BASIC.spark(), 1, 1, IgnitionSource.NONE, 0.5, 10, 1, 1, 1, 1);
		assertEquals(1, model.charge.moles, 0);
	}

	@Test
	void nothingDrawnYetCannotBeToppedUp() throws Exception {
		CylinderModel model = topUp(MID, 1, 1, IgnitionSource.NONE, 0, 10, 1, 1, 1, 1);
		assertEquals(1, model.charge.moles, 0);
	}
}
