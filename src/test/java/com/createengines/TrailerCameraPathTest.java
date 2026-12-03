package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.createengines.client.ShowcaseRunCameraPath;
import com.createengines.client.ShowcaseRunCameraPath.Pose;
import com.createengines.client.ShowcaseRunCameraPath.Room;
import com.createengines.client.ShowcaseRunCameraPath.Spec;
import com.createengines.client.ShowcaseRunFraming;
import com.createengines.client.ShowcaseRunFraming.Box;

/**
 * The trailer's camera moves as an operator would move it: the subject stays in the frame's safe area the whole shot, the
 * distance follows one smooth curve instead of breathing in and out, a wall slows the camera instead of stopping it dead, it
 * never leaves the courtyard, and a zoom goes from one lens to the other.
 */
class TrailerCameraPathTest {

	private static final double FRAMES = 60;
	private static final Box ENGINE = new Box(0.5, 1, 3, 10, 7.5, 8);
	/** A courtyard as the trailer's pads have them, in blocks from the pad's corner. */
	private static final Room COURTYARD = new Room(-8.4, 23.4, -8.4, 17.4, 0.9, 6.5);

	/** A swing round a long engine, pushing in from 0.9 of the safe area to all of it (a fill over 1 overflows it on purpose). */
	private static Spec orbit(Room room, double fov0, double fov1, double drift) {
		return new Spec(ENGINE, null, 1, -28, -74, 15, 8, 0.9, 1, fov0, fov1, 0, 0, 6, room, drift, ShowcaseRunFraming.Safe.WIDE);
	}

	@Test
	void theSubjectStaysInTheSafeAreaAllTheWay() {
		double low = ShowcaseRunFraming.SAFE_RAISE - ShowcaseRunFraming.SAFE_HALF_HEIGHT;
		double high = ShowcaseRunFraming.SAFE_RAISE + ShowcaseRunFraming.SAFE_HALF_HEIGHT;
		double wide = ShowcaseRunFraming.SAFE_HALF_WIDTH;
		for (double[] lens : new double[][] { { 60, 60 }, { 40, 34 }, { 72, 60 } }) {
			ShowcaseRunCameraPath path = new ShowcaseRunCameraPath(orbit(Room.open(-100), lens[0], lens[1], 0), 1);
			for (int i = 0; i <= 120; i++) {
				Pose pose = path.at(i / 120.0);
				double[] got = reach(ENGINE, pose);
				String where = "lens " + lens[0] + " to " + lens[1] + " at " + i / 120.0;
				assertTrue(got[0] >= -wide - 1e-6 && got[1] <= wide + 1e-6, "cropped at a side: " + where);
				assertTrue(got[2] >= low - 1e-6 && got[3] <= high + 1e-6, "cropped top or bottom: " + where);
			}
		}
	}

	/** The old camera's distance was worked out afresh each frame and went in and out as the corner setting it changed. */
	@Test
	void theDistanceFollowsOneSmoothCurve() {
		ShowcaseRunCameraPath path = new ShowcaseRunCameraPath(
			new Spec(ENGINE, null, 1, -90, 90, 12, 12, 1, 1, 60, 60, 0, 0, 6, Room.open(-100), 0, ShowcaseRunFraming.Safe.WIDE), 1);
		double[] distance = new double[361];
		for (int i = 0; i <= 360; i++)
			distance[i] = distance(path.at(i / 360.0), ENGINE);
		// A swing right round the side of a long engine, at one fill: one even distance, not a breath at each corner
		for (int i = 1; i <= 360; i++)
			assertEquals(distance[0], distance[i], 0.05 * distance[0], "the distance moved at " + i / 360.0);
	}

	@Test
	void theCameraMovesWithoutJumpsEvenWhereAWallHoldsItIn() {
		// A courtyard small enough that the wall takes over part of the way
		Room tight = new Room(-3, 13, -2, 13, 0.9, 6.5);
		for (Room room : new Room[] { Room.open(-100), COURTYARD, tight }) {
			ShowcaseRunCameraPath path = new ShowcaseRunCameraPath(orbit(room, 55, 50, 0.35), 7);
			int frames = (int) (6 * FRAMES);
			double[][] at = new double[frames + 1][];
			for (int i = 0; i <= frames; i++) {
				Pose pose = path.at((double) i / frames);
				at[i] = new double[] { pose.x(), pose.y(), pose.z(), pose.yaw(), pose.pitch() };
			}
			for (int i = 1; i < frames; i++)
				for (int k = 0; k < 5; k++) {
					// The change in speed from one frame to the next: a dead stop or a sudden turn shows as a spike
					double kick = Math.abs(at[i + 1][k] - 2 * at[i][k] + at[i - 1][k]);
					assertTrue(kick < (k < 3 ? 0.01 : 0.05), "a jolt at frame " + i + " (" + new String[] { "x", "y", "z", "yaw", "pitch" }[k] + ") in " + room + ": " + kick);
				}
		}
	}

	@Test
	void theCameraStaysInsideTheCourtyard() {
		Room tight = new Room(-3, 13, -2, 13, 0.9, 6.5);
		for (Room room : new Room[] { COURTYARD, tight }) {
			ShowcaseRunCameraPath path = new ShowcaseRunCameraPath(orbit(room, 40, 40, 0), 3);
			for (int i = 0; i <= 200; i++) {
				Pose pose = path.at(i / 200.0);
				assertTrue(pose.x() >= room.x0() - 1e-6 && pose.x() <= room.x1() + 1e-6, "out through an end wall: " + pose);
				assertTrue(pose.z() >= room.z0() - 1e-6 && pose.z() <= room.z1() + 1e-6, "out through a side wall: " + pose);
				assertTrue(pose.y() >= room.y0() - 1e-6 && pose.y() <= room.y1() + 1e-6, "over the wall or in the floor: " + pose);
			}
		}
		// The long lens wants to stand further back than the tight courtyard allows, and says so
		assertTrue(new ShowcaseRunCameraPath(orbit(tight, 40, 40, 0), 3).at(0.5)
			.held() > 0.75);
	}

	@Test
	void aZoomGoesFromOneLensToTheOtherAndTheDriftIsSmall() {
		ShowcaseRunCameraPath path = new ShowcaseRunCameraPath(orbit(Room.open(-100), 46, 52, 0.35), 5);
		assertEquals(46, path.at(0)
			.fov(), 1e-9);
		assertEquals(52, path.at(1)
			.fov(), 1e-9);
		ShowcaseRunCameraPath steady = new ShowcaseRunCameraPath(orbit(Room.open(-100), 46, 52, 0), 5);
		for (int i = 0; i <= 50; i++) {
			Pose drifting = path.at(i / 50.0);
			Pose still = steady.at(i / 50.0);
			assertEquals(still.x(), drifting.x(), 1e-9, "the drift turns the camera, it does not move it");
			assertTrue(Math.abs(drifting.yaw() - still.yaw()) <= 0.35 + 1e-9);
			assertTrue(Math.abs(drifting.pitch() - still.pitch()) <= 0.35 + 1e-9);
		}
	}

	/** A box that grows through the shot (the finale's pull-back) starts close on the small box and ends on the big one. */
	@Test
	void aMovingBoxStartsCloseAndEndsBack() {
		Box from = new Box(5, 4, 3, 9, 8, 8);
		Box to = new Box(-1, 0, 1, 11, 8, 9);
		ShowcaseRunCameraPath path = new ShowcaseRunCameraPath(
			new Spec(from, to, 0.75, 70, 30, 4, 9, 0.95, 1, 46, 52, 0, 0, 9, Room.open(-100), 0, ShowcaseRunFraming.Safe.WIDE), 2);
		ShowcaseRunFraming.Placing start = ShowcaseRunFraming.place(from, 70, 4, 0.95, 46);
		assertEquals(start.eyeX(), path.at(0)
			.x(), 1e-6);
		assertEquals(start.eyeY(), path.at(0)
			.y(), 1e-6);
		assertTrue(distance(path.at(1), to) > distance(path.at(0), from) + 2);
	}

	private static double distance(Pose pose, Box box) {
		// From the camera to the box's middle, along the ground and up
		return Math.hypot(Math.hypot(pose.x() - (box.x0() + box.x1()) / 2, pose.z() - (box.z0() + box.z1()) / 2),
			pose.y() - (box.y0() + box.y1()) / 2);
	}

	/** The box's reach in the frame of a pose: {least x, most x, least y, most y}, where 1 is the edge of the screen. */
	private static double[] reach(Box box, Pose pose) {
		double yaw = Math.toRadians(pose.yaw());
		double pitch = Math.toRadians(pose.pitch());
		// The way the camera looks: from the eye towards the aim, the opposite of the framing's back
		double[] f = { -Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch) };
		double[] r = { -f[2], 0, f[0] };
		double length = Math.hypot(r[0], r[2]);
		r[0] /= length;
		r[2] /= length;
		double[] u = { r[1] * f[2] - r[2] * f[1], r[2] * f[0] - r[0] * f[2], r[0] * f[1] - r[1] * f[0] };
		double tanUp = Math.tan(Math.toRadians(pose.fov() / 2));
		double[] out = { 9, -9, 9, -9 };
		for (int corner = 0; corner < 8; corner++) {
			double[] q = { ((corner & 1) == 0 ? box.x0() : box.x1()) - pose.x(), ((corner & 2) == 0 ? box.y0() : box.y1()) - pose.y(),
				((corner & 4) == 0 ? box.z0() : box.z1()) - pose.z() };
			double depth = q[0] * f[0] + q[1] * f[1] + q[2] * f[2];
			assertTrue(depth > 0, "a corner is behind the camera");
			double x = (q[0] * r[0] + q[1] * r[1] + q[2] * r[2]) / (depth * tanUp * ShowcaseRunFraming.ASPECT);
			double y = (q[0] * u[0] + q[1] * u[1] + q[2] * u[2]) / (depth * tanUp);
			out[0] = Math.min(out[0], x);
			out[1] = Math.max(out[1], x);
			out[2] = Math.min(out[2], y);
			out[3] = Math.max(out[3], y);
		}
		return out;
	}
}
