package com.createengines.content.turbo;

import java.util.List;

import com.createengines.config.CEClientConfig;
import com.createengines.content.effects.GasParticleOptions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * Client only: a leaking turbo seal's own look, so it reads at range. Thick, oily, blue-black smoke that billows high out of the
 * exhaust, and drops of oil spat from the turbo itself.
 */
final class SealLeakEffects {

	private SealLeakEffects() {
	}

	static void smoke(Level level, BlockPos turbo, List<BlockPos> outlets) {
		if (!CEClientConfig.particles())
			return;
		RandomSource random = level.random;
		// From the exhaust's openings; from the turbo itself if the engine has not named any
		BlockPos from = outlets.isEmpty() ? turbo : outlets.get(random.nextInt(outlets.size()));
		GasParticleOptions smoke = new GasParticleOptions(0.06f, 0.06f, 0.11f, 0.85f, 1.1f, 0.4f, 45);
		for (int i = 0; i < 3; i++)
			if (random.nextDouble() < CEClientConfig.effectDensity())
				level.addParticle(smoke, from.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.3, from.getY() + 0.8,
					from.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.06,
					0.08 + random.nextDouble() * 0.05, (random.nextDouble() - 0.5) * 0.06);
		if (random.nextInt(8) == 0 && random.nextDouble() < CEClientConfig.effectDensity())
			level.addParticle(ParticleTypes.SQUID_INK, turbo.getX() + random.nextDouble(), turbo.getY() + 0.9,
				turbo.getZ() + random.nextDouble(), 0, -0.02, 0);
	}
}
