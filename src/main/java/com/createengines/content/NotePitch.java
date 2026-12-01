package com.createengines.content;

/** Where an engine note's pipes and booms ring, from how big its cylinders are and how long each exhaust run is. Pure Java. */
final class NotePitch {

	/**
	 * Octaves a stub rings above a middling run, and a long run below it. Far less room downward than upward: taken much
	 * lower than this, a long run's boom drops under what is heard and leaves only the grit above it.
	 */
	private static final double STUB_OCTAVES = 1;
	private static final double LONG_OCTAVES = 0.4;
	/** Where a middling outlet's boom sits, in hertz. */
	private static final double BOOM_HZ = 55;

	private NotePitch() {
	}

	/**
	 * How much lower or higher a pipe rings than the middling one: a bigger cylinder and a longer run ring lower. 1 for a
	 * cylinder of middling size on a run of middling length, the pitch the note had before the build shaped it.
	 */
	static double pitch(float size, float pipe) {
		return (1.3 - 0.6 * size) * pipeTone(pipe);
	}

	/** How much higher (above 1) or lower a run rings than a middling one. */
	static double pipeTone(double pipe) {
		return Math.pow(2, 2 * (0.5 - pipe) * (pipe < 0.5 ? STUB_OCTAVES : LONG_OCTAVES));
	}

	/** Where an outlet's boom sits, in hertz: a longer run takes it a little lower, but never out of hearing. */
	static double boomNote(float pipe) {
		return BOOM_HZ * Math.pow(pipeTone(pipe), 0.35);
	}
}
