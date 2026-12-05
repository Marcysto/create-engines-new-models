package com.createengines.client.particle;

import com.createengines.content.effects.ExhaustJet;
import com.createengines.content.effects.GasParticleOptions;

import com.createengines.content.effects.ParticleLayerOrder;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A puff of gas. It leaves with the speed it is given and soon loses it, rises as fast as it is hot, swells to twice
 * the size it started and thins away as it goes. Each puff is one of a few white clouds drawn like vanilla's campfire
 * smoke ({@code tools/generate_textures.py}), tinted to its colour. Underwater it is gone at once: what comes out of
 * an opening there is bubbles. Exhaust blown out of a pipe ({@link GasParticleOptions#jet()}) leaves at the speed it is
 * given and is slowed along that way as a jet is ({@link ExhaustJet}), while the air's drift and its own rise act on it as
 * on any other puff; once the jet is spent, or it runs into a block, it only drifts.
 */
public class GasParticle extends TextureSheetParticle {

	/** Half the width, in blocks, a puff of scale 1 swells to: three times a puff of vanilla smoke. */
	private static final float FULL_SIZE = 0.3f;
	/** How much bigger a puff blown by a jet is than drifting gas of the same scale. */
	private static final float JET_SIZE = 1.5f;
	/** Share of its full size a puff starts at. */
	private static final float STARTING_SIZE = 0.45f;
	/** The upside-down gravity of vanilla smoke, which a lift of 1 matches. */
	private static final float VANILLA_SMOKE_LIFT = 0.25f;
	/** Ticks over which a new puff fades in, so it does not pop into being. */
	private static final float FADE_IN = 2;

	/** Scale of the draw in progress that moves the puff back along the line of sight; 1 at any other time. */
	private float push = 1;
	private final float solid;
	/** Where in its slow swirl this puff starts, so neighbours do not sway together. */
	private final float swirl;
	/** How the jet that blew it out slows (0 once it only drifts), its speed out of the pipe and the way it was sent. */
	private float jet;
	private final float exit;
	private final double alongX, alongY, alongZ;
	/** Its speed apart from the jet's: the air's drift and its own rise. */
	private double driftX, driftY, driftZ;

	protected GasParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed,
						  GasParticleOptions options, SpriteSet sprites) {
		super(level, x, y, z);
		this.solid = options.alpha();
		this.swirl = random.nextFloat() * Mth.TWO_PI;
		xd = xSpeed;
		yd = ySpeed;
		zd = zSpeed;
		double speed = Math.sqrt(xSpeed * xSpeed + ySpeed * ySpeed + zSpeed * zSpeed);
		jet = options.jet() > 0 && speed > ExhaustJet.SPENT ? options.jet() : 0;
		exit = (float) speed;
		alongX = jet > 0 ? xSpeed / speed : 0;
		alongY = jet > 0 ? ySpeed / speed : 0;
		alongZ = jet > 0 ? zSpeed / speed : 0;
		friction = 0.9f;
		gravity = -options.lift() * VANILLA_SMOKE_LIFT;
		// One puff is never quite the shade of the next
		float shade = 0.9f + random.nextFloat() * 0.2f;
		rCol = Mth.clamp(options.color()
			.x() * shade, 0, 1);
		gCol = Mth.clamp(options.color()
			.y() * shade, 0, 1);
		bCol = Mth.clamp(options.color()
			.z() * shade, 0, 1);
		alpha = 0;
		// Exhaust blown out of a pipe is bigger, so a puff is as wide as the jet that carries it
		quadSize = FULL_SIZE * options.scale() * (0.85f + random.nextFloat() * 0.3f) * (jet > 0 ? JET_SIZE : 1);
		lifetime = Math.max(2, Math.round(options.lifetime() * (0.8f + random.nextFloat() * 0.4f)));
		pickSprite(sprites);
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleLayer.GAS;
	}

	@Override
	public float getQuadSize(float partialTick) {
		float life = Mth.clamp((age + partialTick) / lifetime, 0, 1);
		return quadSize * (STARTING_SIZE + (1 - STARTING_SIZE) * (float) Math.sqrt(life)) * push;
	}

	/**
	 * Draws the puff farther along the line of sight, and bigger by as much, so it looks the same but its depth lies
	 * behind it ({@link ParticleLayerOrder#GAS}): clouds are hidden by it, yet a flame at the pipe mouth is not cut out.
	 */
	@Override
	public void render(VertexConsumer buffer, Camera camera, float partialTick) {
		Vec3 eye = camera.getPosition();
		double px = Mth.lerp(partialTick, xo, x), py = Mth.lerp(partialTick, yo, y), pz = Mth.lerp(partialTick, zo, z);
		double dx = px - eye.x, dy = py - eye.y, dz = pz - eye.z;
		double scale = ParticleLayerOrder.gasPushScale(Math.sqrt(dx * dx + dy * dy + dz * dz));
		double sx = x, sy = y, sz = z, sxo = xo, syo = yo, szo = zo;
		xo = x = eye.x + dx * scale;
		yo = y = eye.y + dy * scale;
		zo = z = eye.z + dz * scale;
		push = (float) scale;
		try {
			super.render(buffer, camera, partialTick);
		} finally {
			x = sx;
			y = sy;
			z = sz;
			xo = sxo;
			yo = syo;
			zo = szo;
			push = 1;
		}
	}

	@Override
	public void tick() {
		float blown = jet > 0 ? ExhaustJet.step(exit, jet, age) : 0;
		if (jet > 0) {
			xd = driftX + alongX * blown;
			yd = driftY + alongY * blown;
			zd = driftZ + alongZ * blown;
		}
		// Billowing: the older a puff, the more the air has hold of it
		float billow = 0.0025f * age / lifetime;
		xd += Mth.sin(age * 0.3f + swirl) * billow;
		zd += Mth.cos(age * 0.3f + swirl) * billow;
		super.tick();
		if (removed)
			return;
		if (jet > 0)
			unblow(blown);
		float life = (float) age / lifetime;
		alpha = solid * Math.min(1, age / FADE_IN) * (1 - life * life);
		if ((age & 3) == 0 && !level.getFluidState(BlockPos.containing(x, y, z))
			.isEmpty())
			remove();
	}

	/**
	 * Takes the jet's part back out of the speed the tick left, so the jet is not slowed twice. A block in the way stopped
	 * the puff on that side (the game zeroes that part of its speed), which ends the jet. So does its running out.
	 */
	private void unblow(float blown) {
		double carried = blown * friction;
		boolean stopped = xd == 0 && alongX != 0 || yd == 0 && alongY != 0 || zd == 0 && alongZ != 0;
		driftX = xd - alongX * carried;
		driftY = yd - alongY * carried;
		driftZ = zd - alongZ * carried;
		if (stopped || blown == 0) {
			jet = 0;
			xd = stopped ? 0 : driftX;
			yd = stopped ? 0 : driftY;
			zd = stopped ? 0 : driftZ;
		}
	}

	public static class Provider implements ParticleProvider<GasParticleOptions> {

		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(GasParticleOptions options, ClientLevel level, double x, double y, double z,
									   double xSpeed, double ySpeed, double zSpeed) {
			return new GasParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, options, sprites);
		}
	}
}
