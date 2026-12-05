package com.createengines.content.effects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ParticleLayerOrderTest {

	@Test
	void flamesDrawOverSmoke() {
		assertTrue(ParticleLayerOrder.GAS.ordinal() < ParticleLayerOrder.FLAME.ordinal());
		assertTrue(ParticleLayerOrder.GAS.writesDepth(), "clouds are drawn after particles and would paint over smoke");
		assertFalse(ParticleLayerOrder.FLAME.additive());
	}

	@Test
	void gasDepthLiesBehindThePuffWithoutMovingItOnScreen() {
		for (double distance : new double[] {0.5, 2, 10, 100}) {
			double scale = ParticleLayerOrder.gasPushScale(distance);
			assertEquals(ParticleLayerOrder.GAS_DEPTH_PUSH, distance * scale - distance, 1.0e-9);
		}
		assertEquals(1, ParticleLayerOrder.gasPushScale(0), "a puff on the camera is left alone");
	}

	@Test
	void instancesSortAsTheParticleEngineDrawsThem() {
		for (int run = 0; run < 100; run++) {
			Object[] drawn = ParticleLayerOrder.inDrawOrder(new Object[] {new Object(), new Object(), new Object()});
			for (int i = 1; i < drawn.length; i++)
				assertTrue(System.identityHashCode(drawn[i - 1]) <= System.identityHashCode(drawn[i]));
		}
	}
}
