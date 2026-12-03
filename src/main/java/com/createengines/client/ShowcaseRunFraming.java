package com.createengines.client;

/**
 * Where the trailer's camera stands to compose a shot: given the box round the subject and the direction it is seen from, the
 * nearest place from which the whole box lies inside the frame's safe area, centred. The safe area is what is left of a 16:9
 * frame once tools/trailer/post.py has drawn its 2.2:1 letterbox and put a caption along the bottom, so the subject sits a
 * little above the middle. Plain arithmetic with no Minecraft in it, so it is tested without the game.
 */
public final class ShowcaseRunFraming {

	/**
	 * The vertical field of view the trailer is filmed with unless a shot names its own lens ({@code ShowcaseRunShots.LENSES}), in
	 * degrees (the run fixes it, so the sums here hold).
	 */
	public static final double FOV = 60;
	/** The frame's shape. */
	public static final double ASPECT = 16.0 / 9.0;
	/** Half the safe area's width, in the frame's own units (1 is the edge of the screen). */
	public static final double SAFE_HALF_WIDTH = 0.84;
	/** Half the safe area's height, and how far its middle is above the middle of the frame. */
	public static final double SAFE_HALF_HEIGHT = 0.62;
	public static final double SAFE_RAISE = 0.08;

	/**
	 * Where in the 16:9 frame a subject may lie, in the frame's own units (1 is the edge of the screen): half the area's width
	 * and height, and how far its middle is above the frame's.
	 */
	public record Safe(double halfWidth, double halfHeight, double raise) {

		/** The 16:9 cuts: inside the letterbox, clear of the caption. */
		public static final Safe WIDE = new Safe(SAFE_HALF_WIDTH, SAFE_HALF_HEIGHT, SAFE_RAISE);
		/**
		 * The vertical cut's own shots, which it crops to a 9:16 window in the middle of the frame (608 of 1920 pixels across,
		 * 0.317 of the half width; a little inside that): the subject stands in the window's upper part, from 8% to 58% of the
		 * way down, above the big words (from about 60%) and the app's description (from 72%).
		 */
		public static final Safe TALL = new Safe(0.29, 0.5, 0.34);
	}

	/** A box round a subject, in blocks. */
	public record Box(double x0, double y0, double z0, double x1, double y1, double z1) {
	}

	/** The camera's eye and the point in the middle of its view. */
	public record Placing(double eyeX, double eyeY, double eyeZ, double aimX, double aimY, double aimZ) {
	}

	private ShowcaseRunFraming() {
	}

	/**
	 * Places the camera, through the trailer's usual lens.
	 *
	 * @param box   what must be in the frame
	 * @param yaw   the side it is seen from, in degrees: 0 is from the north, 90 from the east
	 * @param pitch how far above it the camera is, in degrees
	 * @param fill  how much of the safe area the box takes up: 1 touches its edge, less stands further back
	 */
	public static Placing place(Box box, double yaw, double pitch, double fill) {
		return place(box, yaw, pitch, fill, FOV);
	}

	/** Places the camera through a lens of {@code fov} degrees, measured top to bottom. */
	public static Placing place(Box box, double yaw, double pitch, double fill, double fov) {
		return at(box, yaw, pitch, distance(box, yaw, pitch, fill, fov), fov);
	}

	/** Places the camera through a lens of {@code fov} degrees for a frame whose subject must lie in {@code safe}. */
	public static Placing place(Box box, double yaw, double pitch, double fill, double fov, Safe safe) {
		return at(box, yaw, pitch, distance(box, yaw, pitch, fill, fov, safe), fov, safe);
	}

	/**
	 * How far from the box's middle the camera stands for the box to take up {@code fill} of the safe area through a lens of
	 * {@code fov} degrees: the nearest distance at which no corner of it leaves the safe area.
	 */
	public static double distance(Box box, double yaw, double pitch, double fill, double fov) {
		return distance(box, yaw, pitch, fill, fov, Safe.WIDE);
	}

	/** {@link #distance(Box, double, double, double, double)} for a frame whose subject must lie in {@code safe}. */
	public static double distance(Box box, double yaw, double pitch, double fill, double fov, Safe safe) {
		double[][] axes = axes(yaw, pitch);
		double[] back = axes[0];
		double[] right = axes[1];
		double[] up = axes[2];
		double tanUp = Math.tan(Math.toRadians(fov / 2));
		double tanAcross = tanUp * ASPECT;
		double halfWidth = safe.halfWidth() * fill;
		double halfHeight = safe.halfHeight() * fill;
		double cx = (box.x0() + box.x1()) / 2;
		double cy = (box.y0() + box.y1()) / 2;
		double cz = (box.z0() + box.z1()) / 2;
		double distance = 0;
		for (int corner = 0; corner < 8; corner++) {
			double[] q = { ((corner & 1) == 0 ? box.x0() : box.x1()) - cx, ((corner & 2) == 0 ? box.y0() : box.y1()) - cy,
				((corner & 4) == 0 ? box.z0() : box.z1()) - cz };
			double across = dot(q, right);
			double high = dot(q, up);
			// How far past the box's middle the corner is, seen from the camera
			double deeper = -dot(q, back);
			distance = Math.max(distance, Math.abs(across) / (halfWidth * tanAcross) - deeper);
			// The camera is dropped by SAFE_RAISE of the half frame at the subject's distance, which lifts the subject in it
			distance = Math.max(distance, (high / tanUp - (safe.raise() + halfHeight) * deeper) / halfHeight);
			distance = Math.max(distance, (-high / tanUp + (safe.raise() - halfHeight) * deeper) / halfHeight);
		}
		return distance;
	}

	/**
	 * The camera {@code distance} from the box's middle, seen from {@code yaw} and {@code pitch}, aimed a little below the middle
	 * so the box sits in the safe area's middle, which is above the frame's.
	 */
	public static Placing at(Box box, double yaw, double pitch, double distance, double fov) {
		return at(box, yaw, pitch, distance, fov, Safe.WIDE);
	}

	/** {@link #at(Box, double, double, double, double)} for a frame whose subject lies in {@code safe}. */
	public static Placing at(Box box, double yaw, double pitch, double distance, double fov, Safe safe) {
		double[][] axes = axes(yaw, pitch);
		double[] back = axes[0];
		double[] up = axes[2];
		double drop = safe.raise() * distance * Math.tan(Math.toRadians(fov / 2));
		double ax = (box.x0() + box.x1()) / 2 - up[0] * drop;
		double ay = (box.y0() + box.y1()) / 2 - up[1] * drop;
		double az = (box.z0() + box.z1()) / 2 - up[2] * drop;
		return new Placing(ax + back[0] * distance, ay + back[1] * distance, az + back[2] * distance, ax, ay, az);
	}

	/** From the subject to the camera, and the camera's own right and up. */
	private static double[][] axes(double yaw, double pitch) {
		double a = Math.toRadians(yaw);
		double p = Math.toRadians(pitch);
		double sin = Math.sin(a);
		double cos = Math.cos(a);
		return new double[][] { { sin * Math.cos(p), Math.sin(p), -cos * Math.cos(p) }, { -cos, 0, -sin },
			{ -sin * Math.sin(p), Math.cos(p), cos * Math.sin(p) } };
	}

	/** The box {@code t} of the way (0 to 1) from one box to another, corner by corner. */
	public static Box between(Box from, Box to, double t) {
		return new Box(mix(from.x0(), to.x0(), t), mix(from.y0(), to.y0(), t), mix(from.z0(), to.z0(), t),
			mix(from.x1(), to.x1(), t), mix(from.y1(), to.y1(), t), mix(from.z1(), to.z1(), t));
	}

	private static double mix(double a, double b, double t) {
		return a + (b - a) * t;
	}

	/**
	 * Places the camera a set {@code distance} from the middle of the box, looking straight at it, so that point is under the
	 * crosshair: for a shot that reads a block through goggles, which only reach so far.
	 */
	public static Placing atDistance(Box box, double yaw, double pitch, double distance) {
		double a = Math.toRadians(yaw);
		double p = Math.toRadians(pitch);
		double x = (box.x0() + box.x1()) / 2;
		double y = (box.y0() + box.y1()) / 2;
		double z = (box.z0() + box.z1()) / 2;
		return new Placing(x + Math.sin(a) * Math.cos(p) * distance, y + Math.sin(p) * distance,
			z - Math.cos(a) * Math.cos(p) * distance, x, y, z);
	}

	private static double dot(double[] a, double[] b) {
		return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
	}
}
