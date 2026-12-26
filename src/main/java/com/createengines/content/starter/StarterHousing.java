package com.createengines.content.starter;

/**
 * The bell housing a starter is bolted to, as far as it is heard: four broad resonances that the pinion's teeth ring
 * ({@link StarterSynth}). They stand still while the gear's pitch moves through them, which is what makes the moving pitch
 * sound like a machine and not a siren. Recorded starters are strongest between 1 and 2 kHz; rung there, this one was
 * tiring to listen to, so it rings lower and duller than they do. A diesel's is a bigger casting, and lower still. How
 * strongly each resonance is heard is the voice's ({@link StarterVoice}). Pure Java, for one thread.
 */
final class StarterHousing {

	private static final float[] HZ = { 430, 760, 1220, 2100 };
	/** How soon each stops ringing: what a filter's band width is of its pitch. */
	private static final float[] DAMPING = { 0.4f, 0.34f, 0.34f, 0.4f };
	private static final float DIESEL = 0.82f;
	private static final float SILENT = 1e-12f;

	private final int sampleRate;
	private final float size;
	private final float[] level;
	private final float[] tune = new float[HZ.length];
	private final float[] low = new float[HZ.length];
	private final float[] band = new float[HZ.length];

	/**
	 * @param size  how high this one rings, 1 for the usual
	 * @param level how strongly each of its four resonances is heard
	 */
	StarterHousing(int sampleRate, float size, float[] level) {
		this.sampleRate = sampleRate;
		this.size = size;
		this.level = level;
		tune(false);
	}

	void tune(boolean diesel) {
		for (int i = 0; i < HZ.length; i++)
			tune[i] = 2 * (float) Math.sin(Math.PI * HZ[i] * size * (diesel ? DIESEL : 1) / sampleRate);
	}

	/** What is heard of it, struck by {@code x}. */
	float ring(float x) {
		float sum = 0;
		for (int i = 0; i < tune.length; i++) {
			low[i] += tune[i] * band[i];
			band[i] += tune[i] * (x - low[i] - DAMPING[i] * band[i]);
			sum += level[i] * band[i];
		}
		return sum;
	}

	/** Drops a ring too faint to matter, which would otherwise shrink for ever and slow the sound thread. */
	void settle() {
		for (int i = 0; i < tune.length; i++)
			if (Math.abs(low[i]) + Math.abs(band[i]) < SILENT)
				low[i] = band[i] = 0;
	}
}
