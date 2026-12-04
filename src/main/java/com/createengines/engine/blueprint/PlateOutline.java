package com.createengines.engine.blueprint;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the parts of a Maker's Plate are, in modelled pixels for a plate facing up, for each set of joined sides: the brass,
 * the face inside the rim, the rim strips and the bolts. A joined side has no rim or bolts and runs out to the block's edge,
 * so plates side by side read as one bigger plate, as joined framed blueprints do ({@link FrameSheet}). The model generator
 * draws the same boxes (tools/models/airflow.py), the block's outline is {@link #outline}, and the renderer lays its enamel
 * over {@link #face} and {@link #rims}. Mask bits, in the model's own frame: 0 north, 1 east, 2 south, 3 west.
 *
 * <p>Each box is {x0, y0, z0, x1, y1, z1}.
 */
public final class PlateOutline {

	/** The plate alone: 12 by 9 pixels, 1.2 thick with a rim 0.3 above it. */
	static final float X0 = 2, X1 = 14, Z0 = 3.5f, Z1 = 12.5f;
	/** The rim's width. */
	static final float RIM = 0.7f;
	public static final float PLATE_TOP = 1.2f;
	public static final float RIM_TOP = 1.5f;
	static final float BOLT = 0.8f, BOLT_TOP = 1.7f;
	private static final float[] BOLT_X = { 3.1f, 12.1f };
	private static final float[] BOLT_Z = { 4.6f, 10.6f };

	private PlateOutline() {
	}

	private static boolean north(int mask) {
		return (mask & 1) != 0;
	}

	private static boolean east(int mask) {
		return (mask & 2) != 0;
	}

	private static boolean south(int mask) {
		return (mask & 4) != 0;
	}

	private static boolean west(int mask) {
		return (mask & 8) != 0;
	}

	/** The brass plate. */
	public static float[] plate(int mask) {
		return new float[] { west(mask) ? 0 : X0, 0, north(mask) ? 0 : Z0, east(mask) ? 16 : X1, PLATE_TOP, south(mask) ? 16 : Z1 };
	}

	/** The face inside the rim, where the enamel and the lettering go. */
	public static float[] face(int mask) {
		return new float[] { west(mask) ? 0 : X0 + RIM, PLATE_TOP, north(mask) ? 0 : Z0 + RIM, east(mask) ? 16 : X1 - RIM, PLATE_TOP,
			south(mask) ? 16 : Z1 - RIM };
	}

	/** The rim strips on the sides that are not joined. */
	public static List<float[]> rims(int mask) {
		float[] p = plate(mask);
		float rz0 = north(mask) ? 0 : Z0 + RIM, rz1 = south(mask) ? 16 : Z1 - RIM;
		List<float[]> out = new ArrayList<>(4);
		if (!north(mask))
			out.add(new float[] { p[0], PLATE_TOP, Z0, p[3], RIM_TOP, Z0 + RIM });
		if (!south(mask))
			out.add(new float[] { p[0], PLATE_TOP, Z1 - RIM, p[3], RIM_TOP, Z1 });
		if (!west(mask))
			out.add(new float[] { X0, PLATE_TOP, rz0, X0 + RIM, RIM_TOP, rz1 });
		if (!east(mask))
			out.add(new float[] { X1 - RIM, PLATE_TOP, rz0, X1, RIM_TOP, rz1 });
		return out;
	}

	/** A bolt in each corner whose two sides are both not joined. */
	public static List<float[]> bolts(int mask) {
		List<float[]> out = new ArrayList<>(4);
		for (float x : BOLT_X)
			for (float z : BOLT_Z) {
				boolean side = x < 8 ? west(mask) : east(mask);
				boolean end = z < 8 ? north(mask) : south(mask);
				if (!side && !end)
					out.add(new float[] { x, PLATE_TOP, z, x + BOLT, BOLT_TOP, z + BOLT });
			}
		return out;
	}

	/** The block's outline: the plate up to the top of its rim (the bolts stand a little proud of it, as they always have). */
	public static float[] outline(int mask) {
		float[] p = plate(mask);
		return new float[] { p[0], 0, p[2], p[3], RIM_TOP, p[5] };
	}
}
