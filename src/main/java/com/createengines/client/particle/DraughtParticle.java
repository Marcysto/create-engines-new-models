package com.createengines.client.particle;

import com.createengines.content.effects.DraughtParticleOptions;
import com.createengines.content.effects.IntakeDraw;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * A wisp of air drawn into an intake: a faint streak, stretched the way it goes, that creeps in from the air in front of
 * the mouth and rushes in over the last stretch ({@link IntakeDraw}), gone as it reaches the mouth. It is lit as the world
 * around it is, so it does not glow in the dark, and is a pale grey rather than white, so a shader pack's bloom does not
 * catch it. It comes into being by growing from a line, not by fading in from nothing: a shader pack drops the faintest
 * parts of a see-through particle, which would make one fading in pop into being.
 */
public class DraughtParticle extends StreakParticle {

	/** Half its width, in blocks, once grown. */
	private static final float WIDTH = 0.014f;
	/** How solid it is, kept above the least a shader pack still draws. */
	private static final float SOLID = 0.24f;
	/** Shares of its way over which it grows from a line, and over which it narrows into the mouth. */
	private static final float GROWING = 0.35f;
	private static final float NARROWING = 0.85f;

	private final double mouthX, mouthY, mouthZ;
	private final double offX, offY, offZ;
	private final int ticks;

	protected DraughtParticle(ClientLevel level, double x, double y, double z, double toMouthX, double toMouthY,
							  double toMouthZ, int ticks) {
		super(level, x, y, z, 0, 0, 0);
		mouthX = x + toMouthX;
		mouthY = y + toMouthY;
		mouthZ = z + toMouthZ;
		offX = -toMouthX;
		offY = -toMouthY;
		offZ = -toMouthZ;
		this.ticks = Math.max(1, ticks);
		lifetime = this.ticks;
		hasPhysics = false;
		gravity = 0;
		quadSize = WIDTH * (0.8f + random.nextFloat() * 0.4f);
		// Pale, a little cool, never quite the same grey twice
		float shade = 0.68f + random.nextFloat() * 0.1f;
		rCol = shade;
		gCol = shade + 0.03f;
		bCol = shade + 0.07f;
		alpha = SOLID;
	}

	/** Half its length at the least, as a share of a block, and the most; in between, three ticks of its travel. */
	private static final double SHORTEST = 0.05;
	private static final double LONGEST = 0.16;

	/**
	 * A line of the flow rather than a picture of one tick: even creeping in it is a short dash along the way it goes, and
	 * it lengthens as it rushes.
	 */
	@Override
	protected double halfLength(double width, double speed) {
		return Math.max(Math.max(width, SHORTEST), Math.min(LONGEST, speed * 2));
	}

	@Override
	protected int getLightColor(float partialTick) {
		BlockPos at = BlockPos.containing(x, y, z);
		return level.hasChunkAt(at) ? LevelRenderer.getLightColor(level, at) : 0;
	}

	@Override
	public float getQuadSize(float partialTick) {
		float way = Mth.clamp((age + partialTick) / ticks, 0, 1);
		float grown = Math.min(1, way / GROWING);
		float narrowed = way < NARROWING ? 1 : 1 - (way - NARROWING) / (1 - NARROWING) * 0.7f;
		return quadSize * grown * narrowed;
	}

	/** Moves along its way by hand: where it is follows from how long it has been drawn in, not from a speed. */
	@Override
	public void tick() {
		xo = x;
		yo = y;
		zo = z;
		if (++age >= ticks) {
			remove();
			return;
		}
		float left = IntakeDraw.left(age, ticks);
		setPos(mouthX + offX * left, mouthY + offY * left, mouthZ + offZ * left);
		// The streak is drawn along the way it went this tick and as long as that
		xd = x - xo;
		yd = y - yo;
		zd = z - zo;
	}

	public static class Provider implements ParticleProvider<DraughtParticleOptions> {

		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(DraughtParticleOptions options, ClientLevel level, double x, double y, double z,
									   double toMouthX, double toMouthY, double toMouthZ) {
			DraughtParticle draught = new DraughtParticle(level, x, y, z, toMouthX, toMouthY, toMouthZ, options.ticks());
			draught.pickSprite(sprites);
			return draught;
		}
	}
}
