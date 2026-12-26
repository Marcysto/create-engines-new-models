package com.createengines.content.starter;

/**
 * What tells one kind of starter from another by ear ({@link StarterSynth}): how much of it is the pinion's teeth and how
 * much the motor. Both were picked by the author from takes (2026-12-26, docs/DESIGN.md), after a voice set level with
 * recordings, strongest from 1 to 2 kHz, proved tiring to listen to. Pure Java.
 */
enum StarterVoice {

	/** A plain starter: a gear grinding in a dull housing, its teeth soft and nearly even. */
	GEAR(3.2f, 3.2f, 0.01f, 0.5f, 1, false, 0.5f, 0.4f, 0.62f, 0.5f, 0.16f, 0.04f),
	/** A heavy starter: its reduction gearing hides the teeth, and a round, low motor heaves with each stroke. */
	MOTOR(1.2f, 3, 0.075f, 0.16f, 0.84f, true, 0.45f, 0.35f, 0.62f, 0.5f, 0.12f, 0.02f);

	/** How hard each tooth strikes the housing. */
	final float teeth;
	/** How hard the whole voice is pushed into its soft limit. */
	final float drive;
	/** The motor's hum: how loud, how much of that it keeps between strokes, and how much each stroke adds. */
	final float hum, humAtRest, humUnderLoad;
	/** Whether the hum has a motor's upper harmonics, and is heard only while it has the engine to turn. */
	final boolean fullMotor;
	/** What the clank of the pinion going in and the clack of it coming out are played at. */
	final float engage, release;
	/** How strongly each of the housing's resonances is heard. */
	final float[] housing;

	StarterVoice(float teeth, float drive, float hum, float humAtRest, float humUnderLoad, boolean fullMotor, float engage,
		float release, float... housing) {
		this.teeth = teeth;
		this.drive = drive;
		this.hum = hum;
		this.humAtRest = humAtRest;
		this.humUnderLoad = humUnderLoad;
		this.fullMotor = fullMotor;
		this.engage = engage;
		this.release = release;
		this.housing = housing;
	}
}
