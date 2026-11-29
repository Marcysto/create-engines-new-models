package com.createengines.content;

/**
 * Takes the excess off any one firing harmonic of a dense engine ({@link NoteDense}). There the harmonics lie hundreds of
 * hertz apart, and where one lands on a resonance it can be most of what is heard: a whistle that comes and goes with the
 * revs (the author, 2026-11-28). The crank says exactly where each harmonic is, so each is followed by itself, and only
 * what it has beyond {@link #MOST} of the whole sound's power is taken away. The rest is left as it was: covering the tone
 * with noise instead was tried, and heard as air. Pure Java; the sound thread alone uses it.
 */
final class NoteWhistle {

	/** The most of the sound's power one harmonic may keep. */
	static final float MOST = 0.11f;
	/** The harmonics of the firing rate that are followed: the first is the note itself. */
	private static final int FIRST = 2;
	private static final int LAST = 8;
	/** Hertz under which a tone is part of the engine's note and over which it is too faint to matter. */
	private static final float LOWEST_HZ = 290;
	private static final float HIGHEST_HZ = 3000;
	/** How fast a harmonic's strength is followed: about a thirtieth of a second, a few hertz either side of it. */
	private static final float FOLLOW = (float) (1 - Math.exp(-1 / (0.03 * EngineNoteSynth.SAMPLE_RATE)));

	private final float[] real = new float[LAST + 1];
	private final float[] imaginary = new float[LAST + 1];
	private float power;

	/**
	 * The sample with any harmonic that stands out turned down.
	 *
	 * @param turns          firings gone by in the cycle, whole and part: where the crank is among them
	 * @param firingsASecond the firing rate
	 * @param share          how much of the excess to take, 0 to 1
	 */
	float next(float sample, double turns, float firingsASecond, float share) {
		power = Denormals.flush(power + FOLLOW * (sample * sample - power));
		double angle = 2 * Math.PI * (turns - Math.floor(turns));
		float stepCos = NoteMath.sin(angle + Math.PI / 2);
		float stepSin = NoteMath.sin(angle);
		float cos = stepCos;
		float sin = stepSin;
		float taken = 0;
		for (int harmonic = FIRST; harmonic <= LAST; harmonic++) {
			float turned = cos * stepCos - sin * stepSin;
			sin = sin * stepCos + cos * stepSin;
			cos = turned;
			float re = real[harmonic] = Denormals.flush(real[harmonic] + FOLLOW * (sample * cos - real[harmonic]));
			float im = imaginary[harmonic] = Denormals.flush(imaginary[harmonic]
				+ FOLLOW * (sample * sin - imaginary[harmonic]));
			float hz = harmonic * firingsASecond;
			if (hz < LOWEST_HZ || hz > HIGHEST_HZ)
				continue;
			float own = 2 * (re * re + im * im);
			// Against the rest of the sound, as that is what is left beside it once its excess has gone
			float most = Math.max(0, power - own) * MOST / (1 - MOST);
			if (own > most)
				taken += (1 - (float) Math.sqrt(most / own)) * 2 * (re * cos + im * sin);
		}
		return sample - share * taken;
	}

	void clear() {
		java.util.Arrays.fill(real, 0);
		java.util.Arrays.fill(imaginary, 0);
		power = 0;
	}
}
