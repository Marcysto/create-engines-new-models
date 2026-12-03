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

	/**
	 * A shot's lens: its vertical field of view in degrees at the start and at the end (a zoom when they differ). Narrow is a long
	 * lens, which flattens the subject and its background together; wide stands close and makes the near part loom.
	 */
	record Lens(double fov0, double fov1) {

		/** The lens of a shot that names none. */
		static final Lens USUAL = new Lens(ShowcaseRunFraming.FOV, ShowcaseRunFraming.FOV);
	}

	/** Each shot's own lens, by name, filled in as the shot list is laid out ({@link #define}). A shot not here has {@link Lens#USUAL}. */
	static final Map<String, Lens> LENSES = new java.util.HashMap<>();

	private static void lens(String shot, double fov0, double fov1) {
		LENSES.put(shot, new Lens(fov0, fov1));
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
	 * middle of the shot's box, which is under the crosshair, instead of where the box would fill the frame. 2.7's 90-second cut
	 * has none (its goggle shot, fe_goggles, was cut for length).
	 */
	static final Map<String, Double> REACH = Map.of();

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
	static void define(List<Shot> shots) {
		laughingGas(shots);
		stopAndGo(shots);
		newParts(shots);
		newLooks(shots);
		newVoices(shots);
		montage(shots);
		afterDark(shots);
		forTheShort(shots);
		thumbnails(shots);
	}

	/**
	 * The vertical cut's own shots (named in tools/trailer/vertical.txt and in no other edit), framed for the 9:16 window it
	 * crops out of the middle of the frame ({@link ShowcaseRunFraming.Safe#TALL}), so it shows them full height with no band:
	 * shots framed for 16:9 lost their subject in that window, and the Short was mostly a band over a blur.
	 */
	static final java.util.Set<String> TALL = new java.util.HashSet<>();

	private static void tall(List<Shot> shots, String name, String scene, ShowcaseRunFraming.Box subject, float yaw0, float yaw1,
		float pitch0, float pitch1, double fill0, double fill1, double travelX, double seconds, int time) {
		TALL.add(name);
		shots.add(new Shot(name, scene, subject, yaw0, yaw1, pitch0, pitch1, fill0, fill1, travelX, seconds, time));
	}

	/**
	 * The Short's own shots, each showing something happen, for someone who has never seen the mod: the anti-lag V8 spitting
	 * flame (its hook and its end), a V16 laid down a bank at a time by the Bank Builder, the nitrous vaporiser switched on by
	 * its frosted tank, a glide past the new parts, a gasket letting go, and the refinery's column at golden hour. Filmed after
	 * the full cut, by day and then after dark.
	 */
	private static void forTheShort(List<Shot> shots) {
		// From the west on a wide lens, framed on the first throws, as the engine grows away from the camera, bank behind bank:
		// one cylinder to a boosted precision V16
		tall(shots, "short_grow", "grow", box(0, 1, 3, 6, 7, 8), -64, -76, 14, 12, 0.92, 1, 0, 13, DAY);
		lens("short_grow", 74, 70);
		// The frosted tank standing tall with the vaporiser on top of the intake beside it, from the west
		tall(shots, "short_nitrous", "nitrous", box(-1.5, 1, 1.5, 1.5, 6.6, 6), -96, -110, 4, 10, 0.92, 1, 0, 6, NO_TIME);
		lens("short_nitrous", 78, 72);
		// A dolly along the turning parts from the north, one at a time across the window: pistons, then the rotors face on
		tall(shots, "short_parts", "new_parts", box(1.4, 1.8, 4.8, 2.6, 4.2, 6.2), 0, 0, 6, 8, 1, 1, 16, 6, NO_TIME);
		lens("short_parts", 40, 40);
		// Close on the wear engine's second head as its gasket lets go
		tall(shots, "short_gasket", "wear", box(1, 3, 4, 3.5, 7.5, 6.5), 24, 40, 12, 16, 0.94, 1.04, 0, 6, NO_TIME);
		lens("short_gasket", 56, 50);
		// Up the refinery's column from low, at golden hour: a tall subject for a tall frame
		tall(shots, "short_column", "refinery", box(5, 0, 2, 10, 9.5, 6), -30, -44, 4, 10, 0.96, 1.04, 0, 6, GOLDEN_HOUR);
		lens("short_column", 64, 58);
		// The anti-lag V8's openings after dark, lifted off again and again so it spits flame: the hook and the end
		tall(shots, "short_flames", "night", box(5.5, 5, 4, 8.5, 8.5, 7), 124, 110, 4, 8, 0.94, 1.04, 0, 9, NIGHTFALL);
		lens("short_flames", 58, 54);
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
		// From the north-north-east on a long lens, the frosted tank in front: the column east of the engine stays out of frame
		shots.add(new Shot("title_sequence", "nitrous", box(-2, 1, 1.5, 10, 7, 8), 32, 12, 11, 7, 0.86, 1, 0, 6, DAY));
		lens("title_sequence", 50, 44);
		// Close on the drum from the south-west on a wide lens, the tank behind it: the vapour is fine and sinks, so the box
		// reaches below it
		shots.add(new Shot("nitrous_vapour", "nitrous", box(-1.5, 3, 4, 1.5, 6.2, 6), -118, -146, 14, 20, 0.9, 1.05, 0, 6, NO_TIME));
		lens("nitrous_vapour", 72, 64);
		// From the west, rising from the foot of the frosted tank: the V8 hides the column behind it
		shots.add(new Shot("nitrous_frost", "nitrous", box(-1.5, 1, 1.5, 1.5, 6.5, 4.5), -64, -80, 2, 12, 0.92, 1, 0, 6, NO_TIME));
		lens("nitrous_frost", 58, 52);
		// Rising up the column from the north, the condenser beside it
		shots.add(new Shot("nitrous_column", "nitrous", box(13.5, 0, 4.5, 15.5, 5.5, 6.5), -15, -30, 0, 8, 0.9, 1, 0, 6,
			NO_TIME));
		lens("nitrous_column", 44, 40);
	}

	/**
	 * 2.6: the speed following the Variable Governor's signal, the four braked to a stop, the rotary's exhaust brake (each in
	 * its own room of the pad), the new vee.
	 */
	private static void stopAndGo(List<Shot> shots) {
		shots.add(new Shot("governor_lever", "stop_go", box(-0.5, 1, 3, 10.5, 7, 7.5), -24, -58, 13, 8, 0.96, 1.1, 0, 12, NO_TIME));
		lens("governor_lever", 52, 46);
		shots.add(new Shot("compression_brake", "stop_go", box(1, 2.5, 2.5, 9, 7, 7), 28, -6, 10, 6, 0.94, 1.08, 0, 12, NO_TIME));
		lens("compression_brake", 64, 58);
		shots.add(new Shot("exhaust_brake", "stop_go", box(14.5, 0.5, 3.5, 21, 5.5, 6.5), -20, 8, 6, 16, 1.05, 1.2, 0, 6,
			NO_TIME));
		lens("exhaust_brake", 56, 50);
		// The new V layout, end on (the box is the first pair of heads: the west end before them is bare crank), from above, so
		// the floor is all there is behind it (the pad has no walls):
		// two banks standing diagonal to the crank, one block out and one to each side
		shots.add(new Shot("vee_front", "open_v8", box(1.5, 1, 2, 6.5, 7, 8), -100, -80, 18, 14, 0.9, 1, 0, 6, NO_TIME));
		lens("vee_front", 46, 42);
	}

	/**
	 * 2.4 and 2.5's parts: the pistons, rotors, rods, rings and creative kit standing big on the parts pad and turning (see
	 * {@link ShowcaseRunTurntable}), low and close on long lenses, a group a shot; then a glide along the turning line of
	 * light, standard and heavy crank throws, the sparse openings from overhead, FE in the goggles.
	 */
	private static void newParts(List<Shot> shots) {
		shots.add(new Shot("new_pistons", "new_parts", box(-7.8, 1, 4.5, -2.2, 3.9, 6.5), 24, -6, 8, 12, 0.92, 1.06, 0, 6,
			NO_TIME));
		lens("new_pistons", 46, 40);
		// Face on from the north, where the rotors' faces turn
		shots.add(new Shot("new_rotors", "new_parts", box(-0.8, 1.5, 4.6, 8.8, 4.4, 6.4), -10, 10, 4, 8, 0.94, 1.04, 0, 6, NO_TIME));
		lens("new_rotors", 42, 40);
		shots.add(new Shot("new_rods", "new_parts", box(10.2, 1, 4.5, 15.8, 4.2, 6.5), 18, -12, 10, 16, 0.94, 1.08, 0, 6, NO_TIME));
		lens("new_rods", 52, 46);
		// A dolly along the line on a wide lens, close enough that each kind of throw fills the frame as it passes
		shots.add(new Shot("crank_throws", "throws", box(1.2, 1.4, 4.4, 4.8, 3.6, 5.6), -14, -26, 12, 18, 1, 1, 5.5, 6, NO_TIME));
		lens("crank_throws", 66, 60);
		shots.add(new Shot("new_rings", "new_parts", box(16.4, 1, 4.5, 21.6, 4.2, 6.5), -14, 14, 16, 22, 0.9, 1.04, 0, 6, NO_TIME));
		lens("new_rings", 46, 42);
	}

	/**
	 * 2.5's redrawn effects and parts, one family at a time (the flywheel's six sides are 2.6's): first the exhaust flames by day,
	 * thrown by the night V8's anti-lag on a lift (see the cues), then the parts. The close shots are on wide lenses and stay
	 * low enough to keep under the wall tops.
	 */
	private static void newLooks(List<Shot> shots) {
		shots.add(new Shot("flames_day", "night", box(5, 4, 3, 9, 8, 8), 152, 128, 4, 8, 1, 1.12, 0, 6, NO_TIME));
		lens("flames_day", 54, 48);
		shots.add(new Shot("inline6_turbo", "inline6", box(5.5, 3.5, 3.8, 10.5, 7.2, 7), -188, -150, 16, 10, 0.95, 1.1, 0, 6,
			NO_TIME));
		lens("inline6_turbo", 62, 56);
		shots.add(new Shot("flat6_pipes", "flat6", box(0, 1.2, 5, 7.5, 4.8, 8), 196, 150, 19, 12, 0.96, 1.08, 0, 6, NO_TIME));
		lens("flat6_pipes", 50, 46);
		shots.add(new Shot("blown_i6_blower", "blown_i6", box(0, 3.4, 1.5, 3.5, 6.4, 5.5), -54, -82, 12, 18, 0.94, 1.1, 0, 3,
			NO_TIME));
		lens("blown_i6_blower", 64, 58);
		shots.add(new Shot("tuning_maf", "tuning", box(5.2, 4.2, 3.6, 7.4, 6.4, 5.4), -30, -6, 14, 20, 0.8, 0.94, 0, 3, NO_TIME));
		lens("tuning_maf", 70, 62);
		// The heavy starter turns the cold V16 over (see the cues), and is heard doing it: from the floor on a wide lens, the
		// engine towering over it
		shots.add(new Shot("heavy_starter", "bigblock", box(0, 0.8, 4, 3, 4, 6), -66, -34, 6, 0, 0.9, 1.06, 0, 6, NO_TIME));
		lens("heavy_starter", 70, 64);
		// First person: the player fits an oil filter into the simpler pan
		shots.add(new Shot("service_sump", "service", box(-0.5, 1.5, 3, 4, 5, 6), -40, -40, 15, 15, 0.9, 0.9, 0, 6, NO_TIME));
		// The whole electric engine, three quarters on from the north-west: the redrawn coils and injector assists on its heads,
		// the batteries on top and the alternator at its west end
		shots.add(new Shot("electric_battery", "electric", box(-0.5, 1.5, 3.5, 8, 7, 7), -36, -60, 14, 10, 0.95, 1.05, 0, 6,
			NO_TIME));
		lens("electric_battery", 58, 54);
		shots.add(new Shot("first_rises", "first", box(0, 1, 1.4, 5, 5, 3.6), -48, -92, 16, 5, 0.92, 1.06, 0, 6, NO_TIME));
		lens("first_rises", 50, 46);
	}

	/** Two kinds of engine, each with its own voice, and a gasket letting go with its re-made sound. */
	private static void newVoices(List<Shot> shots) {
		// The Short opens on this one: from above on a long lens, so the floor is all there is behind it (the pad has no walls)
		shots.add(new Shot("voice_v8", "open_v8", box(0.5, 1.5, 3, 9, 6.8, 8), -30, -58, 38, 32, 0.94, 1.08, 0, 6, NO_TIME));
		lens("voice_v8", 42, 38);
		shots.add(new Shot("voice_rotary", "rotary", box(1, 1.8, 1.2, 7, 4.6, 3.8), 204, 148, 18, 18, 0.96, 1.1, 0, 6, NO_TIME));
		lens("voice_rotary", 50, 46);
		shots.add(new Shot("wear_gasket_blown", "wear", box(1, 2.5, 3.8, 7, 6.8, 6.2), 18, 40, 10, 14, 0.92, 1.04, 0, 6, NO_TIME));
		lens("wear_gasket_blown", 56, 52);
	}

	/** What earlier versions added, a beat and a half each in the cut, ending on the refinery at golden hour. */
	private static void montage(List<Shot> shots) {
		// Gameplay: first person, standing still, the Bank Builder in hand: one cylinder grown into a boosted precision V16
		shots.add(new Shot("grow_engine", "grow", box(0, 1, 3, 14.5, 7, 8), -22, -22, 14, 14, 1.17, 1.17, 0, 15, NO_TIME));
		shots.add(new Shot("inline6_pass", "inline6", box(0.5, 1, 3.5, 12.5, 7, 7), -34, -56, 14, 10, 1.16, 1.06, 0, 3, NO_TIME));
		lens("inline6_pass", 46, 52);
		shots.add(new Shot("instruments_dyno", "instruments_i4", box(-0.5, 2, 3.5, 4.5, 6.2, 6.5), -40, -64, 14, 10, 1.12, 1, 0, 3,
			NO_TIME));
		lens("instruments_dyno", 58, 52);
		shots.add(new Shot("instruments_governor", "instruments_i4", box(4.5, 2, 3.8, 9, 5.8, 7), 150, 126, 18, 13, 1.02, 0.9, 0, 3,
			NO_TIME));
		lens("instruments_governor", 50, 46);
		shots.add(new Shot("tuning_vgt", "tuning", box(5, 4, 4.8, 8.2, 7.2, 7), -140, -166, 8, 4, 1.04, 0.92, 0, 3, NO_TIME));
		lens("tuning_vgt", 66, 60);
		// First person, standing by the turbo six, the player puts on headphones
		shots.add(new Shot("headphones_on", "inline6", box(0.5, 1, 3.5, 12.5, 7, 7), -40, -40, 11, 11, 1, 1, 0, 6, NO_TIME));
		// A dolly along the styles on a long lens, which stacks them up
		shots.add(new Shot("casing_styles", "casing", box(5.5, 1, 4.5, 13.5, 6, 6), -8, -22, 12, 10, 1, 1, -8, 3, NO_TIME));
		lens("casing_styles", 40, 40);
		shots.add(new Shot("radiator_fan_basin", "heat", box(0, 2.6, 2, 5.4, 7.2, 5.5), -20, -42, 8, 12, 1.04, 0.94, 0, 6,
			NO_TIME));
		lens("radiator_fan_basin", 56, 50);
		shots.add(new Shot("wear_parts", "wear_parts", box(1, 0.8, 4.6, 7, 2.4, 5.4), 14, -14, 34, 31, 1.12, 1, 0, 3, NO_TIME));
		lens("wear_parts", 48, 44);
		shots.add(new Shot("gasket_saw", "wear_parts", box(11.2, 0.8, 4.2, 13.6, 2.6, 5.8), -8, -32, 28, 32, 1.12, 1, 0, 6, NO_TIME));
		lens("gasket_saw", 56, 50);
		shots.add(new Shot("gasket_line", "gasket", box(1, 1, 4.5, 10, 4.2, 6), 8, -16, 8, 5, 1.14, 1.06, 0, 3, NO_TIME));
		lens("gasket_line", 44, 40);
		shots.add(new Shot("service_cans", "service", box(-6, 0, 6, 5, 6, 10.5), 140, 116, 14, 12, 1.14, 1.06, 0, 6, NO_TIME));
		lens("service_cans", 56, 52);
		shots.add(new Shot("factory_flywheel", "factory", box(8, 1.5, 3.5, 11, 5, 6.8), 66, 42, 15, 10, 0.98, 0.86, 0, 3, NO_TIME));
		lens("factory_flywheel", 52, 46);
		shots.add(new Shot("factory_gearbox", "factory", box(-2, 1.5, 4, 2.5, 6.8, 6.5), -4, 22, 17, 13, 1.04, 0.92, 0, 6, NO_TIME));
		lens("factory_gearbox", 54, 50);
		// Up the column from low on a wide lens, then the flare against the sky on a long one
		shots.add(new Shot("refinery_column", "refinery", box(5, 0, 2, 10, 9, 6), -24, -48, 6, 0, 1.18, 1.08, 0, 6, GOLDEN_HOUR));
		lens("refinery_column", 64, 58);
		shots.add(new Shot("refinery_flare", "refinery", box(5.5, 5, 2.5, 9.5, 9.5, 5.5), 50, 26, -4, -10, 1, 0.86, 0, 3, NO_TIME));
		lens("refinery_flare", 44, 40);
	}

	/**
	 * After dark: close on the anti-lag V8's openings, a rev heard as pitch, and the pull-back the end lies over (see MOVES),
	 * its lens widening as it goes.
	 */
	private static void afterDark(List<Shot> shots) {
		shots.add(new Shot("antilag_flames", "night", box(5, 4, 3, 9, 8, 8), 130, 108, 1, 4, 0.9, 1.16, 0, 6, NIGHTFALL));
		lens("antilag_flames", 48, 42);
		shots.add(new Shot("finale_night", "night", box(5, 4, 3, 9, 8, 8), 70, 30, 4, 9, 0.95, 1, 0, 9, NO_TIME));
		lens("finale_night", 46, 52);
	}
}
