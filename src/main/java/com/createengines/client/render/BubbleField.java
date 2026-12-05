package com.createengines.client.render;

/**
 * The bubbles in boiling liquid nitrous oxide, as pure motion: where bubble number {@code i} of a tank is at a given time.
 * Nothing is stored per bubble. Each one's column, speed, size and start are fixed by its number, so the picture is the same
 * from any frame and a tank costs a loop and no memory. A bubble starts on the tank floor as a speck, rises with a small
 * sideways wobble, swells a little on the way, and pops as it reaches the surface. Tested without a game.
 */
public final class BubbleField {

	/** Create draws the liquid inside the tank's hull: the cap at each end, a thin wall, and a minimum puddle. */
	public static final double HULL = 0.0703125, CAP = 0.25, PUDDLE = 0.0625;
	/** Most bubbles in one tank, however big, so a bank of tanks cannot slow the frame. */
	public static final int MAX_PER_TANK = 40;
	/** Bubbles for each block of liquid surface area per block of liquid depth. */
	public static final double DENSITY = 14;
	/** The share of a rise, at its top, over which the bubble shrinks away as it pops. */
	private static final double POP = 0.1;

	private BubbleField() {
	}

	/** The liquid's box inside a tank, in block coordinates from the tank's corner. */
	public record Liquid(double x0, double z0, double x1, double z1, double floor, double depth) {

		/** The liquid of a tank {@code width} by {@code width} and {@code height} tall, {@code level} (0..1) full, as Create draws it. */
		public static Liquid of(int width, int height, float level) {
			double total = Math.max(0, height - 2 * CAP - PUDDLE);
			double share = Float.isFinite(level) ? Math.max(0, Math.min(1, level)) : 0;
			return new Liquid(HULL, HULL, Math.max(HULL, width - HULL), Math.max(HULL, width - HULL), CAP + PUDDLE, total * share);
		}
	}

	/** One bubble's place, size (its half-width, in blocks) and opacity; reused so a frame allocates nothing. */
	public static final class Bubble {
		public double x, y, z;
		public float size, alpha;
	}

	/** How many bubbles a body of liquid holds: none when it is a film, more with area and depth, never past the cap. */
	public static int count(Liquid liquid) {
		double area = (liquid.x1 - liquid.x0) * (liquid.z1 - liquid.z0);
		if (!(liquid.depth >= 0.1) || !(area > 0))
			return 0;
		return (int) Math.min(MAX_PER_TANK, Math.max(2, Math.round(DENSITY * area * liquid.depth)));
	}

	/**
	 * Puts bubble {@code index} of a tank, {@code seed} making the tank's own, where it is at {@code seconds} into {@code into}.
	 * Returns false (and leaves {@code into} alone) for a bubble that is not showing at that moment.
	 */
	public static boolean at(int index, int seed, double seconds, Liquid liquid, Bubble into) {
		if (!(liquid.depth >= 0.1) || !Double.isFinite(seconds))
			return false;
		int h = mix(index * 0x9E3779B1 + seed * 0x85EBCA6B + 0x1234567);
		double size = 0.022 + 0.034 * unit(h, 0);
		double speed = 0.45 + 0.75 * unit(h, 1);
		double span = liquid.depth;
		// Rise time plus a rest at the bottom, so bubbles do not all leave the floor on the beat
		double period = span / speed + 0.25 + 0.9 * unit(h, 2);
		double cycle = seconds / period + unit(h, 3);
		double progress = (cycle - Math.floor(cycle)) * period * speed / span;
		if (progress >= 1)
			return false;
		double margin = size + 0.01;
		double w = Math.max(0, liquid.x1 - liquid.x0 - 2 * margin), d = Math.max(0, liquid.z1 - liquid.z0 - 2 * margin);
		double wobble = 0.018 * Math.sin(seconds * (3 + 4 * unit(h, 4)) + 6.28 * unit(h, 5));
		double wobbleZ = 0.018 * Math.cos(seconds * (3 + 4 * unit(h, 6)) + 6.28 * unit(h, 7));
		into.x = liquid.x0 + margin + w * unit(h, 8) + wobble;
		into.z = liquid.z0 + margin + d * unit(h, 9) + wobbleZ;
		into.y = liquid.floor + span * progress;
		double swell = 0.7 + 0.3 * progress;
		double pop = progress > 1 - POP ? (1 - progress) / POP : 1;
		into.size = (float) (size * swell * (pop > 0.35 ? 1 + 0.4 * (1 - pop) : pop * 2.9));
		into.alpha = (float) Math.min(1, 4 * progress + 0.25) * (float) (pop > 0.35 ? 1 : pop / 0.35);
		return true;
	}

	/** A number from 0 up to but not including 1, the same for the same bubble and {@code salt}. */
	static double unit(int hash, int salt) {
		return (mix(hash + salt * 0x27D4EB2F) >>> 8) / (double) (1 << 24);
	}

	private static int mix(int x) {
		x ^= x >>> 16;
		x *= 0x7FEB352D;
		x ^= x >>> 15;
		x *= 0x846CA68B;
		x ^= x >>> 16;
		return x;
	}
}
