package com.createengines.engine;

/**
 * The average rate a build's wear total has climbed at over a stretch of a Black Box tape. It is fed the tape's seconds
 * in order. Only seconds the engine spent turning count, and a second that wear cannot be read from is left out: one with
 * no total, one in which a part failed (it jumps to spent), and one in which the total fell (a part was repaired or
 * replaced).
 */
final class WearAverage {

	/** Seconds of running there must be before a rate is worth showing. */
	static final int LEAST_SECONDS = 10;

	private double gained;
	private int seconds;

	/**
	 * One second of the tape.
	 *
	 * @param before the wear total a second earlier, 0 to 1, or below 0 for none
	 * @param after  the wear total at this second, likewise
	 */
	void add(float before, float after, boolean turning, boolean failed) {
		if (!turning || failed || !(before >= 0) || !(after >= before))
			return;
		gained += after - before;
		seconds++;
	}

	/** Percent of the build's life an hour of running, or -1 while too little has been read. */
	float perHour() {
		return seconds < LEAST_SECONDS ? -1 : (float) (gained / seconds * 3600 * 100);
	}
}
