package com.createengines.content.effects;

/** Pitches sounds are played at: how far a one-off's strays from take to take, and where a turbo's whistle sits. Pure Java, so it is tested. */
public final class Pitches {

	/** Either way of its own pitch: more than this and the same engine sounds like a different one each time. */
	public static final float SPREAD = 0.03f;

	private Pitches() {
	}

	/**
	 * The pitch of a turbo's whistle with its wheel at {@code spool} of design speed (1 is design speed; past 1.2 it climbs no
	 * further): from a low breath at a slow wheel to a whistle, climbing well over an octave on the way.
	 */
	public static float turboWhistle(float spool) {
		return 0.4f + 0.7f * Math.min(1.2f, spool);
	}

	/**
	 * The pitch of a supercharger's whine with its shaft at {@code rpm} and its engine's boost at {@code boostShare} of full
	 * (0 to 1, more is held at 1): a deep growl at idle, climbing with the shaft and surging up again as the blower is loaded,
	 * like a roots blower's whine. Never above 2, which is as far as a loop's pitch can go.
	 */
	public static float superchargerWhine(double rpm, float boostShare) {
		float shaft = rpm > 0 ? (float) Math.min(1, rpm / 220) : 0;
		float load = boostShare > 0 ? Math.min(1, boostShare) : 0;
		return Math.min(2f, 0.5f + 1.1f * (float) Math.pow(shaft, 0.85) + 0.4f * load * shaft);
	}

	/** {@code pitch}, moved by up to {@link #SPREAD} of itself, for {@code roll} from 0 to 1. */
	public static float near(float pitch, float roll) {
		return pitch * (1 + SPREAD * (2 * roll - 1));
	}
}
