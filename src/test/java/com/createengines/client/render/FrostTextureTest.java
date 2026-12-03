package com.createengines.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

class FrostTextureTest {

	private static final Path BLOCK = Path.of("").toAbsolutePath()
		.resolve("src/main/resources/assets/create_engines/textures/block");

	@Test
	void aTileStaysInsideItsOwnPartOfTheStrip() {
		for (int layer = 0; layer < FrostTexture.LAYERS; layer++) {
			float lo = FrostTexture.u(layer, 0), hi = FrostTexture.u(layer, 1);
			assertTrue(lo > (float) layer / FrostTexture.LAYERS, "layer " + layer + " low edge");
			assertTrue(hi < (float) (layer + 1) / FrostTexture.LAYERS, "layer " + layer + " high edge");
		}
	}

	@Test
	void neverOutOfRangeForOddInput() {
		float[] odd = {Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -5, 5, 0, 1, Float.MAX_VALUE};
		for (float a : odd) {
			for (int layer : new int[] {-3, 0, 1, 99}) {
				float u = FrostTexture.u(layer, a);
				assertTrue(u > 0 && u < 1, a + " " + layer + " u " + u);
			}
			float v = FrostTexture.v(a), g = FrostTexture.glint(a);
			assertTrue(v > 0 && v < 1, a + " v " + v);
			assertTrue(g >= 0 && g <= 1, a + " glint " + g);
		}
	}

	@Test
	void glintsComeInAfterTheHaze() {
		assertEquals(0, FrostTexture.glint(0), 1e-6f);
		assertEquals(1, FrostTexture.glint(1), 1e-6f);
		float last = 0;
		for (float c = 0.05f; c < 1; c += 0.05f) {
			float g = FrostTexture.glint(c);
			assertTrue(g < c, "glints lag the haze at " + c);
			assertTrue(g >= last, "glints grow at " + c);
			last = g;
		}
	}

	@Test
	void blocksAreMirroredEveryWayAndAlwaysTheSameForTheSameBlock() {
		int[] seen = new int[4];
		for (int x = -20; x < 20; x++)
			for (int face = 0; face < 9; face++) {
				int variant = FrostTexture.variant(x, 64, 7, face);
				assertTrue(variant >= 0 && variant < 4);
				assertEquals(variant, FrostTexture.variant(x, 64, 7, face));
				seen[variant]++;
			}
		for (int variant = 0; variant < 4; variant++)
			assertTrue(seen[variant] > 40, "variant " + variant + " seen " + seen[variant] + " times of 360");
		assertEquals(0.25f, FrostTexture.mirror(0, 1, 0.25f), 1e-6f);
		assertEquals(0.75f, FrostTexture.mirror(1, 1, 0.25f), 1e-6f);
		assertEquals(0.25f, FrostTexture.mirror(1, 2, 0.25f), 1e-6f);
	}

	@Test
	void theHazeIsSeeThroughEverywhereAndTheGlintsAreSparse() throws IOException {
		BufferedImage albedo = ImageIO.read(BLOCK.resolve("frost.png")
			.toFile());
		int size = albedo.getHeight();
		assertEquals(size * FrostTexture.LAYERS, albedo.getWidth(), "one tile to each layer");
		assertTrue(size >= 32, "finer than a block texture, so the glints are needles, not blobs");
		long hazeAlpha = 0;
		int glints = 0;
		for (int y = 0; y < size; y++)
			for (int x = 0; x < size; x++) {
				int haze = albedo.getRGB(FrostTexture.HAZE * size + x, y) >>> 24;
				assertTrue(haze > 20 && haze < 230, "the haze at " + x + "," + y + " is there but see-through: " + haze);
				hazeAlpha += haze;
				if (albedo.getRGB(FrostTexture.GLINT * size + x, y) >>> 24 > 0)
					glints++;
			}
		double mean = hazeAlpha / (255.0 * size * size);
		assertTrue(mean > 0.3 && mean < 0.6, "the haze dulls the metal without hiding it: mean opacity " + mean);
		assertTrue(glints > size * size / 50 && glints < size * size / 4, "glints are sparse: " + glints);
		for (String map : new String[] {"frost_n.png", "frost_s.png"}) {
			BufferedImage image = ImageIO.read(BLOCK.resolve(map)
				.toFile());
			assertEquals(albedo.getWidth(), image.getWidth(), map);
			assertEquals(albedo.getHeight(), image.getHeight(), map);
		}
	}
}
