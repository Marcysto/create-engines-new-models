package com.createengines.client.designer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DesignerKeysTest {

	// GLFW's key codes: the unit tests run without LWJGL
	private static final int RIGHT = 262, LEFT = 263, UP = 265, R = 82;

	@Test
	void plusAndMinusZoomWhicheverWayTheyAreTyped() {
		for (char closer : new char[] {'+', '='})
			assertEquals(1, DesignerKeys.zoom(closer));
		for (char further : new char[] {'-', '_'})
			assertEquals(-1, DesignerKeys.zoom(further));
		assertEquals(0, DesignerKeys.zoom('r'));
		assertEquals(0, DesignerKeys.zoom('1'));
	}

	@Test
	void anArrowTurnsTheViewAsADragWould() {
		DesignerCamera keyed = new DesignerCamera(8, 2, 8), dragged = new DesignerCamera(8, 2, 8);
		assertTrue(DesignerKeys.arrow(keyed, RIGHT, false));
		dragged.turn(DesignerKeys.TURN, 0);
		assertEquals(dragged.yaw(), keyed.yaw(), 1e-9);
		assertTrue(DesignerKeys.arrow(keyed, UP, false));
		dragged.turn(0, -DesignerKeys.TURN);
		assertEquals(dragged.pitch(), keyed.pitch(), 1e-9);
		assertEquals(8, keyed.centreX(), 1e-9, "Turning leaves the point looked at");
	}

	@Test
	void shiftAndAnArrowSlideTheViewAndOtherKeysDoNothing() {
		DesignerCamera keyed = new DesignerCamera(8, 2, 8), dragged = new DesignerCamera(8, 2, 8);
		assertTrue(DesignerKeys.arrow(keyed, LEFT, true));
		dragged.pan(-DesignerKeys.SLIDE, 0);
		assertEquals(dragged.centreX(), keyed.centreX(), 1e-9);
		assertEquals(dragged.centreZ(), keyed.centreZ(), 1e-9);
		assertEquals(dragged.yaw(), keyed.yaw(), 1e-9);
		double yaw = keyed.yaw();
		assertFalse(DesignerKeys.arrow(keyed, R, false));
		assertEquals(yaw, keyed.yaw());
	}
}
