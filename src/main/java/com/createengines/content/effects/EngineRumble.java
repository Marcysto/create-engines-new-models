package com.createengines.content.effects;

/**
 * How much a player standing beside an engine feels it through the floor: a very slight shake of the view, kept very subtle
 * on purpose (the author, 2026-11-29). A big, slow engine under load is the one felt, a diesel most; a small or fast one is
 * not felt at all. It fades over a few blocks and is gone when the engine stops burning. Several engines do not add up: the
 * strongest one counts. Looks only, never a rating; pure Java so it can be tested, and drawn by {@code client.CameraRumble}.
 */
public final class EngineRumble {

	/** The most the view rolls, in degrees: standing against the biggest, slowest diesel at full load and roughest. */
	public static final float MOST_DEGREES = 0.12f;
	/** Pitch moves this share of the roll, so the view mostly sways about its middle and the crosshair barely moves. */
	static final float PITCH_SHARE = 0.4f;
	/** Within this many blocks of the engine it is felt in full. */
	static final double FULL_WITHIN = 1.5;
	/** And from this many on, not at all. */
	public static final double REACH = 6;
	/** Cylinders from which an engine is big enough to be felt in full; two or fewer are not felt. */
	static final int FULL_CYLINDERS = 12;
	static final int UNFELT_CYLINDERS = 2;
	/** Felt in full up to this speed, in rpm, and not at all from {@link #UNFELT_RPM}: fast firings blur into a hum. */
	static final float SLOW_RPM = 250;
	static final float UNFELT_RPM = 1000;
	/** A spark engine fires softer than a diesel, and is felt this much as hard. */
	static final float SPARK_SHARE = 0.6f;
	/** The roughness the simulation reports at its worst. */
	static final float ROUGHEST = 0.4f;
	/** The share of the way the felt level moves to the wanted one each tick, so it swells and dies away over about a second. */
	static final float SETTLE = 0.15f;

	private EngineRumble() {
	}

	/**
	 * How hard an engine is felt, 0 to 1, by a player {@code distance} blocks from it. {@code load} is the share of its torque
	 * in use and {@code roughness} the simulation's. Nothing unless it is {@code burning}, and nothing for a reading that is
	 * not finite.
	 */
	public static float strength(double distance, boolean burning, int cylinders, float rpm, float load, float roughness,
		boolean compression) {
		if (!burning || !Double.isFinite(distance) || !Float.isFinite(rpm) || !Float.isFinite(load) || !Float.isFinite(roughness))
			return 0;
		float near = 1 - smooth((float) ((distance - FULL_WITHIN) / (REACH - FULL_WITHIN)));
		float size = clamp01((cylinders - UNFELT_CYLINDERS) / (float) (FULL_CYLINDERS - UNFELT_CYLINDERS));
		float slow = 1 - smooth((Math.abs(rpm) - SLOW_RPM) / (UNFELT_RPM - SLOW_RPM));
		float working = 0.35f + 0.65f * clamp01(load);
		float rough = 0.75f + 0.25f * clamp01(roughness / ROUGHEST);
		float kind = compression ? 1 : SPARK_SHARE;
		return clamp01(near * size * slow * working * rough * kind);
	}

	/** Two engines felt at once: the stronger counts, so a hall of engines shakes no more than its biggest. */
	public static float together(float one, float other) {
		return Math.max(Float.isFinite(one) ? one : 0, Float.isFinite(other) ? other : 0);
	}

	/** What is wanted once vanilla's Distortion Effects slider ({@code distortion}, 0 to 1) has scaled it: at 0, nothing. */
	public static float scaled(float wanted, double distortion) {
		if (!Float.isFinite(wanted) || !Double.isFinite(distortion))
			return 0;
		return clamp01(wanted) * (float) Math.clamp(distortion, 0, 1);
	}

	/** One tick of the felt level on its way to {@code wanted}. */
	public static float settle(float felt, float wanted) {
		float to = Float.isFinite(wanted) ? clamp01(wanted) : 0;
		float from = Float.isFinite(felt) ? clamp01(felt) : 0;
		return from + (to - from) * SETTLE;
	}

	/** The view's roll, in degrees, at {@code seconds} into the game, for a felt level: never past {@link #MOST_DEGREES} times it. */
	public static float roll(float felt, double seconds) {
		if (!Float.isFinite(felt) || !Double.isFinite(seconds) || felt <= 0)
			return 0;
		double t = seconds % 1000;
		double wave = 0.6 * Math.sin(Math.PI * 2 * 7.3 * t) + 0.4 * Math.sin(Math.PI * 2 * 11.7 * t + 1.3);
		return (float) (MOST_DEGREES * clamp01(felt) * wave);
	}

	/** The view's pitch, in degrees, the same way: a smaller, slower nod of its own. */
	public static float pitch(float felt, double seconds) {
		if (!Float.isFinite(felt) || !Double.isFinite(seconds) || felt <= 0)
			return 0;
		double t = seconds % 1000;
		return (float) (MOST_DEGREES * PITCH_SHARE * clamp01(felt) * Math.sin(Math.PI * 2 * 9.1 * t + 0.7));
	}

	/** A roll or pitch at the player's {@code effects.cameraRumbleStrength}; nothing for a strength that is not a positive number. */
	public static float adjusted(float degrees, double strength) {
		return strength > 0 && Double.isFinite(strength) && Float.isFinite(degrees) ? (float) (degrees * strength) : 0;
	}

	/** 0 at or below 0, 1 at or above 1, and an S-curve between. */
	private static float smooth(float x) {
		float c = clamp01(x);
		return c * c * (3 - 2 * c);
	}

	private static float clamp01(float x) {
		return x > 1 ? 1 : x > 0 ? x : 0;
	}
}
