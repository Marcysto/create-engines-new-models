package com.createengines.api;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import com.createengines.content.EnginePoses;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.topology.EngineLayout;
import com.createengines.engine.topology.EngineScanner;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The public, read-only way to ask about an engine. <b>Frozen</b> at API 1.0 (see {@link ApiVersion}): nothing here is removed or changed before the next major version, and additions are minor versions.
 * under its own version. Nothing here changes an engine.
 */
public final class EngineApi {

	private EngineApi() {
	}

	/**
	 * The engine that the block at {@code pos} belongs to (any block of it: a crankshaft, cylinder, head or starter), or
	 * empty if it is not part of a built engine or the engine has not reported yet.
	 */
	public static Optional<EngineView> viewAt(Level level, BlockPos pos) {
		Set<BlockPos> seeds = EngineScanner.crankSeeds(level, pos);
		if (seeds.isEmpty())
			return Optional.empty();
		EngineLayout layout = EngineScanner.scan(level, seeds.iterator()
			.next());
		if (layout == null || !(level.getBlockEntity(layout.primary()) instanceof CrankshaftBlockEntity crank))
			return Optional.empty();
		EngineSummary summary = crank.summary();
		if (summary == null)
			return Optional.empty();
		return Optional.of(new EngineView(EngineStatus.valueOf(summary.state()
			.name()), summary.rpm(), summary.availableTorque(), summary.loadTorque(), summary.cylinders(), summary.firing(),
			summary.temperature(), summary.condition(), summary.boost(), lower(summary.health()), lower(summary.cause())));
	}

	/**
	 * <b>Added in API 1.5.</b> The angle, in degrees from 0 up to 360, at which the mod itself draws the crankshaft block at
	 * {@code pos} at {@code renderTime} (the partial tick plus the game time, as a block entity renderer or visual has it): the
	 * engine's turning, the block's throw angle, the shaft phase and a throw's surge. An addon's pistons and linkages that
	 * turn by this stay in step with the mod's own parts, including a phase lead between two cranks. For the client; nothing
	 * is allocated. {@link Float#NaN} if there is no crankshaft block at {@code pos}.
	 */
	public static float crankAngle(Level level, BlockPos pos, float renderTime) {
		if (!(level.getBlockEntity(pos) instanceof CrankshaftBlockEntity crank))
			return Float.NaN;
		float angle = EnginePoses.crankAngle(crank, renderTime);
		return angle < 0 ? angle + 360 : angle;
	}

	/**
	 * <b>Added in API 1.5.</b> Which way the crankshaft block at {@code pos} turns: 1 the way the angle from
	 * {@link #crankAngle} grows, -1 the other way, 0 standing still or if there is no crankshaft block there.
	 */
	public static int crankDirection(Level level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof CrankshaftBlockEntity crank))
			return 0;
		return (int) Math.signum(crank.getTheoreticalSpeed());
	}

	private static String lower(Enum<?> value) {
		return value.name()
			.toLowerCase(Locale.ROOT);
	}
}
