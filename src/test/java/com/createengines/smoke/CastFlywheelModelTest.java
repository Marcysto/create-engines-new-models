package com.createengines.smoke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.createengines.smoke.PrecisionHeadZFightTest.Box;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

/**
 * The cast flywheel's wheel model ({@code tools/models/flywheel.py}, {@code cast_flywheel()}): a spoked wheel that turns
 * with the shaft. Its look changed in 2.0 while the block, its mass and its collision shape stayed as they were, so these
 * pin the parts of the model that the rest of the block depends on. Fix a failure in the generator, never by widening a
 * bound here.
 */
class CastFlywheelModelTest {

	private static final Path DIR = Path.of("src/main/resources/assets/create_engines/models/block/cast_flywheel");
	/** The block's collision shape across the axis ({@code CastFlywheelBlock.SHAPES}): the wheel stays within it. */
	private static final double THICK_LOW = 4, THICK_HIGH = 12;
	private static final double EPS = 1e-6;

	/** One element of a model, with the turn about the shaft its part of the composite model is drawn at. */
	private record Piece(Box box, double turn, String texture, Set<String> faces) {

		/** The corners of the element's footprint (x, z) as the game draws it. */
		double[][] corners() {
			double c = Math.cos(Math.toRadians(turn)), s = Math.sin(Math.toRadians(turn));
			double[][] out = new double[4][];
			for (int i = 0; i < 4; i++) {
				double x = (i == 1 || i == 2 ? box.to()[0] : box.from()[0]) - 8;
				double z = (i >= 2 ? box.to()[2] : box.from()[2]) - 8;
				// A turn about Y takes +Z towards +X
				out[i] = new double[] {8 + x * c + z * s, 8 + z * c - x * s};
			}
			return out;
		}

		/** Whether the footprint covers the point: the point turned back into the element's own axes. */
		boolean covers(double px, double pz) {
			double c = Math.cos(Math.toRadians(turn)), s = Math.sin(Math.toRadians(turn));
			double x = 8 + (px - 8) * c - (pz - 8) * s;
			double z = 8 + (pz - 8) * c + (px - 8) * s;
			return x > box.from()[0] && x < box.to()[0] && z > box.from()[2] && z < box.to()[2];
		}
	}

	private static List<Piece> pieces(String model) throws IOException {
		try (var reader = Files.newBufferedReader(DIR.resolve(model + ".json"))) {
			JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
			List<Piece> out = new ArrayList<>();
			if (!root.has("children")) {
				read(root, 0, out);
				return out;
			}
			assertEquals("neoforge:composite", root.get("loader").getAsString());
			for (var child : root.getAsJsonObject("children").entrySet()) {
				JsonObject part = child.getValue().getAsJsonObject();
				double turn = 0;
				if (part.has("transform")) {
					JsonObject transform = part.getAsJsonObject("transform");
					// The default origin is a corner of the block: anywhere but the centre throws the part off the shaft
					assertEquals("center", transform.get("origin").getAsString(), child.getKey());
					turn = transform.getAsJsonObject("rotation").get("y").getAsDouble();
				}
				read(part, turn, out);
			}
			return out;
		}
	}

	private static void read(JsonObject model, double turn, List<Piece> out) {
		for (var e : model.getAsJsonArray("elements")) {
			JsonObject o = e.getAsJsonObject();
			assertFalse(o.has("rotation"), "the wheel turns whole parts, not elements");
			double[] from = new double[3], to = new double[3];
			for (int i = 0; i < 3; i++) {
				from[i] = o.getAsJsonArray("from").get(i).getAsDouble();
				to[i] = o.getAsJsonArray("to").get(i).getAsDouble();
			}
			JsonObject faces = o.getAsJsonObject("faces");
			String texture = faces.getAsJsonObject("north").get("texture").getAsString();
			out.add(new Piece(new Box(from, to), turn, texture, faces.keySet()));
		}
	}

	private static boolean isShaft(Box b) {
		return b.from()[0] == 6 && b.from()[1] == 0 && b.from()[2] == 6 && b.to()[0] == 10 && b.to()[1] == 16 && b.to()[2] == 10;
	}

	/** The wheel without its shaft, which runs the full length of the block and is Create's own. */
	private static List<Piece> body() throws IOException {
		List<Piece> out = new ArrayList<>(pieces("disc"));
		out.removeIf(p -> isShaft(p.box()));
		return out;
	}

	@Test
	void theWheelCarriesAFullLengthShaftSoItTurnsWithTheAxle() throws IOException {
		assertEquals(1, pieces("disc").stream().filter(p -> isShaft(p.box())).count());
	}

	/** Parts drawn at the same turn share their axes, so the box check holds for them. */
	@Test
	void noFacesOnTheWheelOrItsCollarsShareAPlane() throws IOException {
		for (String name : new String[] {"disc", "block"}) {
			Map<Double, List<Box>> byTurn = new TreeMap<>();
			for (Piece p : pieces(name))
				byTurn.computeIfAbsent(p.turn(), t -> new ArrayList<>()).add(p.box());
			for (var group : byTurn.entrySet()) {
				List<String> found = PrecisionHeadZFightTest.fights(group.getValue());
				assertTrue(found.isEmpty(), name + " at " + group.getKey() + " has z-fighting faces: " + found);
			}
		}
	}

	/** Parts at different turns can only fight on their tops and bottoms, where their footprints cross. */
	@Test
	void noTopOrBottomOfPartsAtDifferentTurnsShareAPlane() throws IOException {
		List<Piece> all = pieces("disc");
		List<String> found = new ArrayList<>();
		for (int i = 0; i < all.size(); i++)
			for (int j = i + 1; j < all.size(); j++) {
				Piece p = all.get(i), q = all.get(j);
				if (p.turn() == q.turn() || !overlap(p.corners(), q.corners()))
					continue;
				if (p.faces().contains("up") && q.faces().contains("up") && Math.abs(p.box().to()[1] - q.box().to()[1]) < EPS)
					found.add("up at " + p.box().to()[1]);
				if (p.faces().contains("down") && q.faces().contains("down")
					&& Math.abs(p.box().from()[1] - q.box().from()[1]) < EPS)
					found.add("down at " + p.box().from()[1]);
			}
		assertTrue(found.isEmpty(), "z-fighting between turned parts: " + found);
	}

	/** Whether two rectangles overlap with some area: no edge of either separates them. */
	private static boolean overlap(double[][] a, double[][] b) {
		for (double[][] shape : new double[][][] {a, b})
			for (int i = 0; i < 2; i++) {
				double nx = shape[i + 1][0] - shape[i][0], nz = shape[i + 1][1] - shape[i][1];
				double[] ra = range(a, nx, nz), rb = range(b, nx, nz);
				if (ra[1] <= rb[0] + EPS || rb[1] <= ra[0] + EPS)
					return false;
			}
		return true;
	}

	private static double[] range(double[][] shape, double nx, double nz) {
		double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
		for (double[] c : shape) {
			double d = c[0] * nx + c[1] * nz;
			min = Math.min(min, d);
			max = Math.max(max, d);
		}
		return new double[] {min, max};
	}

	/**
	 * The block model (the collars) and the wheel model (which turns with the shaft) are drawn together, so faces that share
	 * a plane across the two fight just as faces within one do. The shaft's end caps once lay in the collars' outer planes.
	 * The check counts only the faces an element really has, since the shaft has no caps. The turned parts of the wheel are
	 * held clear of the collars along the axis instead.
	 */
	@Test
	void theCollarsAndTheWheelDoNotShareAPlaneBetweenThem() throws IOException {
		List<String> found = new ArrayList<>();
		var collars = pieces("block");
		var disc = pieces("disc");
		String[] faces = {"north", "south", "east", "west", "up", "down"};
		for (String face : faces) {
			int a = face.equals("east") || face.equals("west") ? 0 : face.equals("up") || face.equals("down") ? 1 : 2;
			boolean positive = face.equals("east") || face.equals("up") || face.equals("south");
			int u = (a + 1) % 3, v = (a + 2) % 3;
			for (var p : collars)
				for (var q : disc) {
					if (q.turn() != 0) {
						assertTrue(q.box().from()[1] > 2 && q.box().to()[1] < 14, "a turned part reaches the collars");
						continue;
					}
					if (!p.faces().contains(face) || !q.faces().contains(face))
						continue;
					double pp = positive ? p.box().to()[a] : p.box().from()[a];
					double qp = positive ? q.box().to()[a] : q.box().from()[a];
					if (Math.abs(pp - qp) > EPS)
						continue;
					double ou = Math.min(p.box().to()[u], q.box().to()[u]) - Math.max(p.box().from()[u], q.box().from()[u]);
					double ov = Math.min(p.box().to()[v], q.box().to()[v]) - Math.max(p.box().from()[v], q.box().from()[v]);
					if (ou > EPS && ov > EPS)
						found.add(face + " at " + pp);
				}
		}
		assertTrue(found.isEmpty(), "the collars and the wheel model share planes: " + found);
		// The inventory model is the two put together, so it is free of them too
		assertEquals(collars.size() + disc.size(), pieces("item").size());
	}

	@Test
	void theWheelStaysInsideTheBlockAndItsCollisionThickness() throws IOException {
		for (Piece p : body()) {
			for (double[] c : p.corners())
				for (double v : c)
					assertTrue(v >= -EPS && v <= 16 + EPS, "an element leaves the block across the axis: " + v);
			assertTrue(p.box().from()[1] >= THICK_LOW - EPS && p.box().to()[1] <= THICK_HIGH + EPS,
				"an element is thicker than the collision shape: " + p.box().from()[1] + " to " + p.box().to()[1]);
		}
	}

	/** Every element has its like half a turn round the shaft, so the wheel does not wobble as it spins. */
	@Test
	void theWheelIsBalancedAboutItsAxis() throws IOException {
		List<Piece> all = body();
		for (Piece p : all) {
			boolean found = all.stream().anyMatch(o -> o.turn() == p.turn() && matches(o.box(), p.box(), true, true));
			assertTrue(found, "nothing balances " + p);
		}
	}

	/** The straight parts (spokes, hub and its bolts) are also the same left for right and front for back. */
	@Test
	void theStraightPartsAreSymmetric() throws IOException {
		// The rim and the bolts on it are held by the balance check above: neighbouring sides differ in height by a hair
		List<Piece> straight = body().stream()
			.filter(p -> p.turn() == 0 && !p.texture().equals("#rim") && !onTheRim(p)).toList();
		for (Piece p : straight) {
			assertTrue(straight.stream().anyMatch(o -> matches(o.box(), p.box(), true, false)), "no mirror on x of " + p);
			assertTrue(straight.stream().anyMatch(o -> matches(o.box(), p.box(), false, true)), "no mirror on z of " + p);
		}
	}

	/** A rim bolt: its middle lies further from the shaft than the rim's inner edge, 4.9 out. */
	private static boolean onTheRim(Piece p) {
		double x = (p.box().from()[0] + p.box().to()[0]) / 2 - 8;
		double z = (p.box().from()[2] + p.box().to()[2]) / 2 - 8;
		return p.texture().equals("#bolt") && Math.hypot(x, z) > 4.9;
	}

	/** Whether {@code o} is {@code b} mirrored in the chosen directions across the shaft. */
	private static boolean matches(Box o, Box b, boolean x, boolean z) {
		for (int a = 0; a < 3; a++) {
			boolean mirrored = a == 0 && x || a == 2 && z;
			double f = mirrored ? 16 - b.to()[a] : b.from()[a];
			double t = mirrored ? 16 - b.from()[a] : b.to()[a];
			if (Math.abs(o.from()[a] - f) > EPS || Math.abs(o.to()[a] - t) > EPS)
				return false;
		}
		return true;
	}

	/** Still a full-size wheel: the rim reaches near each edge of the block, so the silhouette is not smaller than before. */
	@Test
	void theRimReachesNearTheEdgesOfTheBlock() throws IOException {
		double min = 16, max = 0;
		for (Piece p : body())
			for (double[] c : p.corners()) {
				min = Math.min(min, Math.min(c[0], c[1]));
				max = Math.max(max, Math.max(c[0], c[1]));
			}
		assertTrue(min <= 1, "the rim starts at " + min);
		assertTrue(max >= 15, "the rim ends at " + max);
	}

	/** Six sides: six rim bars, each square to its own bearing, sixty degrees apart, all touching one circle about the shaft. */
	@Test
	void theRimHasSixSides() throws IOException {
		Set<Long> directions = new TreeSet<>();
		int bars = 0;
		for (Piece p : body()) {
			if (!p.texture().equals("#rim"))
				continue;
			bars++;
			double x = (p.box().from()[0] + p.box().to()[0]) / 2 - 8;
			double z = (p.box().from()[2] + p.box().to()[2]) / 2 - 8;
			assertEquals(0, x, EPS, "a rim bar is not square to the shaft");
			assertEquals(5.9, Math.abs(z), 0.01, "a rim bar is off the circle");
			double bearing = (z > 0 ? 0 : 180) + p.turn();
			assertEquals(0, bearing % 60, EPS, "a rim bar points " + bearing);
			directions.add(Math.floorMod(Math.round(bearing / 60), 6L));
		}
		assertEquals(6, bars);
		assertEquals(6, directions.size(), "the rim bars point " + directions);
	}

	/** The point of the redesign: the wheel is open between its spokes, so it reads as a wheel and not as a slab. */
	@Test
	void thereIsAnOpeningBetweenEachPairOfSpokes() throws IOException {
		double[][] windows = {{4.75, 4.75}, {11.25, 4.75}, {4.75, 11.25}, {11.25, 11.25}};
		for (double[] w : windows)
			for (Piece p : body())
				assertFalse(p.covers(w[0], w[1]), p + " fills the opening at " + w[0] + ", " + w[1]);
	}

	/**
	 * Ponder, and a world with Flywheel off, draw a block entity through its renderer, not its visual. Create's plain
	 * kinetic renderer draws only a shaft, so the wheel was missing from the Ponder page and only the collars showed.
	 */
	@Test
	void theWheelIsDrawnByItsOwnRendererWhereFlywheelIsNotUsed() throws IOException {
		String source = java.nio.file.Files.readString(
			Path.of("src/main/java/com/createengines/registry/CEBlockEntities.java"));
		int at = source.indexOf("CAST_FLYWHEEL = REGISTRATE");
		assertTrue(at >= 0, "the cast flywheel registration moved");
		String registration = source.substring(at, source.indexOf(".register();", at));
		assertTrue(registration.contains("EnginePartRenderers.CastFlywheel"), registration);
		assertFalse(registration.contains("KineticBlockEntityRenderer"), registration);
	}

	/** The item is drawn from above-left, so it is turned to put the wheel's face, not its shaft cap, toward the viewer. */
	@Test
	void theInventoryItemIsTurnedToShowTheWheelFace() throws IOException {
		try (var reader = java.nio.file.Files.newBufferedReader(DIR.resolve("item.json"))) {
			var rotation = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("display")
				.getAsJsonObject("gui").getAsJsonArray("rotation");
			assertEquals(90, rotation.get(2).getAsInt());
		}
	}
}
