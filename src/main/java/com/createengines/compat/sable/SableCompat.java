package com.createengines.compat.sable;

import org.slf4j.Logger;

import com.createengines.compat.deepseas.DeepSeasCompat;
import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/**
 * Sable (mod id {@value #MOD_ID}), the physics engine under Create Aeronautics: a moving structure is kept as real blocks in a
 * "plot" far from where it is drawn and where it is, so a block's own coordinates say nothing about where it is in the world.
 * Anything that asks "where is this engine" for the air, the sky or the sea has to project the position out of the plot first.
 * Optional and one way. Sable's types are named only in {@link SableBridge}, which is never loaded without the mod.
 */
public final class SableCompat {

	public static final String MOD_ID = "sable";

	private static final Logger LOGGER = LogUtils.getLogger();

	private static boolean broken;

	private SableCompat() {
	}

	public static boolean installed() {
		return !broken && ModList.get() != null && ModList.get()
			.isLoaded(MOD_ID);
	}

	/** Where {@code pos} really is in the world: itself, unless a moving structure holds it. A failure turns this off. */
	public static Vec3 worldPosition(Level level, BlockPos pos) {
		return worldPosition(level, Vec3.atCenterOf(pos));
	}

	/** The same for a point that need not be the middle of a block. */
	public static Vec3 worldPosition(Level level, Vec3 centre) {
		if (!installed())
			return centre;
		try {
			return SableBridge.project(level, centre);
		} catch (LinkageError | RuntimeException e) {
			broken = true;
			LOGGER.warn("Sable did not answer where a block is; engines will use the block's own height this session", e);
			return centre;
		}
	}

	/**
	 * The block cell of the world that the block at {@code pos} is in right now: {@code pos} itself unless a moving structure holds
	 * it. Used for what the world around an engine decides (the biome's cold, the rain, where the exhaust goes), none of which
	 * exists in the plot. Without Sable, or off a structure, this is {@code pos} and costs a check only.
	 */
	public static BlockPos worldBlockPos(Level level, BlockPos pos) {
		if (!installed())
			return pos;
		try {
			if (!SableBridge.inPlot(level, pos))
				return pos;
		} catch (LinkageError | RuntimeException e) {
			broken = true;
			LOGGER.warn("Sable did not answer whether a block is on a moving structure; engines will use block positions as they are this session", e);
			return pos;
		}
		return BlockPos.containing(worldPosition(level, pos));
	}

	/**
	 * Whether the block at {@code pos}, which is on a moving structure, has a fluid of the real world against any face. A plot has
	 * no sea, so an engine's own checks for water (which read the blocks beside it) would never see the one the structure is in.
	 * A block standing in a space that is kept dry (a sealed hull) is not wet; see {@link #sheltered}. False off a structure, and
	 * without Sable, so the ordinary check is all that applies there.
	 */
	public static boolean wetInWorld(Level level, BlockPos pos) {
		if (!onStructure(level, pos))
			return false;
		for (Direction side : Direction.values())
			if (fluidInWorldAt(level, pos.relative(side)))
				return !sheltered(level, pos);
		return false;
	}

	/**
	 * Whether the cell that {@code pos} (on a moving structure) is in, in the world, holds a fluid that reaches it: not one that
	 * a dry space keeps out. False off a structure.
	 */
	public static boolean fluidInWorldAt(Level level, BlockPos pos) {
		if (!onStructure(level, pos))
			return false;
		BlockPos cell = worldBlockPos(level, pos);
		return level.isLoaded(cell) && !level.getFluidState(cell)
			.isEmpty() && !keptDry(level, pos);
	}

	/**
	 * Whether the block at {@code pos} stands in a dry space. A mod that keeps a hull dry (Create: Atmospherics does) marks only
	 * the hull's air as dry, never the blocks in it, so the world cells of a floor or of the next cylinder along still read as
	 * sea. So a block with an open face is dry when that face looks into a dry space and no open face of it is in water, and a
	 * block closed in on all six sides is dry when there is dry space one block further. With no dry space nearby this is false,
	 * and the world's water counts as it always has.
	 */
	private static boolean sheltered(Level level, BlockPos pos) {
		boolean open = false;
		boolean dry = false;
		for (Direction side : Direction.values()) {
			BlockPos beside = pos.relative(side);
			if (!open(level, beside))
				continue;
			open = true;
			if (fluidInWorldAt(level, beside))
				return false;
			dry |= keptDry(level, beside);
		}
		if (open)
			return dry;
		for (Direction side : Direction.values())
			for (Direction further : Direction.values()) {
				BlockPos near = pos.relative(side)
					.relative(further);
				if (open(level, near) && keptDry(level, near))
					return true;
			}
		return false;
	}

	/** Whether water could stand in the plot's cell at {@code pos}: nothing there with a shape to keep it out. */
	private static boolean open(Level level, BlockPos pos) {
		return level.getBlockState(pos)
			.getCollisionShape(level, pos)
			.isEmpty();
	}

	/**
	 * Whether the world point that {@code pos} is at lies in a dry space: one registered with Sable, or a sealed compartment of
	 * Create: Deep Seas. A failure of either read turns that read off.
	 */
	private static boolean keptDry(Level level, BlockPos pos) {
		if (!installed())
			return false;
		Vec3 at = worldPosition(level, pos);
		return registeredDry(level, at) || DeepSeasCompat.keptDry(level, at);
	}

	private static boolean registeredDry(Level level, Vec3 at) {
		if (occlusionBroken)
			return false;
		try {
			return SableBridge.occluded(level, at);
		} catch (LinkageError | RuntimeException e) {
			occlusionBroken = true;
			LOGGER.warn("Sable did not answer whether a space is kept dry; water in the world will count inside hulls this session", e);
			return false;
		}
	}

	private static boolean occlusionBroken;

	/** Whether {@code pos} is in a moving structure's plot. */
	public static boolean onStructure(Level level, BlockPos pos) {
		if (!installed())
			return false;
		try {
			return SableBridge.inPlot(level, pos);
		} catch (LinkageError | RuntimeException e) {
			broken = true;
			LOGGER.warn("Sable did not answer whether a block is on a moving structure; engines will use block positions as they are this session", e);
			return false;
		}
	}

	private static boolean soundsBroken;

	/**
	 * What the sound engine knows {@code sound} (a sound instance) as. Sable plays a sound that starts on a moving structure
	 * inside a wrapper of its own, so the sound engine, asked about the instance we made, says it is not playing. Anything
	 * that asks whether one of our sounds is still going must ask about this. Typed as an object because the sound classes
	 * are the client's, which this class, loaded on a server too, may not name. {@code sound} itself off a structure, and
	 * without Sable.
	 */
	public static Object playedAs(Object sound) {
		if (soundsBroken || !installed())
			return sound;
		try {
			return SableSoundBridge.playedAs(sound);
		} catch (LinkageError | RuntimeException e) {
			soundsBroken = true;
			LOGGER.warn("Sable did not answer how it plays a sound; engine sounds on moving structures may stack this session", e);
			return sound;
		}
	}

	private static java.lang.invoke.MethodHandle airPressure;
	private static boolean airPressureTried;

	/**
	 * Sable's own air pressure at the block at {@code pos}, 1 at sea level, falling to 0 as Sable's dimension physics say it does,
	 * so a datapack that changes the curve changes the engine too. Not a number when Sable is absent or does not answer, which
	 * is the cue to use this mod's own height curve. Sable's physics class is not in its companion API, so it is reached by
	 * name, once, and a failure is quiet and only turns this one read off.
	 */
	public static double airPressure(Level level, BlockPos pos) {
		if (!installed())
			return Double.NaN;
		try {
			if (!airPressureTried) {
				airPressureTried = true;
				Class<?> data = Class.forName("dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData");
				airPressure = java.lang.invoke.MethodHandles.publicLookup()
					.findStatic(data, "getAirPressure", java.lang.invoke.MethodType.methodType(double.class, Level.class, org.joml.Vector3dc.class));
			}
			if (airPressure == null)
				return Double.NaN;
			Vec3 at = worldPosition(level, pos);
			return (double) airPressure.invoke(level, new org.joml.Vector3d(at.x, at.y, at.z));
		} catch (Throwable e) {
			airPressure = null;
			LOGGER.warn("Sable did not answer what the air pressure is; engines will thin the air by height instead this session", e);
			return Double.NaN;
		}
	}

	private static boolean washBroken;

	/**
	 * The RPM of the fan that a propeller at {@code entity} equals, for a radiator it blows toward (the radiator is on {@code toward}
	 * of it, the side its wash goes to); 0 when the setting is off, there is no Sable, this is not a propeller or its air goes
	 * elsewhere. A failure of the read turns this one off.
	 */
	public static double propWashRpm(net.minecraft.world.level.block.entity.BlockEntity entity, Direction toward) {
		if (!com.createengines.engine.sim.Tuning.propWash || washBroken || entity == null || !installed())
			return 0;
		try {
			return SableBridge.washToward(entity, toward);
		} catch (LinkageError | RuntimeException e) {
			washBroken = true;
			LOGGER.warn("Sable did not answer what a propeller blows; radiators will ignore propellers this session", e);
			return 0;
		}
	}

	/**
	 * How far from its axis the wash of the propeller at {@code entity} reaches, in blocks (a Propeller Bearing's sails make a disc);
	 * 0 when only the line in front of it is blown, or the setting is off. Asked only after {@link #propWashRpm} found air.
	 */
	public static double propWashRadius(net.minecraft.world.level.block.entity.BlockEntity entity) {
		if (!com.createengines.engine.sim.Tuning.propWash || washBroken || entity == null || !installed())
			return 0;
		try {
			return SableBridge.washRadius(entity);
		} catch (LinkageError | RuntimeException e) {
			washBroken = true;
			LOGGER.warn("Sable did not answer how wide a propeller blows; radiators will ignore propellers this session", e);
			return 0;
		}
	}

	/** Set when Sable could not say how fast a wheel rolls, so the answer is not asked again this session. */
	private static boolean rollBroken;

	/**
	 * How fast a wheel on the mount {@code mount} rolls along the ground, in blocks a second (unsigned): what a moving structure's
	 * own motion makes of it, from {@code outward} (the way the wheel sits from the mount), the wheel's steering {@code yaw}
	 * (radians, about the vertical) and its {@code reach} from the mount. NaN when the mount is not on a moving structure, there is
	 * no Sable, or Sable did not answer; a failure turns this off for the session.
	 */
	public static double rollSpeed(net.minecraft.world.level.block.entity.BlockEntity mount, Direction outward, double yaw, double reach) {
		if (rollBroken || !(mount instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity kinetic) || !installed())
			return Double.NaN;
		try {
			return SableBridge.rollSpeed(kinetic, outward, yaw, reach);
		} catch (LinkageError | RuntimeException e) {
			rollBroken = true;
			LOGGER.warn("Sable did not answer how fast a wheel rolls; differentials will split by load alone this session", e);
			return Double.NaN;
		}
	}

	/** The height in the world of the block at {@code pos}, which is {@code pos.getY()} off a moving structure. */
	public static double worldY(Level level, BlockPos pos) {
		return worldPosition(level, pos).y;
	}
}
