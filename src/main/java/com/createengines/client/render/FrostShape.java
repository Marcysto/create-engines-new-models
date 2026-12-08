package com.createengines.client.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The boxes frost is drawn on, in block coordinates relative to the block's corner, each a little outside the part it
 * covers. Pure geometry with its own {@link Face}s (in Minecraft's direction order), so it is tested without a game.
 */
public final class FrostShape {

	/** Frost stands this far off a surface, so it does not fight its faces. */
	public static final double LIFT = 0.012;
	/** A Create fluid pipe's body runs from 4 to 12 pixels across. */
	public static final double PIPE_LOW = 4 / 16.0, PIPE_HIGH = 12 / 16.0;
	public static final int ALL = 0b111111;

	/** A box face, in the order of Minecraft's {@code Direction}: axis 0 is x, 1 is y, 2 is z. */
	public enum Face {
		DOWN(1, false), UP(1, true), NORTH(2, false), SOUTH(2, true), WEST(0, false), EAST(0, true);

		public final int axis;
		public final boolean positive;

		Face(int axis, boolean positive) {
			this.axis = axis;
			this.positive = positive;
		}

		public Face opposite() {
			return values()[ordinal() ^ 1];
		}

		int bit() {
			return 1 << ordinal();
		}
	}

	/**
	 * A box and the faces of it that are drawn, one bit for each {@link Face}. A face that meets another frosted box is left
	 * out, so no face is seen through the rime from inside.
	 */
	public record Box(double x0, double y0, double z0, double x1, double y1, double z1, int faces) {
		public boolean draws(Face face) {
			return (faces & face.bit()) != 0;
		}

		/**
		 * This box with each drawn face moved {@code by} outward, for an outer frost shell. A face left out (where it meets
		 * another frosted box) stays put, so a shell stays closed where its box joins the next.
		 */
		public Box grow(double by) {
			double d = Double.isFinite(by) && by > 0 ? by : 0;
			return new Box(x0 - (draws(Face.WEST) ? d : 0), y0 - (draws(Face.DOWN) ? d : 0), z0 - (draws(Face.NORTH) ? d : 0),
				x1 + (draws(Face.EAST) ? d : 0), y1 + (draws(Face.UP) ? d : 0), z1 + (draws(Face.SOUTH) ? d : 0), faces);
		}
	}

	private FrostShape() {
	}

	/** A tank of {@code width} by {@code width}, frosted on its sides and top up to {@code fill} (0..1) of its {@code height}. */
	public static Box tank(int width, int height, float fill) {
		double share = Float.isFinite(fill) ? Math.max(0, Math.min(1, fill)) : 0;
		return new Box(-LIFT, -LIFT, -LIFT, width + LIFT, height * share + LIFT, width + LIFT, ALL & ~Face.DOWN.bit());
	}

	/** A pipe's middle and an arm out to each side it connects on; the arms leave out the face they share with the middle. */
	public static List<Box> pipe(Set<Face> arms) {
		double lo = PIPE_LOW - LIFT, hi = PIPE_HIGH + LIFT;
		List<Box> boxes = new ArrayList<>(1 + arms.size());
		int middle = ALL;
		for (Face arm : arms)
			middle &= ~arm.bit();
		boxes.add(new Box(lo, lo, lo, hi, hi, hi, middle));
		for (Face arm : Face.values()) {
			if (!arms.contains(arm))
				continue;
			double[] min = {lo, lo, lo}, max = {hi, hi, hi};
			if (arm.positive) {
				min[arm.axis] = hi;
				max[arm.axis] = 1;
			} else {
				min[arm.axis] = 0;
				max[arm.axis] = lo;
			}
			// The open end of an arm meets the next pipe, so it is left out too
			boxes.add(new Box(min[0], min[1], min[2], max[0], max[1], max[2], ALL & ~arm.bit() & ~arm.opposite()
				.bit()));
		}
		return boxes;
	}
}
