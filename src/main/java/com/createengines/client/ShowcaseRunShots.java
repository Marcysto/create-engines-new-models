package com.createengines.client;

import static com.createengines.client.ShowcaseRun.CZ;

import java.util.List;
import java.util.Map;

/**
 * The trailer's shot list (see {@link ShowcaseRun}, which films it): what each shot frames, from where, for how long and at
 * what time of day. {@code TrailerCoverageTest} reads the shot names from this file.
 */
final class ShowcaseRunShots {

	/**
	 * One trailer shot. The camera arcs round a {@link ShowcaseRunFraming.Box} (in blocks from the pad's corner), its heading and
	 * height drifting from the first value to the second over {@code seconds}. How far it stands is worked out, not set: just far
	 * enough for the box to take up {@code fill0}, drifting to {@code fill1}, of the frame's safe area (more is a push in, less a
	 * pull back). The box itself travels {@code travelX} blocks along the crank's line. {@code time} is the time of day the shot
	 * cuts to, or {@link #NO_TIME}.
	 */
	record Shot(String name, String scene, ShowcaseRunFraming.Box subject, float yaw0, float yaw1, float pitch0,
		float pitch1, double fill0, double fill1, double travelX, double seconds, int time) {
	}

	/** A shot whose subject changes: from its own box to this one, fast at first and settling by {@code over} of the shot. */
	record Move(ShowcaseRunFraming.Box to, double over) {

		/** How far along the move is, 0 to 1, {@code t} of the way through the shot. */
		double along(double t) {
			double s = Math.max(0, Math.min(1, t / over));
			return 1 - (1 - s) * (1 - s) * (1 - s);
		}
	}

	static final int NO_TIME = -1;
	static final int DAY = 2500;
	/**
	 * The cut opens after dark and ends the next evening. Without shaders 11800 looks no different from day and 12700 is too
	 * dark; at 12300 the glow and the flames show.
	 */
	private static final int NIGHTFALL = 12300;
	private static final int GOLDEN_HOUR = 11000;
	private static final int DUSK = 11700;

	/** The finale's pull-back: from close on the factory's flywheel out to the whole row of machines. */
	static final Map<String, Move> MOVES = Map.of("finale_door", new Move(box(-6, 0, 3, 11, 6, 7), 0.7));

	/**
	 * Shots through the goggles, which only read a block the player can reach: the camera stands this many blocks from the
	 * middle of the shot's box, which is under the crosshair, instead of where the box would fill the frame.
	 */
	static final Map<String, Double> REACH = Map.of("fe_goggles", 4.2);

	private ShowcaseRunShots() {
	}

	private static ShowcaseRunFraming.Box box(double x0, double y0, double z0, double x1, double y1, double z1) {
		return new ShowcaseRunFraming.Box(x0, y0, z0, x1, y1, z1);
	}

	/**
	 * In the order of the cut (tools/trailer/edit.txt): the flames after dark, then by daylight the redrawn parts, the new
	 * parts and rules and the new voices, what earlier versions added (cut as a montage), and the pull-back at dusk. Every
	 * length is a whole number of bars at the backing track's tempo (tools/trailer/music.py: 80 beats a minute, a bar of
	 * three seconds).
	 */
	static void define(List<Shot> shots, boolean aero) {
		// The subjects, in blocks from each pad's corner
		ShowcaseRunFraming.Box v8 = box(0.5, 1, 2.5, 10, 7.5, 7.5);
		afterDark(shots, v8);
		newLooks(shots);
		newParts(shots);
		newVoices(shots);
		montage(shots, aero);
		finale(shots);
	}

	/** The title lies over the night V8 spitting flame; then close on the openings, and a rev heard as pitch. */
	private static void afterDark(List<Shot> shots, ShowcaseRunFraming.Box v8) {
		shots.add(new Shot("title_sequence", "night", v8, 150, 120, 6, 11, 0.94, 1.08, 0, 6, NIGHTFALL));
		shots.add(new Shot("antilag_flames", "night", box(5, 4, 3, 9, 8, 7), 108, 130, 4, 1, 0.9, 1.16, 0, 6, NO_TIME));
		shots.add(new Shot("night_rev", "night", v8, 58, 102, 15, 9, 0.9, 1.06, 0, 9, NO_TIME));
	}

	/** Close on what was redrawn, one family of parts at a time. */
	private static void newLooks(List<Shot> shots) {
		shots.add(new Shot("electric_heads", "electric", box(2, 4.3, 4.4, 6, 6.4, 5.8), -18, -46, 30, 22, 0.9, 1.1, 0, 6, DAY));
		shots.add(new Shot("inline6_turbo", "inline6", box(5.5, 3.5, 3.8, 10.5, 7.2, 7), -150, -188, 24, 31, 0.95, 1.1, 0, 6,
			NO_TIME));
		shots.add(new Shot("flat6_pipes", "flat6", box(0, 1.2, 5, 7.5, 4.8, 8), 150, 196, 12, 19, 0.96, 1.08, 0, 6, NO_TIME));
		shots.add(new Shot("blown_i6_blower", "blown_i6", box(0, 3.4, 1.5, 3.5, 6.4, 5.5), -82, -54, 28, 19, 0.94, 1.1, 0, 3,
			NO_TIME));
		shots.add(new Shot("tuning_maf", "tuning", box(5.2, 4.2, 3.6, 7.4, 6.4, 5.4), -6, -30, 34, 25, 0.8, 0.94, 0, 3, NO_TIME));
		shots.add(new Shot("rotary_orbit", "rotary", box(1, 1.8, 1.2, 5, 4.6, 3.8), 22, -40, 31, 18, 0.96, 1.12, 0, 6, NO_TIME));
		shots.add(new Shot("heavy_starter", "bigblock", box(0, 0.8, 4, 3, 4, 6), -34, -66, 7, 15, 0.9, 1.06, 0, 6, NO_TIME));
		// First person: the player fits an oil filter into the simpler pan
		shots.add(new Shot("service_sump", "service", box(-0.5, 1.5, 3, 4, 5, 6), -40, -40, 15, 15, 0.9, 0.9, 0, 6, NO_TIME));
		shots.add(new Shot("electric_battery", "electric", box(0, 3.5, 4, 3, 7, 6), -82, -52, 5, 11, 0.86, 1.02, 0, 6, NO_TIME));
		shots.add(new Shot("electric_alternator", "electric", box(-0.5, 2, 4, 3, 5, 6), -102, -74, 16, 21, 0.9, 1.04, 0, 3,
			NO_TIME));
		shots.add(new Shot("first_rises", "first", box(0, 1, 1.4, 5, 5, 3.6), -92, -48, 5, 16, 0.92, 1.06, 0, 6, NO_TIME));
	}

	/** The new pistons, rotors, rings and the creative kit on depots, and the crank throws turning; then FE in the goggles and the sparse openings. */
	private static void newParts(List<Shot> shots) {
		shots.add(new Shot("new_pistons", "new_parts", box(1, 0.8, 4.5, 10, 2.4, 5.5), -18, 14, 34, 39, 1, 1.12, 0, 6, NO_TIME));
		shots.add(new Shot("new_rings", "new_parts", box(10.6, 0.8, 4.4, 13.4, 2.4, 5.6), 22, -8, 38, 33, 0.9, 1.04, 0, 6, NO_TIME));
		shots.add(new Shot("crank_throws", "throws", box(1.5, 1.4, 4.4, 10.5, 3.6, 5.6), -34, -12, 20, 14, 1.02, 1.16, 0, 6,
			NO_TIME));
		shots.add(new Shot("fe_goggles", "electric", box(1, 5, 5, 2, 6, 6), -56, -48, 8, 8, 1, 1, 0, 6, NO_TIME));
		// High over the open V8: one intake and one exhaust opening on each bank of four heads
		shots.add(new Shot("breathing", "open_v8", box(0, 1, 2.5, 10, 7, 7.5), -12, 30, 48, 37, 0.96, 1.08, 0, 6, NO_TIME));
	}

	/** Three kinds of engine, each with its own voice, and a gasket letting go with its re-made sound. */
	private static void newVoices(List<Shot> shots) {
		shots.add(new Shot("voice_flat6", "flat6", box(0.5, 1, 3, 9.5, 5.2, 8), -62, -28, 21, 15, 0.94, 1.08, 0, 6, NO_TIME));
		shots.add(new Shot("voice_v8", "open_v8", box(0.5, 1.5, 2.5, 9, 6.8, 7.5), -74, -28, 8, 15, 0.94, 1.12, 0, 6, NO_TIME));
		shots.add(new Shot("voice_rotary", "rotary", box(1, 1.8, 1.2, 7, 4.6, 3.8), 148, 204, 18, 18, 0.96, 1.1, 0, 6, NO_TIME));
		shots.add(new Shot("wear_gasket_blown", "wear", box(1, 2.5, 3.8, 7, 6.8, 6.2), 40, 18, 23, 17, 0.92, 1.04, 0, 6, NO_TIME));
	}

	/** What earlier versions added, a beat and a half each in the cut. */
	private static void montage(List<Shot> shots, boolean aero) {
		// Gameplay: first person, standing still, the Bank Builder in hand: one cylinder grown into a boosted precision V16
		shots.add(new Shot("grow_engine", "grow", box(0, 1, 2.5, 14.5, 7, 7), -22, -22, 14, 14, 1.17, 1.17, 0, 15, NO_TIME));
		shots.add(new Shot("instruments_dyno", "instruments_i4", box(-0.5, 2, 3.5, 4.5, 6.2, 6.5), -40, -64, 19, 14, 1.12, 1, 0, 3,
			NO_TIME));
		shots.add(new Shot("instruments_governor", "instruments_i4", box(4.5, 2, 3.8, 9, 5.8, 7), 150, 126, 18, 13, 1.02, 0.9, 0, 3,
			NO_TIME));
		shots.add(new Shot("inline6_pass", "inline6", box(0.5, 1, 3.5, 12.5, 7, 7), -34, -56, 14, 10, 1.16, 1.06, 0, 3, NO_TIME));
		shots.add(new Shot("tuning_vgt", "tuning", box(5, 4, 4.8, 8.2, 7.2, 7), -140, -166, 17, 12, 1.04, 0.92, 0, 3, NO_TIME));
		shots.add(new Shot("rods_light_heavy", "rods", box(1, 2, 4.3, 5, 5.2, 5.7), -12, -24, 6, 8, 0.8, 0.72, 0, 6, NO_TIME));
		// First person, standing by the turbo six, the player puts on headphones
		shots.add(new Shot("headphones_on", "inline6", box(0.5, 1, 3.5, 12.5, 7, 7), -40, -40, 11, 11, 1, 1, 0, 6, NO_TIME));
		shots.add(new Shot("casing_styles", "casing", box(5.5, 1, 4.5, 13.5, 6, 6), -8, -22, 12, 10, 1, 1, -8, 3, NO_TIME));
		shots.add(new Shot("service_cans", "service", box(-6, 0, 6, 5, 6, 10.5), 140, 116, 14, 12, 1.14, 1.06, 0, 6, NO_TIME));
		shots.add(new Shot("radiator_fan_basin", "heat", box(0, 2.6, 2, 5.4, 7.2, 5.5), -20, -42, 18, 22, 1.04, 0.94, 0, 6,
			NO_TIME));
		shots.add(new Shot("wear_parts", "wear_parts", box(1, 0.8, 4.6, 7, 2.4, 5.4), 14, -14, 34, 31, 1.12, 1, 0, 3, NO_TIME));
		shots.add(new Shot("gasket_saw", "wear_parts", box(11.2, 0.8, 4.2, 13.6, 2.6, 5.8), -8, -32, 28, 32, 1.12, 1, 0, 6, NO_TIME));
		shots.add(new Shot("gasket_line", "gasket", box(1, 1, 4.5, 10, 4.2, 6), 8, -16, 8, 5, 1.14, 1.06, 0, 3, NO_TIME));
		shots.add(new Shot("factory_flywheel", "factory", box(8, 1.5, 3.5, 11, 5, 6.8), 66, 42, 15, 10, 0.98, 0.86, 0, 3, NO_TIME));
		shots.add(new Shot("factory_gearbox", "factory", box(-2, 1.5, 4, 2.5, 6.8, 6.5), -4, 22, 17, 13, 1.04, 0.92, 0, 6, NO_TIME));
		shots.add(new Shot("refinery_column", "refinery", box(5, 0, 2, 10, 9, 6), -24, -48, 8, 3, 1.18, 1.08, 0, 6, GOLDEN_HOUR));
		shots.add(new Shot("refinery_flare", "refinery", box(5.5, 5, 2.5, 9.5, 9.5, 5.5), 50, 26, -4, -10, 1, 0.86, 0, 3, NO_TIME));
		// The engine on wheels: only with Create Aeronautics and Sable in the run (-PshowcaseSet=trailer on runShowcaseAeronautics)
		if (aero)
			shots.add(new Shot("rover_departs", "rover", box(-6, 0, 2, 19, 8, 8), -8, -32, 12, 9, 1, 1.14, 0, 9, NO_TIME));
	}

	private static void finale(List<Shot> shots) {
		// The calls to action lie over the pull-back (see MOVES)
		shots.add(new Shot("finale_door", "factory", box(8, 1.5, CZ - 1.5, 11, 5, CZ + 1.8), 32, -22, 7, 16, 0.9, 1.02, 0, 9,
			DUSK));
	}
}
