package com.createengines.client;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.createengines.compat.sable.SableCompat;
import com.createengines.config.CEClientConfig;
import com.createengines.content.effects.EngineRumble;
import com.createengines.engine.EngineState;
import com.createengines.engine.EngineSummary;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Shakes the view very slightly near a big engine under load ({@link EngineRumble}). Each crankshaft of an engine says each
 * client tick how near it is, so a long engine is felt along its whole length, and the primary brings the engine's summary;
 * nothing scans the world. Scaled by vanilla's Distortion Effects slider, and off with {@code effects.cameraRumble}. Client
 * only: the crankshaft reaches it through {@link com.createengines.content.effects.RumbleReports}, which the client fills in at
 * start, so a dedicated server never loads this class.
 */
public final class CameraRumble {

	/** Engines near enough to be felt, by their primary crankshaft. */
	private static final Map<BlockPos, Felt> NEAR = new HashMap<>();
	/** How hard the view is shaking now, 0 to 1, settled once a tick. */
	private static float felt;
	private static long settledAt = Long.MIN_VALUE;

	private static final class Felt {
		@Nullable
		EngineSummary summary;
		double nearest = Double.POSITIVE_INFINITY;
		long seenAt = Long.MIN_VALUE;
	}

	private CameraRumble() {
	}

	/** Called each client tick by every crankshaft of an engine: how near the player is to this one. */
	public static void member(BlockPos primary, BlockPos at, Level level) {
		Player player = Minecraft.getInstance().player;
		if (player == null || !CEClientConfig.cameraRumble())
			return;
		double distance = Math.sqrt(player.getBoundingBox()
			.getCenter()
			.distanceToSqr(SableCompat.worldPosition(level, Vec3.atCenterOf(at))));
		Felt engine = NEAR.get(primary);
		if (distance >= EngineRumble.REACH && engine == null)
			return;
		if (engine == null)
			NEAR.put(primary, engine = new Felt());
		long now = level.getGameTime();
		if (engine.seenAt != now) {
			engine.seenAt = now;
			engine.nearest = distance;
		} else
			engine.nearest = Math.min(engine.nearest, distance);
	}

	/** Called each client tick by an engine's primary crankshaft, after {@link #member}, with what the engine is doing. */
	public static void engine(BlockPos primary, EngineSummary summary) {
		Felt engine = NEAR.get(primary);
		if (engine != null)
			engine.summary = summary;
	}

	/** Forgets every engine, for when the player leaves a world. */
	public static void clear() {
		NEAR.clear();
		felt = 0;
		settledAt = Long.MIN_VALUE;
	}

	/** Each frame: adds the shake to the view. */
	public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null)
			return;
		long now = minecraft.level.getGameTime();
		if (now != settledAt) {
			settledAt = now;
			felt = EngineRumble.settle(felt, EngineRumble.scaled(wanted(now), distortion(minecraft)));
		}
		if (felt <= 0.0005f)
			return;
		double seconds = (now % 20000 + event.getPartialTick()) / 20.0;
		double strength = CEClientConfig.cameraRumbleStrength();
		event.setRoll(event.getRoll() + EngineRumble.adjusted(EngineRumble.roll(felt, seconds), strength));
		event.setPitch(event.getPitch() + EngineRumble.adjusted(EngineRumble.pitch(felt, seconds), strength));
	}

	/** The strongest engine felt this tick; engines not heard from for a moment are forgotten. */
	private static float wanted(long now) {
		if (!CEClientConfig.cameraRumble()) {
			NEAR.clear();
			return 0;
		}
		float strongest = 0;
		var entries = NEAR.values()
			.iterator();
		while (entries.hasNext()) {
			Felt engine = entries.next();
			if (now - engine.seenAt > 2 || now < engine.seenAt) {
				entries.remove();
				continue;
			}
			EngineSummary summary = engine.summary;
			if (summary == null)
				continue;
			EngineState state = summary.state();
			boolean burning = state == EngineState.RUNNING || state == EngineState.OVERLOADED;
			float load = summary.availableTorque() > 0 ? summary.loadTorque() / summary.availableTorque() : 0;
			strongest = EngineRumble.together(strongest, EngineRumble.strength(engine.nearest, burning, summary.cylinders(), summary.rpm(),
				load, summary.roughness(), summary.sound()
					.compression()));
		}
		return strongest;
	}

	/** Vanilla's Distortion Effects slider, 0 to 1: at 0 there is no shake. */
	private static double distortion(Minecraft minecraft) {
		Double scale = minecraft.options.screenEffectScale()
			.get();
		return scale == null ? 1 : scale;
	}
}
