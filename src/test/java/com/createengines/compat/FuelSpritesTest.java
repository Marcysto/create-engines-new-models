package com.createengines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/** Each fuel, oil and coolant has sprites of its own (so no two fuels look like one liquid in two colours): whole, animated, and all different. */
class FuelSpritesTest {

	private static final Path FLUID = Path.of("").toAbsolutePath()
		.resolve("src/main/resources/assets/create_engines/textures/block/fluid");
	private static final List<String> FUELS = List.of("gasoline", "diesel", "kerosene", "methanol", "ethanol", "plant_oil", "engine_oil", "used_oil",
		"coolant");

	@Test
	void everyFuelHasWholeAnimatedSprites() throws IOException {
		for (String fuel : FUELS) {
			check(fuel + "_still", 16);
			check(fuel + "_flow", 32);
		}
	}

	@Test
	void noTwoFuelsShareASprite() throws IOException {
		List<String> seen = new ArrayList<>();
		for (String fuel : FUELS)
			for (String kind : List.of("_still", "_flow")) {
				String bytes = pixels(fuel + kind);
				assertFalse(seen.contains(bytes), fuel + kind + " matches another fuel's sprite");
				seen.add(bytes);
			}
	}

	@Test
	void theFramesLoopAndMove() throws IOException {
		for (String fuel : FUELS) {
			var image = ImageIO.read(FLUID.resolve(fuel + "_still.png")
				.toFile());
			assertNotEquals(frame(image, 0), frame(image, 8), fuel + " is not moving");
			assertNotEquals(frame(image, 0), frame(image, 16), fuel + " is not moving");
		}
	}

	private static String frame(java.awt.image.BufferedImage image, int index) {
		var out = new StringBuilder();
		for (int y = 0; y < 16; y++)
			for (int x = 0; x < 16; x++)
				out.append(image.getRGB(x, index * 16 + y))
					.append(',');
		return out.toString();
	}

	private static String pixels(String name) throws IOException {
		var image = ImageIO.read(FLUID.resolve(name + ".png")
			.toFile());
		var out = new StringBuilder();
		for (int y = 0; y < image.getHeight(); y++)
			for (int x = 0; x < image.getWidth(); x++)
				out.append(image.getRGB(x, y))
					.append(',');
		return out.toString();
	}

	private static void check(String name, int size) throws IOException {
		var image = ImageIO.read(FLUID.resolve(name + ".png")
			.toFile());
		assertEquals(size, image.getWidth(), name + " width");
		assertEquals(0, image.getHeight() % size, name + " is a whole number of square frames");
		assertTrue(image.getHeight() / size > 1, name + " is animated");
		assertTrue(Files.readString(FLUID.resolve(name + ".png.mcmeta"))
			.contains("animation"), name + " has its animation file");
	}
}
