package com.createengines.engine;

/**
 * The average rate running has worn a build at over a stretch of a Black Box tape. It is fed what each of the tape's
 * seconds added to the build's wear total (see {@code WearGain}), which is only what wearing did: a repair, a part swapped
 * in or out and a failure move the total but add nothing here. Only seconds the engine spent turning count.
 */
final class WearAverage {

	/** Seconds of running there must be before a rate is worth showing. */
	static final int LEAST_SECONDS = 10;

	private double gained;
	private int seconds;

	/**
	 * One second of the tape.
	 *
	 * @param added what that second added to the wear total, 0 to 1, or below 0 where it is not known
	 */
	void add(float added, boolean turning) {
		if (!turning || !(added >= 0))
			return;
		gained += added;
		seconds++;
	}

	/** Percent of the build's life an hour of running, or -1 while too little has been read. */
	float perHour() {
		return seconds < LEAST_SECONDS ? -1 : (float) (gained / seconds * 3600 * 100);
	}
}
