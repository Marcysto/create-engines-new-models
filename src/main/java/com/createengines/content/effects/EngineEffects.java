package com.createengines.content.effects;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.createengines.client.RainCaps;
import com.createengines.config.CEClientConfig;
import com.createengines.content.EngineNoteSound;
import com.createengines.content.NoteCue;
import com.createengines.content.raincap.RainCapBlock;
import com.createengines.content.airflow.PortOpeningBlock;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.CylinderStatus;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.Muffling;
import com.createengines.engine.sim.CycleResult;
import com.createengines.engine.sim.Thermal;
import com.createengines.engine.topology.CylinderFault;
import com.createengines.registry.CESounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What a running engine throws into the world around it: exhaust at its outlets, the draught at its intakes, steam and
 * heat off its heads, sparks. Called from the blocks' client ticks, at the moments their moving parts say, so everything
 * here only reads the level and adds particles and sounds to it.
 */
public final class EngineEffects {

	/** How far in front of an opening's centre its gas appears: just clear of its mouth. */
	private static final double MOUTH = 0.55;
	/** Block temperature above which rain steams off a head, and above which a running one shimmers. */
	private static final float STEAMING = 0.35f;
	private static final float SHIMMERING = 0.62f;
	/** Cylinders past which each firing throws fewer puffs. */
	private static final int SPARING_FROM = 4;
	/** Create's usual speed limit, against which an engine's speed is reckoned for effects. */
	private static final float TOP_RPM = 256;

	/** Flashes waiting for their bang to be heard from an engine's note. */
	private static final HeldFlashes HELD = new HeldFlashes();

	private EngineEffects() {
	}

	/** Shows the flashes whose bangs are heard by now; once a client tick. */
	public static void tickFlashes() {
		HELD.tick(System.nanoTime());
	}

	/** Forgets the flashes still waiting, for when the player leaves a world. */
	public static void clearFlashes() {
		HELD.clear();
	}

	/** Shows {@code flash} when {@code cue}'s bang is heard, or at once for a bang that is not a note's. */
	private static void withBang(@Nullable NoteCue cue, Runnable flash) {
		if (cue == null)
			flash.run();
		else
			HELD.add(cue, System.nanoTime(), flash);
	}

	/**
	 * One cylinder's exhaust stroke, out of one of the outlets its exhaust reaches: smoke as {@link ExhaustLook} says
	 * the charge burned, now and then with flame, or the crack of an afterfire. An outlet underwater bubbles instead.
	 *
	 * @param crank a crankshaft block of the cylinder's engine, for what the engine is doing; without one the smoke
	 *              is that of a warm engine on a middling load
	 */
	public static void exhaust(Level level, CylinderStatus status, @Nullable CrankshaftBlockEntity crank) {
		Opening outlet = pick(level, status.exhaustOutlets());
		// A rain cap on the pipe's end flaps with the pulse, whether or not there is smoke to see
		if (outlet != null && !outlet.flooded && outlet.open && !CylinderFault.exhaustShut(status.faults())
			&& level.getBlockState(outlet.cap)
			.getBlock() instanceof RainCapBlock)
			RainCaps.pulse(level, outlet.cap);
		if (!CEClientConfig.particles())
			return;
		// Past 48 blocks nothing below can be seen (particles) or heard (the knock and afterfire are quieter than the
		// bang, which already stops at 48), so none of it is built
		if (outlet == null || !nearViewer(level, outlet.at.x, outlet.at.y, outlet.at.z, 48))
			return;
		if (outlet.flooded) {
			bubble(level, outlet);
			return;
		}
		if (CylinderFault.exhaustShut(status.faults()) || !outlet.open)
			return;

		EngineSummary engine = crank == null ? null : crank.engineSummary();
		ExhaustLook look = ExhaustLook.of(describe(status, engine, crank != null && crank.catching()));
		if (look.puffs() == 0)
			return;
		RandomSource random = level.random;
		GasParticleOptions gas = new GasParticleOptions(look.red(), look.green(), look.blue(), look.scale(), look.alpha(),
			look.lift(), look.lifetime());
		// A big engine fires so often that its puffs run together: each firing throws fewer, so sixteen cylinders make
		// a thicker plume than four without making four times the particles
		if (engine != null && SmokeRing.rings(engine.cylinders(), engine.rpm(), status.rich(),
			engine.availableTorque() > 0 ? engine.loadTorque() / engine.availableTorque() : 0)) {
			ring(level, outlet, look);
			return;
		}
		int puffs = look.puffs();
		if (engine != null && engine.cylinders() > SPARING_FROM)
			puffs = Math.max(1, Math.round(puffs * (float) SPARING_FROM / engine.cylinders()));
		// Blown out as fast as a real engine blows it and stopped by the air within a block or two: a few firings a second
		// leave as separate puffs that stall quickly, many run together into a jet that carries further
		GasParticleOptions blown = gas.blown(engine == null ? ExhaustJet.PUFF_DECAY
			: ExhaustJet.decay(ExhaustJet.firingsPerSecond(engine.cylinders(), engine.rpm(), status.exhaustOutlets()
				.size())));
		for (int i = 0; i < puffs; i++) {
			// Each puff of a firing leaves a little slower than the one before, so they string out along the way they go,
			// and the jet spreads as it goes, about ten degrees either side
			double speed = look.speed() * (1.15 - 0.5 * i / puffs + random.nextDouble() * 0.15);
			Vec3 velocity = outlet.normal.scale(speed)
				.add(jitter(random, 0.35 * speed));
			Vec3 at = outlet.at.add(jitter(random, 0.2));
			level.addParticle(blown, at.x, at.y, at.z, velocity.x, velocity.y, velocity.z);
		}

		BlockPos primary = crank == null ? null : crank.primaryPos();
		// Boost lit the charge early: a spit of burning gas from the pipe and orange flashes
		if (random.nextFloat() < ExhaustLook.preignitionRattle(status.preignition())) {
			float volume = CEClientConfig.mechanicalVolume();
			NoteCue cue = null;
			// A note playing this engine has the spit itself, out of its own pipe
			if (volume > 0) {
				float pitch = Pitches.near(1, random.nextFloat());
				cue = EngineNoteSound.spit(primary, 0.3f * volume, pitch);
				if (cue == null)
					level.playLocalSound(outlet.at.x, outlet.at.y, outlet.at.z, CESounds.EXHAUST_SPIT.get(),
						SoundSource.BLOCKS, 0.3f * volume, pitch, false);
			}
			Opening from = outlet;
			withBang(cue, () -> ExhaustFire.flames(level, from.at, from.normal, 3, 0.2, status.flame()));
		}

		float roll = random.nextFloat();
		if (roll < look.pop() && backfireAllowed(level, primary))
			afterfire(level, primary, outlet.at, outlet.normal,
				ExhaustLook.BACKFIRE_LOUDNESS * Muffling.volume(engine == null ? 0 : engine.muffling()), 1, () -> {
				}, status.flame());
		else if (roll < look.pop() + look.flame())
			ExhaustFire.flames(level, outlet.at, outlet.normal, look.flame() > 0.4f ? 4 : 2, 0.13 + 0.1 * look.flame(), status.flame());
	}

	/** Ticks an engine's cylinders stay quiet after one backfires: only anti-lag (at the turbo) makes them constant. */
	private static final long BACKFIRE_GAP = 60;
	private static final java.util.Map<Long, Long> NEXT_BACKFIRE = new java.util.HashMap<>();

	/** One backfire per engine every {@link #BACKFIRE_GAP} ticks, so a rich or misfiring engine cannot crackle nonstop. */
	private static boolean backfireAllowed(Level level, @Nullable BlockPos primary) {
		long now = level.getGameTime();
		long key = primary == null ? Long.MIN_VALUE : primary.asLong();
		Long next = NEXT_BACKFIRE.get(key);
		if (next != null && now < next && next - now <= BACKFIRE_GAP)
			return false;
		if (NEXT_BACKFIRE.size() > 256)
			NEXT_BACKFIRE.clear();
		NEXT_BACKFIRE.put(key, now + BACKFIRE_GAP);
		return true;
	}

	/** A slow single's firing, as a ring of puffs that travels out of the pipe and widens as it goes. */
	private static void ring(Level level, Opening outlet, ExhaustLook look) {
		double[][] ring = SmokeRing.velocities(new double[] {outlet.normal.x, outlet.normal.y, outlet.normal.z}, 0.06, 0.018);
		// Small, dense puffs, so the ring reads as a ring and not a cloud, and hanging on for longer than the usual smoke
		GasParticleOptions gas = new GasParticleOptions(look.red(), look.green(), look.blue(), 0.45f,
			Math.min(0.9f, look.alpha() + 0.15f), look.lift() * 0.4f, look.lifetime() + 14);
		for (double[] v : ring)
			level.addParticle(gas, outlet.at.x, outlet.at.y, outlet.at.z, v[0], v[1], v[2]);
	}

	private static ExhaustLook.Engine describe(CylinderStatus status, @Nullable EngineSummary engine, boolean catching) {
		CycleResult result = status.result();
		if (engine == null)
			return new ExhaustLook.Engine(result, status.rich(), status.lean(), status.mixture(), 0.5f, 0.3f,
				(float) Thermal.NORMAL, 0, result.fired(), false);
		float load = engine.availableTorque() > 0 ? Mth.clamp(engine.loadTorque() / engine.availableTorque(), 0, 1.3f) : 0;
		boolean burning = engine.state() == EngineState.RUNNING || engine.state() == EngineState.OVERLOADED;
		return new ExhaustLook.Engine(result, status.rich(), status.lean(), status.mixture(), load,
			Math.abs(engine.rpm()) / TOP_RPM, engine.temperature(), engine.thinning(), burning && engine.firing() > 0,
			catching);
	}

	/**
	 * Unburned fuel going off in a hot pipe: a crack, a burst of flame and a scatter of sparks, out along {@code normal}.
	 * The crack is one of the engine's bangs, so it follows that volume setting. The note of the engine whose primary
	 * crankshaft is at {@code primary} plays it if it can, so it rings that engine's pipe. {@code alsoShown} runs along with the
	 * flash, for fire the same bang shows somewhere else.
	 */
	public static void afterfire(Level level, @Nullable BlockPos primary, Vec3 at, Vec3 normal, float loudness,
		float pitch, Runnable alsoShown) {
		afterfire(level, primary, at, normal, loudness, pitch, alsoShown, FlameKind.GASOLINE);
	}

	/** As above, with the fire in the colours of the fuel that is burning. */
	public static void afterfire(Level level, @Nullable BlockPos primary, Vec3 at, Vec3 normal, float loudness,
		float pitch, Runnable alsoShown, FlameKind kind) {
		RandomSource random = level.random;
		float volume = CEClientConfig.bangVolume();
		NoteCue cue = null;
		if (volume > 0) {
			float varied = Pitches.near(pitch, random.nextFloat());
			cue = EngineNoteSound.pop(primary, loudness * volume, varied);
			if (cue == null)
				level.playLocalSound(at.x, at.y, at.z, CESounds.EXHAUST_POP.get(), SoundSource.BLOCKS, loudness * volume,
					varied, false);
		}
		if (!CEClientConfig.particles())
			return;
		withBang(cue, () -> {
			ExhaustFire.backfire(level, at, normal, kind);
			alsoShown.run();
		});
	}

	/**
	 * A tongue of fire out of one of {@code openings} at random, for fuel burned further up the pipe. Nothing comes out of
	 * one that is covered or underwater. No more sparks than any lick of flame has.
	 */
	public static void flamesFromOutlet(Level level, List<BlockPos> openings, int count, double speed) {
		Opening outlet = pick(level, openings);
		if (outlet != null && outlet.open && !outlet.flooded)
			ExhaustFire.flames(level, outlet.at, outlet.normal, count, speed);
	}

	/** An engine drowning: a burst of white steam from the block at {@code at} and a hard clunk as it seizes up on water. */
	public static void floodedStall(Level level, BlockPos at) {
		RandomSource random = level.random;
		float volume = CEClientConfig.mechanicalVolume();
		if (volume > 0) {
			level.playLocalSound(at, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, SoundSource.BLOCKS, 0.8f * volume, 0.6f, false);
			level.playLocalSound(at, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7f * volume, 0.8f, false);
			level.playLocalSound(at, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.3f * volume, 0.5f, false);
		}
		if (!CEClientConfig.particles())
			return;
		for (int i = 0; i < 14; i++) {
			Vec3 from = Vec3.atCenterOf(at)
				.add(jitter(random, 1.6));
			level.addParticle(new GasParticleOptions(0.95f, 0.95f, 0.96f, 1.2f, 0.7f, 0.4f, 30), from.x, from.y, from.z,
				(random.nextDouble() - 0.5) * 0.08, 0.05 + random.nextDouble() * 0.05, (random.nextDouble() - 0.5) * 0.08);
		}
	}

	/** Oil smoke breathing out of the crankcase of an engine whose bearings are running dry, around the crank at {@code at}. */
	public static void crankcaseSmoke(Level level, Vec3 at) {
		if (!CEClientConfig.particles())
			return;
		RandomSource random = level.random;
		Vec3 from = at.add(jitter(random, 0.9));
		level.addParticle(new GasParticleOptions(0.35f, 0.36f, 0.4f, 0.8f, 0.5f, 0.3f, 30), from.x, from.y, from.z, 0, 0.04, 0);
	}

	/**
	 * One cylinder's intake stroke, at one of the intakes its air comes through: a wisp of the air in front of the mouth
	 * drawn into it, faster as the engine turns faster. An intake underwater bubbles instead, and a covered one is still.
	 */
	public static void draught(Level level, CylinderStatus status, @Nullable EngineSummary engine) {
		if (!CEClientConfig.particles())
			return;
		Opening inlet = pick(level, status.intakeInlets());
		// Everything below is particles, which the game drops beyond 32 blocks of the camera
		if (inlet == null || !nearViewer(level, inlet.at.x, inlet.at.y, inlet.at.z, 40))
			return;
		if (inlet.flooded) {
			bubble(level, inlet);
			return;
		}
		if (CylinderFault.intakeShut(status.faults()) || !inlet.open)
			return;
		RandomSource random = level.random;
		float rev = engine == null ? 0.3f : Mth.clamp(Math.abs(engine.rpm()) / TOP_RPM, 0, 1);
		// A charge too lean to light is still burning when the valve opens, and a lick of it spits back out of the mouth
		float spit = ExhaustLook.intakeSpit(status.result(), engine != null && engine.firing() > 0,
			engine == null ? 0 : engine.temperature());
		if (spit > 0 && random.nextFloat() < spit) {
			ExhaustFire.flames(level, inlet.at, inlet.normal, 2, 0.1);
			ExhaustFire.sparks(level, inlet.at, inlet.normal.scale(0.12), 1, 0.08);
		}
		// Burned gas with nowhere to go comes back out the way the air went in
		if (ExhaustLook.chuffsBack(CylinderFault.exhaustShut(status.faults()), false) && random.nextFloat() < 0.7f) {
			for (int i = 0; i < 2; i++) {
				Vec3 velocity = inlet.normal.scale(0.05 + random.nextDouble() * 0.03)
					.add(jitter(random, 0.02));
				Vec3 at = inlet.at.add(jitter(random, 0.2));
				level.addParticle(new GasParticleOptions(0.3f, 0.3f, 0.3f, 0.9f, 0.55f, 0.15f, 28), at.x, at.y, at.z, velocity.x,
					velocity.y, velocity.z);
			}
			return;
		}
		// Wisps of the air in front of the mouth, drawn in from all round its front: creeping a block out, rushing over
		// the last stretch, faster as the engine turns faster and works harder
		float load = engine == null || engine.availableTorque() <= 0 ? 0.3f
			: Mth.clamp(engine.loadTorque() / engine.availableTorque(), 0, 1);
		float mouthSpeed = IntakeDraw.mouthSpeed(rev, 0.25f + 0.75f * load);
		// One wisp a stroke at most, now and then none, so the draught is a sparse few streaks and not a swarm
		int wisps = random.nextFloat() < (rev > 0.5f ? 0.7f : 0.4f) ? 1 : 0;
		for (int i = 0; i < wisps; i++) {
			Vec3 out = frontOf(random, inlet.normal);
			double from = 0.45 + random.nextDouble() * 0.55;
			Vec3 at = inlet.at.add(out.scale(from));
			// Air inside a block is not drawn from: the wisp would come out of the wall
			if (!level.getBlockState(BlockPos.containing(at))
				.getCollisionShape(level, BlockPos.containing(at))
				.isEmpty())
				continue;
			Vec3 toMouth = inlet.at.subtract(at);
			level.addParticle(new DraughtParticleOptions(IntakeDraw.ticksToMouth((float) from, mouthSpeed)), at.x, at.y,
				at.z, toMouth.x, toMouth.y, toMouth.z);
		}
	}

	/** A way out of a mouth facing {@code normal}, at random over the half of all ways in front of it, more often straight out. */
	private static Vec3 frontOf(RandomSource random, Vec3 normal) {
		Vec3 way = jitter(random, 2).add(normal.scale(0.6 + random.nextDouble()));
		if (way.dot(normal) < 0.15)
			way = way.add(normal.scale(0.15 - way.dot(normal)));
		return way.normalize();
	}

	/**
	 * Where the air of the cylinder with {@code status} is drawn in: just off an open side of one of its air intakes, or
	 * null if none is open (every one covered or underwater), in which case there is nothing to roar.
	 */
	public static @Nullable Vec3 openMouth(Level level, CylinderStatus status) {
		if (CylinderFault.intakeShut(status.faults()))
			return null;
		for (BlockPos pos : status.intakeInlets()) {
			BlockState state = level.getBlockState(pos);
			if (!(state.getBlock() instanceof PortOpeningBlock) || PortOpeningBlock.isFlooded(level, pos, state))
				continue;
			List<Direction> open = PortOpeningBlock.openSides(level, pos, state);
			if (!open.isEmpty())
				return Vec3.atCenterOf(pos)
					.add(Vec3.atLowerCornerOf(open.get(0)
						.getNormal())
						.scale(MOUTH));
		}
		return null;
	}

	/**
	 * An engine turning with an intake or an exhaust underwater: a stream of bubbles from one of the drowned mouths.
	 * Meant to be called a few times a second for as long as the crank turns.
	 */
	public static void flooded(Level level, CylinderStatus status) {
		if (!CEClientConfig.particles())
			return;
		Opening opening = pick(level, level.random.nextBoolean() ? status.intakeInlets() : status.exhaustOutlets());
		if (opening != null && opening.flooded)
			bubble(level, opening);
	}

	/**
	 * An engine turning underwater: bubbles off one of the faces of the cylinder, head or housing at {@code block} that
	 * has water against it. Meant to be called a few times a second for as long as the crank turns.
	 */
	public static void submerged(Level level, BlockPos block) {
		if (!CEClientConfig.particles())
			return;
		RandomSource random = level.random;
		Direction side = Direction.getRandom(random);
		if (level.getFluidState(block.relative(side))
			.isEmpty())
			return;
		Vec3 normal = Vec3.atLowerCornerOf(side.getNormal());
		bubble(level, new Opening(Vec3.atCenterOf(block)
			.add(normal.scale(MOUTH))
			.add(jitter(random, 0.6)
				.multiply(1 - Math.abs(normal.x), 1 - Math.abs(normal.y), 1 - Math.abs(normal.z))),
			normal, true, false, block.relative(side)));
	}

	/** What an opening underwater does when the engine turns: nothing gets through but a few bubbles. */
	private static void bubble(Level level, Opening opening) {
		RandomSource random = level.random;
		Vec3 from = opening.at.add(opening.normal.scale(0.12));
		for (int i = 0; i < 3; i++) {
			Vec3 at = from.add(jitter(random, 0.3));
			level.addParticle(ParticleTypes.BUBBLE, at.x, at.y, at.z, opening.normal.x * 0.1, 0.06 + opening.normal.y * 0.1,
				opening.normal.z * 0.1);
		}
		if (random.nextInt(6) == 0)
			level.playLocalSound(from.x, from.y, from.z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS,
				0.3f * CEClientConfig.mechanicalVolume(), 0.8f + random.nextFloat() * 0.4f, false);
	}

	/**
	 * A pinch of dust shaken loose from the top of a rough engine's block at {@code block}, falling off its edge. Meant to be
	 * called a few times a second; a smooth engine sheds none.
	 */
	public static void rockDust(Level level, BlockPos block, @Nullable EngineSummary engine) {
		if (engine == null || !CEClientConfig.particles() || !CEClientConfig.engineShake() || !(engine.state() == EngineState.RUNNING
			|| engine.state() == EngineState.OVERLOADED) || !nearViewer(level, block)
			|| level.random.nextFloat() >= EngineRock.dustChance(engine.roughness()) * CEClientConfig.engineShakeStrength())
			return;
		RandomSource random = level.random;
		// Off a face with air against it, picked from a random start: dust inside or behind other blocks is never seen
		int start = random.nextInt(6);
		for (int i = 0; i < 6; i++) {
			Direction face = Direction.values()[(start + i) % 6];
			if (!level.getBlockState(block.relative(face))
				.isAir())
				continue;
			Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
			Vec3 at = Vec3.atCenterOf(block)
				.add(normal.scale(0.52))
				.add(jitter(random, 0.8)
					.multiply(1 - Math.abs(normal.x), 1 - Math.abs(normal.y), 1 - Math.abs(normal.z)));
			// Grey-brown flecks that fall away from the block and thin out
			level.addParticle(new GasParticleOptions(0.5f, 0.45f, 0.38f, 0.4f, 0.75f, -0.03f, 26), at.x, at.y, at.z,
				normal.x * 0.015, normal.y * 0.015 - 0.01, normal.z * 0.015);
			return;
		}
	}

	/**
	 * The heat coming off a head or a rotor housing, shown above the block: rain boils off it with a hiss while it is
	 * hot, and a running engine with no coolant to keep it down shimmers. Meant to be called a few times a second.
	 */
	public static void heat(Level level, BlockPos block, @Nullable EngineSummary engine) {
		if (engine == null || engine.temperature() < STEAMING || !CEClientConfig.particles() || !CEClientConfig.heatSteam() || !nearViewer(level, block))
			return;
		BlockPos above = block.above();
		if (!level.getBlockState(above)
			.isAir())
			return;
		RandomSource random = level.random;
		float heat = Math.min(1, engine.temperature() / (float) Thermal.NORMAL);
		double x = block.getX() + 0.15 + random.nextDouble() * 0.7;
		double y = block.getY() + 1.03;
		double z = block.getZ() + 0.15 + random.nextDouble() * 0.7;
		// Rain falls where the engine is in the world, which on a moving structure is not where its plot is
		if (level.isRainingAt(com.createengines.compat.sable.SableCompat.worldBlockPos(level, above))) {
			if (random.nextFloat() >= 0.9f * heat)
				return;
			level.addParticle(new GasParticleOptions(0.95f, 0.95f, 0.96f, 0.6f, 0.6f, 0.22f, 18), x, y, z,
				(random.nextDouble() - 0.5) * 0.02, 0.02, (random.nextDouble() - 0.5) * 0.02);
			if (random.nextFloat() < 0.08f)
				level.playLocalSound(x, y, z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS,
					0.1f * CEClientConfig.mechanicalVolume(), 1.8f + random.nextFloat() * 0.4f, false);
			return;
		}
		boolean turning = engine.state() == EngineState.RUNNING || engine.state() == EngineState.OVERLOADED;
		// An overheating block steams, harder the hotter it is
		if (engine.temperature() >= Thermal.OVERHEATING) {
			boolean critical = engine.temperature() >= Thermal.CRITICAL;
			if (random.nextFloat() < (critical ? 0.5f : 0.25f))
				level.addParticle(new GasParticleOptions(0.95f, 0.95f, 0.96f, 0.7f, 0.4f, 0.5f, 24), x, y, z,
					(random.nextDouble() - 0.5) * 0.02, 0.05, (random.nextDouble() - 0.5) * 0.02);
		}
		// A block still giving up its heat shimmers faintly, and a little longer than it takes to stop being hot
		boolean shimmers = turning ? engine.temperature() >= SHIMMERING : engine.cooling() && engine.temperature() >= SHIMMERING - 0.12f;
		if (shimmers && random.nextFloat() < (turning ? 0.12f : 0.05f))
			level.addParticle(new GasParticleOptions(0.9f, 0.9f, 0.9f, 0.5f, 0.24f, 0.7f, 26), x, y, z, 0, 0.02, 0);
	}

	/**
	 * Every player counts as a viewer, a spectator included: {@code getNearestPlayer(.., false)} skips spectators, so someone
	 * flying about in spectator mode (or a camera such as the trailer's) saw no exhaust, steam or sparks at all.
	 */
	public static final java.util.function.Predicate<net.minecraft.world.entity.Entity> SPECTATORS_TOO = e -> true;

	/**
	 * Whether anyone could see a particle at {@code at}. Ordinary particles more than 32 blocks from the camera are
	 * dropped by the game on spawn, so a cylinder farther than that from every player (40, to cover a third-person
	 * camera) skips building them. It only ever lets more work through, never less than the game would show.
	 */
	private static boolean nearViewer(Level level, BlockPos at) {
		return nearViewer(level, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 40);
	}

	private static boolean nearViewer(Level level, double x, double y, double z, double range) {
		return level.getNearestPlayer(x, y, z, range, SPECTATORS_TOO) != null;
	}

	/** One of {@code openings} at random, as it stands in the world; null if it is no longer an opening. */
	private static @Nullable Opening pick(Level level, List<BlockPos> openings) {
		if (openings.isEmpty())
			return null;
		BlockPos pos = openings.get(level.random.nextInt(openings.size()));
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof PortOpeningBlock))
			return null;
		// An intake is breathed through any of its open sides, a different one each time
		List<Direction> open = PortOpeningBlock.openSides(level, pos, state);
		Direction mouth = open.isEmpty() ? state.getValue(PortOpeningBlock.FACING)
			: open.get(level.random.nextInt(open.size()));
		boolean flooded = PortOpeningBlock.isFlooded(level, pos, state);
		// The water over an intake is where its bubbles are
		if (flooded && !level.getFluidState(pos.above())
			.isEmpty())
			mouth = Direction.UP;
		Vec3 normal = Vec3.atLowerCornerOf(mouth.getNormal());
		return new Opening(Vec3.atCenterOf(pos)
			.add(normal.scale(MOUTH)), normal, flooded, !open.isEmpty(), pos.relative(mouth));
	}

	/** An opening's mouth: the point just in front of it, the way it faces, and whether anything can pass. */
	private record Opening(Vec3 at, Vec3 normal, boolean flooded, boolean open, BlockPos cap) {
	}

	private static Vec3 jitter(RandomSource random, double size) {
		return new Vec3((random.nextDouble() - 0.5) * size, (random.nextDouble() - 0.5) * size,
			(random.nextDouble() - 0.5) * size);
	}
}
