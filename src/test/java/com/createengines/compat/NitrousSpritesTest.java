package com.createengines.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

/** Liquid nitrous oxide has its own animated sprites (not the greyscale ones the other fluids share), whole frames and animated. */
class NitrousSpritesTest {

	private static final Path FLUID = Path.of("").toAbsolutePath()
		.resolve("src/main/resources/assets/create_engines/textures/block/fluid");

	@Test
	void theStillAndFlowingSpritesAreWholeAnimatedStrips() throws IOException {
		check("nitrous_still", 16);
		check("nitrous_flow", 32);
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
