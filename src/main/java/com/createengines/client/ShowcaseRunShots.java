package com.createengines.client;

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
	 * The cut opens by day and ends after dark. Without shaders 11800 looks no different from day and 12700 is too dark; at
	 * 12300 the glow and the flames show.
	 */
	private static final int NIGHTFALL = 12300;
	private static final int GOLDEN_HOUR = 11000;

	/** The finale's pull-back: from close on the night V8's openings out to the whole engine. */
	static final Map<String, Move> MOVES = Map.of("finale_night", new Move(box(-1, 0, 1, 11, 8, 9), 0.75));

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
	 * In the order of the cut (tools/trailer/edit.txt), 2.7's: by day the nitrous V8 under the title and how nitrous is made,
	 * 2.6's governor and brakes, 2.5's new parts, its new look and its voices, what earlier versions added (cut as a montage),
	 * and after dark the anti-lag V8, which the end lies over. Every length is a whole number of bars at the backing track's
	 * tempo (tools/trailer/music.py: 80 beats a minute, a bar of three seconds).
	 */
	static void define(List<Shot> shots, boolean aero) {
		laughingGas(shots);
		stopAndGo(shots);
		newParts(shots);
		newLooks(shots);
		newVoices(shots);
		montage(shots, aero);
		afterDark(shots);
		thumbnails(shots);
	}

	/**
	 * A thumbnail still: a shot filmed after the last one of the cut, for a thumbnail only (captions.txt, `thumbnail:` and
	 * `vertical_thumbnail:`). The camera holds still. It is in no edit and has no caption ({@code TrailerCoverageTest}).
	 */
	private static Shot still(String name, String scene, ShowcaseRunFraming.Box subject, float yaw, float pitch, double fill,
		int time) {
		return new Shot(name, scene, subject, yaw, yaw, pitch, pitch, fill, fill, 0, 3, time);
	}

	/**
	 * The thumbnails' own scenes, at golden hour: close on the nitrous V8's vaporiser, open, with its lever and the frosted
	 * tank beside it (the 16:9 thumbnail), and the frosted tank itself standing tall (the Shorts one).
	 */
	private static void thumbnails(List<Shot> shots) {
		shots.add(still("thumb_nitrous", "nitrous", box(-1, 3.5, 4, 1, 6.5, 6), -128, 14, 1.2, GOLDEN_HOUR));
		// Low by the frosted tank from the west, standing tall in the frame with the pipe to the vaporiser at its top: the Shorts one
		shots.add(still("thumb_tank", "nitrous", box(-0.6, 1, 1.4, 0.6, 6.6, 5.6), -100, 4, 1.1, NO_TIME));
	}

	/**
	 * 2.7: the title over the V8 as its vaporiser opens; close on the cold vapour, along the frosted tank, the column that makes
	 * the liquid, and the row of fluids in their own sprites.
	 */
	private static void laughingGas(List<Shot> shots) {
		shots.add(new Shot("title_sequence", "nitrous", box(-2, 1, 1.5, 10, 7, 8), -64, -38, 10, 15, 0.9, 1.04, 0, 6, DAY));
		// Close on the drum from the south-west, the tank behind it: the vapour is fine and sinks, so the box reaches below it
		shots.add(new Shot("nitrous_vapour", "nitrous", box(-1.5, 3, 4, 1.5, 6.2, 6), -118, -146, 20, 26, 0.9, 1.05, 0, 6, NO_TIME));
		shots.add(new Shot("nitrous_frost", "nitrous", box(-1.5, 1, 1.5, 1.5, 6.5, 4.5), -20, -58, 6, 16, 0.95, 1.1, 0, 6, NO_TIME));
		shots.add(new Shot("nitrous_column", "nitrous", box(13.5, 0, 4, 16, 5, 7), -28, -60, 5, 14, 0.94, 1.08, 0, 6, NO_TIME));
		// A dolly along the row by the Stop and Go pad's north wall, from the south
		int z = ShowcaseRunNitrous.TANK_ROW_Z;
		shots.add(new Shot("fluid_tanks", "stop_go", box(5.5, 1, z - 0.5, 10.5, 3, z + 0.5), 192, 168, 10, 14, 0.8, 0.8, 11, 6,
			NO_TIME));
	}

	/** 2.6: the speed following the Variable Governor's signal, the four braked to a stop, the rotary's exhaust brake, the new vee. */
	private static void stopAndGo(List<Shot> shots) {
		shots.add(new Shot("governor_lever", "stop_go", box(-0.5, 1, 3, 10.5, 7, 7.5), -36, -62, 14, 10, 1.04, 1.18, 0, 12, NO_TIME));
		shots.add(new Shot("compression_brake", "stop_go", box(1, 2.5, 2.5, 9, 7, 7), 22, -8, 20, 13, 0.96, 1.1, 0, 12, NO_TIME));
		shots.add(new Shot("exhaust_brake", "stop_go", box(14.5, 0.5, 3.5, 21, 5.5, 6.5), -24, 6, 16, 22, 0.95, 1.1, 0, 6,
			NO_TIME));
		// The new V layout, end on: two banks standing diagonal to the crank, one block out and one to each side
		shots.add(new Shot("vee_front", "open_v8", box(-1, 1, 2, 2.5, 7, 8), -104, -76, 8, 14, 0.9, 1.02, 0, 6, NO_TIME));
	}

	/**
	 * 2.4 and 2.5's parts: the pistons, rotors, rods, rings and creative kit standing big on the parts pad and turning (see
	 * {@link ShowcaseRunTurntable}), low and close, a group a shot; then a glide along the turning line of light, standard and heavy
	 * crank throws, the sparse openings, FE in the goggles.
	 */
	private static void newParts(List<Shot> shots) {
		shots.add(new Shot("new_pistons", "new_parts", box(0.2, 1.4, 4, 6.2, 4, 6), 20, -10, 16, 10, 1, 1.14, 0, 6, NO_TIME));
		shots.add(new Shot("new_rotors", "new_parts", box(7.8, 1.4, 4, 18.2, 4, 6), -16, 12, 14, 10, 0.96, 1.08, 0, 6, NO_TIME));
		shots.add(new Shot("new_rods", "new_parts", box(19.8, 1.4, 4, 25.8, 4, 6), 16, -8, 10, 16, 1, 1.12, 0, 6, NO_TIME));
		// A dolly along the line, close enough that each kind of throw fills the frame as it passes
		shots.add(new Shot("crank_throws", "throws", box(1.2, 1.4, 4.4, 4.8, 3.6, 5.6), -12, -22, 12, 16, 1, 1, 5.5, 6, NO_TIME));
		shots.add(new Shot("new_rings", "new_parts", box(27.4, 1.4, 4, 31.2, 4, 6), -10, 18, 18, 22, 0.94, 1.06, 0, 6, NO_TIME));
		// High over the open V8: one intake and one exhaust opening on each bank of four heads
		shots.add(new Shot("breathing", "open_v8", box(0, 1, 3, 10, 7, 8), 30, -12, 37, 48, 0.96, 1.08, 0, 6, NO_TIME));
		shots.add(new Shot("fe_goggles", "electric", box(1, 5, 5, 2, 6, 6), -56, -48, 8, 8, 1, 1, 0, 6, NO_TIME));
	}

	/**
	 * 2.5's redrawn effects and parts, one family at a time (the flywheel's six sides are 2.6's): first the exhaust flames by day,
	 * thrown by the night V8's anti-lag on a lift (see the cues), then the parts.
	 */
	private static void newLooks(List<Shot> shots) {
		shots.add(new Shot("flames_day", "night", box(5, 4, 3, 9, 8, 8), 152, 128, 10, 6, 1, 1.14, 0, 6, NO_TIME));
		shots.add(new Shot("electric_heads", "electric", box(2, 4.3, 4.4, 6, 6.4, 5.8), -46, -18, 22, 30, 0.9, 1.1, 0, 6, NO_TIME));
		shots.add(new Shot("inline6_turbo", "inline6", box(5.5, 3.5, 3.8, 10.5, 7.2, 7), -188, -150, 31, 24, 0.95, 1.1, 0, 6,
			NO_TIME));
		shots.add(new Shot("flat6_pipes", "flat6", box(0, 1.2, 5, 7.5, 4.8, 8), 196, 150, 19, 12, 0.96, 1.08, 0, 6, NO_TIME));
		shots.add(new Shot("blown_i6_blower", "blown_i6", box(0, 3.4, 1.5, 3.5, 6.4, 5.5), -54, -82, 19, 28, 0.94, 1.1, 0, 3,
			NO_TIME));
		shots.add(new Shot("tuning_maf", "tuning", box(5.2, 4.2, 3.6, 7.4, 6.4, 5.4), -30, -6, 25, 34, 0.8, 0.94, 0, 3, NO_TIME));
		shots.add(new Shot("rotary_orbit", "rotary", box(1, 1.8, 1.2, 5, 4.6, 3.8), -40, 22, 18, 31, 0.96, 1.12, 0, 6, NO_TIME));
		// The heavy starter turns the cold V16 over (see the cues), and is heard doing it
		shots.add(new Shot("heavy_starter", "bigblock", box(0, 0.8, 4, 3, 4, 6), -66, -34, 15, 7, 0.9, 1.06, 0, 6, NO_TIME));
		// First person: the player fits an oil filter into the simpler pan
		shots.add(new Shot("service_sump", "service", box(-0.5, 1.5, 3, 4, 5, 6), -40, -40, 15, 15, 0.9, 0.9, 0, 6, NO_TIME));
		shots.add(new Shot("electric_battery", "electric", box(0, 3.5, 4, 3, 7, 6), -52, -82, 11, 5, 0.86, 1.02, 0, 6, NO_TIME));
		shots.add(new Shot("electric_alternator", "electric", box(-0.5, 2, 4, 3, 5, 6), -74, -102, 21, 16, 0.9, 1.04, 0, 3,
			NO_TIME));
		shots.add(new Shot("first_rises", "first", box(0, 1, 1.4, 5, 5, 3.6), -48, -92, 16, 5, 0.92, 1.06, 0, 6, NO_TIME));
	}

	/** Three kinds of engine, each with its own voice, and a gasket letting go with its re-made sound. */
	private static void newVoices(List<Shot> shots) {
		shots.add(new Shot("voice_flat6", "flat6", box(0.5, 1, 3, 9.5, 5.2, 8), -28, -62, 15, 21, 0.94, 1.08, 0, 6, NO_TIME));
		shots.add(new Shot("voice_v8", "open_v8", box(0.5, 1.5, 3, 9, 6.8, 8), -28, -74, 15, 8, 0.94, 1.12, 0, 6, NO_TIME));
		shots.add(new Shot("voice_rotary", "rotary", box(1, 1.8, 1.2, 7, 4.6, 3.8), 204, 148, 18, 18, 0.96, 1.1, 0, 6, NO_TIME));
		shots.add(new Shot("wear_gasket_blown", "wear", box(1, 2.5, 3.8, 7, 6.8, 6.2), 18, 40, 17, 23, 0.92, 1.04, 0, 6, NO_TIME));
	}

	/** What earlier versions added, a beat and a half each in the cut, ending on the refinery at golden hour. */
	private static void montage(List<Shot> shots, boolean aero) {
		// Gameplay: first person, standing still, the Bank Builder in hand: one cylinder grown into a boosted precision V16
		shots.add(new Shot("grow_engine", "grow", box(0, 1, 3, 14.5, 7, 8), -22, -22, 14, 14, 1.17, 1.17, 0, 15, NO_TIME));
		shots.add(new Shot("inline6_pass", "inline6", box(0.5, 1, 3.5, 12.5, 7, 7), -34, -56, 14, 10, 1.16, 1.06, 0, 3, NO_TIME));
		shots.add(new Shot("instruments_dyno", "instruments_i4", box(-0.5, 2, 3.5, 4.5, 6.2, 6.5), -40, -64, 19, 14, 1.12, 1, 0, 3,
			NO_TIME));
		shots.add(new Shot("instruments_governor", "instruments_i4", box(4.5, 2, 3.8, 9, 5.8, 7), 150, 126, 18, 13, 1.02, 0.9, 0, 3,
			NO_TIME));
		shots.add(new Shot("tuning_vgt", "tuning", box(5, 4, 4.8, 8.2, 7.2, 7), -140, -166, 17, 12, 1.04, 0.92, 0, 3, NO_TIME));
		shots.add(new Shot("rods_light_heavy", "rods", box(1, 2, 4.3, 5, 5.2, 5.7), -12, -24, 6, 8, 0.8, 0.72, 0, 6, NO_TIME));
		// First person, standing by the turbo six, the player puts on headphones
		shots.add(new Shot("headphones_on", "inline6", box(0.5, 1, 3.5, 12.5, 7, 7), -40, -40, 11, 11, 1, 1, 0, 6, NO_TIME));
		shots.add(new Shot("casing_styles", "casing", box(5.5, 1, 4.5, 13.5, 6, 6), -8, -22, 12, 10, 1, 1, -8, 3, NO_TIME));
		shots.add(new Shot("radiator_fan_basin", "heat", box(0, 2.6, 2, 5.4, 7.2, 5.5), -20, -42, 18, 22, 1.04, 0.94, 0, 6,
			NO_TIME));
		shots.add(new Shot("wear_parts", "wear_parts", box(1, 0.8, 4.6, 7, 2.4, 5.4), 14, -14, 34, 31, 1.12, 1, 0, 3, NO_TIME));
		shots.add(new Shot("gasket_saw", "wear_parts", box(11.2, 0.8, 4.2, 13.6, 2.6, 5.8), -8, -32, 28, 32, 1.12, 1, 0, 6, NO_TIME));
		shots.add(new Shot("gasket_line", "gasket", box(1, 1, 4.5, 10, 4.2, 6), 8, -16, 8, 5, 1.14, 1.06, 0, 3, NO_TIME));
		shots.add(new Shot("service_cans", "service", box(-6, 0, 6, 5, 6, 10.5), 140, 116, 14, 12, 1.14, 1.06, 0, 6, NO_TIME));
		shots.add(new Shot("factory_flywheel", "factory", box(8, 1.5, 3.5, 11, 5, 6.8), 66, 42, 15, 10, 0.98, 0.86, 0, 3, NO_TIME));
		shots.add(new Shot("factory_gearbox", "factory", box(-2, 1.5, 4, 2.5, 6.8, 6.5), -4, 22, 17, 13, 1.04, 0.92, 0, 6, NO_TIME));
		// The engine on wheels: only with Create Aeronautics and Sable in the run (-PshowcaseSet=trailer on runShowcaseAeronautics)
		if (aero)
			shots.add(new Shot("rover_departs", "rover", box(-6, 0, 2, 19, 8, 8), -8, -32, 12, 9, 1, 1.14, 0, 9, NO_TIME));
		shots.add(new Shot("refinery_column", "refinery", box(5, 0, 2, 10, 9, 6), -24, -48, 8, 3, 1.18, 1.08, 0, 6, GOLDEN_HOUR));
		shots.add(new Shot("refinery_flare", "refinery", box(5.5, 5, 2.5, 9.5, 9.5, 5.5), 50, 26, -4, -10, 1, 0.86, 0, 3, NO_TIME));
	}

	/** After dark: close on the anti-lag V8's openings, a rev heard as pitch, and the pull-back the end lies over (see MOVES). */
	private static void afterDark(List<Shot> shots) {
		shots.add(new Shot("antilag_flames", "night", box(5, 4, 3, 9, 8, 8), 130, 108, 1, 4, 0.9, 1.16, 0, 6, NIGHTFALL));
		shots.add(new Shot("night_rev", "night", box(0.5, 1, 3, 10, 7.5, 8), 102, 58, 9, 15, 0.9, 1.06, 0, 9, NO_TIME));
		shots.add(new Shot("finale_night", "night", box(5, 4, 3, 9, 8, 8), 70, 30, 6, 18, 0.95, 1, 0, 9, NO_TIME));
	}
}
