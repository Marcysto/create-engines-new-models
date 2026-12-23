package com.createengines.smoke;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.createengines.smoke.PrecisionHeadZFightTest.Box;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * The intake and exhaust parts that sit in a pipe run along one axis ({@code tools/models/fittings.py}): each reaches
 * both ends of its block, where the pipes join, and shows no flickering faces. They used to draw their stubs on top of
 * their end plates.
 */
class IntakeExhaustModelsTest {

	private static final Path MODELS = Path.of("src/main/resources/assets/create_engines/models/block");
	private static final String[] IN_LINE = {"intercooler", "air_filter", "muffler", "soot_trap"};

	private static List<Box> boxes(String part) throws IOException {
		return boxes(part, "block");
	}

	private static List<Box> boxes(String part, String model) throws IOException {
		return PrecisionHeadZFightTest.read(MODELS.resolve(part).resolve(model + ".json"));
	}

	@Test
	void noFacesOnAnInLinePartShareAPlane() throws IOException {
		for (String part : IN_LINE) {
			List<String> found = PrecisionHeadZFightTest.fights(boxes(part));
			assertTrue(found.isEmpty(), part + " has z-fighting faces: " + found);
		}
	}

	@Test
	void everyInLinePartFillsItsBlockFromEndToEnd() throws IOException {
		for (String part : IN_LINE) {
			List<Box> boxes = boxes(part);
			assertEquals(0, boxes.stream().mapToDouble(b -> b.from()[1]).min().orElseThrow(), 1e-6, part);
			assertEquals(16, boxes.stream().mapToDouble(b -> b.to()[1]).max().orElseThrow(), 1e-6, part);
		}
	}

	/** An arm runs into the same space as what a fitting carries on its core, so the two must not lie flush. */
	@Test
	void noArmOfAPipeFittingSharesAPlaneWithItsCore() throws IOException {
		List<String> all = new ArrayList<>();
		for (String part : new String[] {"intake_manifold", "exhaust_manifold", "throttle", "maf_sensor",
			"carburetor", "heat_exchanger"}) {
			List<Box> core = boxes(part, "core");
			for (String direction : new String[] {"north", "south", "east", "west", "up", "down"}) {
				List<Box> both = new ArrayList<>(core);
				both.addAll(boxes(part, "arm_" + direction));
				for (String found : PrecisionHeadZFightTest.fights(both))
					all.add(part + " " + direction + ": " + found);
			}
		}
		assertTrue(all.isEmpty(), "z-fighting faces: " + all);
	}

	/** Copper pipe that joins the intake wears the intake's own textures, laid in patches, not plain copper. */
	@Test
	void theIntakePipesWearTheirOwnTextures() throws IOException {
		for (String part : new String[] {"intake_manifold", "throttle", "maf_sensor", "carburetor"}) {
			String arm = Files.readString(MODELS.resolve(part).resolve("arm_east.json"));
			assertTrue(arm.contains("\"pipe\": \"create_engines:block/intake_pipe\""), part);
			assertTrue(arm.contains("\"flange\": \"create_engines:block/intake_flange\""), part);
			assertTrue(arm.contains("\"uv\""), part + " lays no patches");
		}
		assertTrue(Files.readString(MODELS.resolve("air_intake").resolve("block.json")).contains("block/intake_bell"));
	}
}
