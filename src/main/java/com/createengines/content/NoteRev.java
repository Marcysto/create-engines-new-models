package com.createengines.content;

/**
 * How far an engine's whole voice has risen in pitch with its speed. Engines here mostly turn at 256 RPM at the most, so
 * even many cylinders fire too few times a second to be heard as a note: what is heard as pitch is where the pipes and
 * resonances ring. Held still, revving only made the same sound come faster. So they all sit lower in a slow engine, rise
 * together as it revs, and fall again as it slows or stalls. The firings themselves keep the crank's time.
 * <p>
 * The rise is measured against the fastest the shaft may turn (Create's speed limit and {@code power.rpmScale}), not
 * in fixed RPM: from a quarter of the limit up to it is the same rise whether that is 64 to 256 or 512 to 2048. Pure
 * Java, so it is tested.
 */
final class NoteRev {

	/** The fastest shaft where nothing says otherwise: Create's default speed limit. */
	static final float USUAL_TOP = 256;
	/** The share of the limit at which, and under which, the voice is as low as it goes. */
	static final float LOWEST_SHARE = 0.25f;
	/** Semitones the voice rises each time the speed doubles. */
	static final double PER_DOUBLING = 4;
	/**
	 * The rise moves in steps of this share of a semitone, so nothing is retuned for less. A sixteenth (6 cents) could be
	 * heard as stairs on a smooth rev (the author, 2026-12-04). A sixty-fourth (1.6 cents) still was, but that was the
	 * speed it followed moving in steps (see {@code EngineNoteDrive}), not this; a hundred and twenty-eighth (0.8 cents) is
	 * under what the ear tells apart once the speed is smooth, and a retune is cheap.
	 */
	private static final double STEPS = 128;

	private NoteRev() {
	}

	/**
	 * What the voice's frequencies are multiplied by at {@code rpm}: 1 at the limit and past it, where the voice is where
	 * the build puts it, and under 1 below.
	 *
	 * @param top the fastest the shaft may turn, RPM; {@link #USUAL_TOP} if unusable
	 */
	static float of(float rpm, float top) {
		if (!Float.isFinite(rpm))
			return 1;
		float limit = top > 0 && Float.isFinite(top) ? top : USUAL_TOP;
		float share = Math.clamp(rpm / limit, LOWEST_SHARE, 1);
		double semitones = PER_DOUBLING * Math.log(share) / Math.log(2);
		return (float) Math.pow(2, Math.round(semitones * STEPS) / (STEPS * 12));
	}
}
