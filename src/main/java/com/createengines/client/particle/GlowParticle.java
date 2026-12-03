package com.createengines.client.particle;

import com.createengines.content.effects.GlowParticleOptions;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;

/**
 * A soft blob that blends from one colour to another as it ages: the flame, hot charge and air inside a cylinder. The
 * additive kind is added to what is behind it, so overlapping blobs build up to white-hot like real flame, and is lit
 * as brightly as fire whatever the light. The other kind is plain haze.
 */
public class GlowParticle extends TextureSheetParticle {

	private final GlowParticleOptions options;

	protected GlowParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed,
						   GlowParticleOptions options, SpriteSet sprites) {
		super(level, x, y, z);
		this.options = options;
		xd = xSpeed;
		yd = ySpeed;
		zd = zSpeed;
		friction = 0.88f;
		// A heavy vapour settles; nothing else weighs anything
		gravity = options.weight() > 0 ? 0.07f * Mth.clamp(options.weight(), 0, 1) : 0;
		hasPhysics = false;
		quadSize = options.size() * (0.8f + random.nextFloat() * 0.4f);
		lifetime = Math.max(2, Math.round(options.lifetime() * (0.8f + random.nextFloat() * 0.4f)));
		roll = oRoll = random.nextFloat() * Mth.TWO_PI;
		rCol = options.from()
			.x();
		gCol = options.from()
			.y();
		bCol = options.from()
			.z();
		alpha = 0;
		pickSprite(sprites);
	}

	@Override
	public ParticleRenderType getRenderType() {
		return options.additive() ? ParticleLayer.GLOW : ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	@Override
	protected int getLightColor(float partialTick) {
		return options.additive() ? LightTexture.FULL_BRIGHT : super.getLightColor(partialTick);
	}

	@Override
	public float getQuadSize(float partialTick) {
		float life = Mth.clamp((age + partialTick) / lifetime, 0, 1);
		return quadSize * Mth.lerp(life, 1, options.growth());
	}

	@Override
	public void tick() {
		// Swirling turbulence: a smooth flow field that is nearly the same for neighbouring blobs, so a crowd of them
		// moves as one eddying cloud instead of a spray of unrelated dots
		double t = age * 0.35;
		double push = (0.006 + quadSize * 0.05) * (1 - 0.85 * Mth.clamp(options.weight(), 0, 1));
		xd += Math.sin(y * 19 + t + z * 7) * push;
		// A weighty vapour is not lifted: it only sways sideways as it sinks
		yd += Math.sin(z * 17 + t * 1.3 + x * 5) * push * (options.weight() > 0 ? 0.2 : 1);
		zd += Math.sin(x * 21 + t * 0.8 + y * 6) * push;
		oRoll = roll;
		roll += 0.04f * (random.nextFloat() - 0.3f);
		super.tick();
		if (removed)
			return;
		float life = (float) age / lifetime;
		rCol = Mth.lerp(life, options.from()
			.x(), options.to()
				.x());
		gCol = Mth.lerp(life, options.from()
			.y(), options.to()
				.y());
		bCol = Mth.lerp(life, options.from()
			.z(), options.to()
				.z());
		float fadeOut = 1 - life * life;
		alpha = options.alpha() * Math.min(1, (age + 1) / 2f) * fadeOut;
	}

	public static class Provider implements ParticleProvider<GlowParticleOptions> {

		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(GlowParticleOptions options, ClientLevel level, double x, double y, double z,
									   double xSpeed, double ySpeed, double zSpeed) {
			return new GlowParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, options, sprites);
		}
	}
}
