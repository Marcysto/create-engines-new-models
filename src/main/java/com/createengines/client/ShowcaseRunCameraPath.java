package com.createengines.client;

import com.createengines.client.ShowcaseRunFraming.Box;
import com.createengines.client.ShowcaseRunFraming.Placing;

/**
 * The path a trailer shot's camera takes, worked out once per shot: plain arithmetic with no Minecraft in it, so it is tested
 * without the game ({@code TrailerCameraPathTest}).
 * <p>
 * A camera placed afresh every frame by {@link ShowcaseRunFraming#place} breathes in and out as the corner of the box that
 * sets the distance changes, and one stopped short by a wall comes to a dead stop against it and turns. A camera operator
 * moves neither way. So the distance is worked out along the whole shot first and then follows one smooth curve: between the
 * start's and the end's, scaled so that the box stays inside the frame all the way. A wall or the floor in the way shortens
 * it softly, along the line of sight, so the camera slows into the wall's reach instead of hitting it and its aim does not
 * move. The lens may change through the shot (a zoom), and a slow drift of a fraction of a degree keeps the frame from
 * looking locked off.
 */
public final class ShowcaseRunCameraPath {

	/** Where the camera may stand, in blocks from the pad's corner. Unbounded sides are infinities. */
	public record Room(double x0, double x1, double z0, double z1, double y0, double y1) {

		/** No walls, only the floor. */
		public static Room open(double y0) {
			return new Room(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY,
				y0, Double.POSITIVE_INFINITY);
		}
	}

	/**
	 * What a shot asks of its camera: the box it frames (and the box it moves to, {@code to}, reached by {@code over} of the
	 * shot, or null), the heading, height, fill and lens at its start and its end, how far the camera travels along the crank's
	 * line, a set distance for a shot read through goggles ({@code reach}, 0 for none), how long it is, where the camera may
	 * stand, how far it drifts, in degrees, and where in the frame the subject must lie ({@code safe}: the 16:9 cuts', or
	 * the vertical cut's tall window).
	 */
	public record Spec(Box subject, Box to, double over, double yaw0, double yaw1, double pitch0, double pitch1, double fill0,
		double fill1, double fov0, double fov1, double travelX, double reach, double seconds, Room room, double drift,
		ShowcaseRunFraming.Safe safe) {
	}

	/** Where the camera is, in blocks from the pad's corner, where it looks, its lens, and how far a wall held it in. */
	public record Pose(double x, double y, double z, double yaw, double pitch, double fov, double held) {
	}

	/** The points along the shot the distance is measured at. */
	private static final int SAMPLES = 96;
	/** How much further back than the measured points need the curve keeps: half a percent. */
	private static final double MARGIN = 1.005;
	/** How softly a wall takes over from the framing, in blocks: within about this of a wall the camera eases off it. */
	private static final double SOFT = 0.5;

	private final Spec spec;
	private final double[] distances = new double[SAMPLES + 1];
	private final double scale;
	private final double driftPhase;

	public ShowcaseRunCameraPath(Spec spec, long seed) {
		this.spec = spec;
		for (int i = 0; i <= SAMPLES; i++) {
			double t = (double) i / SAMPLES;
			double e = ease(t);
			distances[i] = spec.reach() > 0 ? spec.reach()
				: ShowcaseRunFraming.distance(subject(t), mix(spec.yaw0(), spec.yaw1(), e), mix(spec.pitch0(), spec.pitch1(), e),
					mix(spec.fill0(), spec.fill1(), e), mix(spec.fov0(), spec.fov1(), e), spec.safe());
		}
		// The smooth curve has to keep the box in the frame wherever the measured distance bulges above it
		double most = 1;
		if (spec.to() == null)
			for (int i = 0; i <= SAMPLES; i++)
				most = Math.max(most, distances[i] / straight(ease((double) i / SAMPLES)));
		// A hair more, for a bulge between two of the points measured
		scale = most * MARGIN;
		driftPhase = (seed & 0xffff) / 65536.0 * 2 * Math.PI;
	}

	/**
	 * Half even and half eased: the shot starts and ends gently without crawling in the middle, and a piece cut from its middle
	 * moves at an even pace.
	 */
	public static double ease(double t) {
		double s = Math.max(0, Math.min(1, t));
		return 0.5 * s + 0.5 * s * s * (3 - 2 * s);
	}

	/** The camera {@code t} of the way (0 to 1) through the shot. */
	public Pose at(double t) {
		double e = ease(t);
		double yaw = mix(spec.yaw0(), spec.yaw1(), e);
		double pitch = mix(spec.pitch0(), spec.pitch1(), e);
		double fov = mix(spec.fov0(), spec.fov1(), e);
		double distance = distance(t, e);
		Placing placing = ShowcaseRunFraming.at(subject(t), yaw, pitch, distance, fov, spec.safe());
		double shift = spec.travelX() * (e - 0.5);
		double ax = placing.aimX() + shift;
		double ay = placing.aimY();
		double az = placing.aimZ();
		double dx = (placing.eyeX() + shift - ax) / distance;
		double dy = (placing.eyeY() - ay) / distance;
		double dz = (placing.eyeZ() - az) / distance;
		// Never past the aim, whatever the walls say (an aim outside the room)
		double stand = Math.max(Math.min(distance, 0.5), softMin(distance, reach(ax, ay, az, dx, dy, dz)));
		double x = ax + dx * stand;
		double y = ay + dy * stand;
		double z = az + dz * stand;
		double lookYaw = Math.hypot(x - ax, z - az) < 0.01 ? yaw : Math.toDegrees(Math.atan2(x - ax, az - z));
		double lookPitch = Math.toDegrees(Math.atan2(y - ay, Math.hypot(x - ax, z - az)));
		// The drift: two slow waves a side, out of step, so it never repeats within a shot
		double s = t * spec.seconds();
		double driftYaw = spec.drift() * (0.6 * Math.sin(2 * Math.PI * 0.11 * s + driftPhase) + 0.4 * Math.sin(2 * Math.PI * 0.29 * s
			+ 2 * driftPhase));
		double driftPitch = 0.7 * spec.drift() * (0.6 * Math.sin(2 * Math.PI * 0.07 * s + 3 * driftPhase) + 0.4 * Math.sin(2 * Math.PI
			* 0.23 * s + driftPhase));
		return new Pose(x, y, z, lookYaw + driftYaw, lookPitch + driftPitch, fov, distance - stand);
	}

	/** The distance the framing asks for, on its smooth curve. */
	private double distance(double t, double e) {
		if (spec.reach() > 0)
			return spec.reach();
		if (spec.to() == null)
			return scale * straight(e);
		// A moving box: a smooth curve through the measured distances (Catmull-Rom, which passes through every one of them)
		double f = Math.max(0, Math.min(1, t)) * SAMPLES;
		int i = Math.min(SAMPLES - 1, (int) Math.floor(f));
		double u = f - i;
		double p0 = distances[Math.max(0, i - 1)];
		double p1 = distances[i];
		double p2 = distances[i + 1];
		double p3 = distances[Math.min(SAMPLES, i + 2)];
		return 0.5 * (2 * p1 + (-p0 + p2) * u + (2 * p0 - 5 * p1 + 4 * p2 - p3) * u * u + (-p0 + 3 * p1 - 3 * p2 + p3) * u * u * u);
	}

	/** The straight line between the start's distance and the end's, by the eased time. */
	private double straight(double e) {
		return mix(distances[0], distances[SAMPLES], e);
	}

	private Box subject(double t) {
		if (spec.to() == null)
			return spec.subject();
		double s = Math.max(0, Math.min(1, t / spec.over()));
		return ShowcaseRunFraming.between(spec.subject(), spec.to(), 1 - (1 - s) * (1 - s) * (1 - s));
	}

	/** How far from the aim along the line of sight (dx, dy, dz) the camera can go before it leaves the room. */
	private double reach(double ax, double ay, double az, double dx, double dy, double dz) {
		Room room = spec.room();
		double most = Double.POSITIVE_INFINITY;
		most = softMin(most, limit(ax, dx, room.x0(), room.x1()));
		most = softMin(most, limit(ay, dy, room.y0(), room.y1()));
		most = softMin(most, limit(az, dz, room.z0(), room.z1()));
		return most;
	}

	/** How far along a line from {@code from} in direction {@code d} it stays between {@code low} and {@code high}. */
	private static double limit(double from, double d, double low, double high) {
		if (d > 1e-9 && Double.isFinite(high))
			return Math.max(0, (high - from) / d);
		if (d < -1e-9 && Double.isFinite(low))
			return Math.max(0, (low - from) / d);
		return Double.POSITIVE_INFINITY;
	}

	/** The smaller of two, rounded off where they meet so a camera reaching a wall eases into it. */
	static double softMin(double a, double b) {
		if (Double.isInfinite(a))
			return b;
		if (Double.isInfinite(b))
			return a;
		double low = Math.min(a, b);
		return low - SOFT * Math.log(1 + Math.exp(-Math.abs(a - b) / SOFT));
	}

	private static double mix(double a, double b, double t) {
		return a + (b - a) * t;
	}
}
