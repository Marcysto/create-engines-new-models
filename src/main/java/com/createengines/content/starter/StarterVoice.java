package com.createengines.content.starter;

/**
 * What tells one kind of starter from another by ear ({@link StarterSynth}): how fast the one measured voice is run, which
 * moves its pitch and the pace of its strokes together. Pure Java.
 */
enum StarterVoice {

	/** A plain starter: the voice as it was measured. */
	GEAR(1, 0.3f),
	/** A heavy starter: bigger, so lower and slower. */
	MOTOR(0.8f, 0.3f);

	/** How fast the voice is run, 1 as measured. */
	final float speed;
	/** What the clack of the pinion coming out is played at. */
	final float release;

	StarterVoice(float speed, float release) {
		this.speed = speed;
		this.release = release;
	}
}
