package com.createengines.content.effects;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ParticleLayerOrderTest {

	@Test
	void flamesDrawOverSmoke() {
		assertTrue(ParticleLayerOrder.GAS.ordinal() < ParticleLayerOrder.FLAME.ordinal());
		assertFalse(ParticleLayerOrder.GAS.writesDepth(), "a nearer puff would cut the flame out");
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
