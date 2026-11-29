package com.createengines.content.effects;

import com.createengines.engine.EngineSummary;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Where a crankshaft reports, each client tick, what the close-range rumble ({@link EngineRumble}) needs: how near the player
 * is to it, and, from the primary, what the engine is doing. Nothing listens until the client fills both in at start
 * ({@code client.CameraRumble}), so common code names no client class and a dedicated server loads none.
 */
public final class RumbleReports {

	/** A crankshaft of the engine whose primary is at {@code primary}, at {@code at}. */
	@FunctionalInterface
	public interface Member {
		void near(BlockPos primary, BlockPos at, Level level);
	}

	/** The primary crankshaft at {@code primary}, with the engine's summary. */
	@FunctionalInterface
	public interface Engine {
		void running(BlockPos primary, EngineSummary summary);
	}

	public static volatile Member member = (primary, at, level) -> {
	};
	public static volatile Engine engine = (primary, summary) -> {
	};

	private RumbleReports() {
	}
}
