package com.createengines.client.designer;

import org.lwjgl.glfw.GLFW;

/**
 * The designer's keys for moving the view. Zoom goes by the character typed and not by the key, so that + and - are where the
 * player's own keyboard has them; the number pad's type the same characters.
 */
final class DesignerKeys {

	/** Pixels of mouse drag one press of an arrow is worth: turning, degrees; sliding, pixels. */
	static final double TURN = 15, SLIDE = 16;

	private DesignerKeys() {
	}

	/** Notches of the wheel a typed character is worth: 1 closer, -1 further, or 0 for any other. */
	static int zoom(char typed) {
		return switch (typed) {
			// = shares its key with + on many keyboards, so neither needs Shift
			case '+', '=' -> 1;
			case '-', '_' -> -1;
			default -> 0;
		};
	}

	/**
	 * An arrow turns the view, or with Shift slides it, the way dragging the mouse that way would.
	 *
	 * @return whether the key was an arrow
	 */
	static boolean arrow(DesignerCamera camera, int key, boolean shift) {
		int across = key == GLFW.GLFW_KEY_RIGHT ? 1 : key == GLFW.GLFW_KEY_LEFT ? -1 : 0;
		int down = key == GLFW.GLFW_KEY_DOWN ? 1 : key == GLFW.GLFW_KEY_UP ? -1 : 0;
		if (across == 0 && down == 0)
			return false;
		if (shift)
			camera.pan(across * SLIDE, down * SLIDE);
		else
			camera.turn(across * TURN, down * TURN);
		return true;
	}
}
