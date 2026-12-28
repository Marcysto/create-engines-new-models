package com.createengines.content;

/**
 * How the note takes to a throttle. A redstone signal opens a throttle within a tick and the note followed it, so a
 * pressure plate switched an engine between soft and hard at once, like a compression brake. A real engine takes a moment
 * to fill its manifold and build the flow in its exhaust, and longer to die down as the pipe empties: the load the note is
 * told swells over about a second and sags back over about two, and its level, crack and growl move with it. Pure Java so
 * it is tested; times are passed in.
 */
final class NoteSwell {

	/** Seconds in which the heard load covers about two thirds of the way up to what the engine says, and down to it. */
	static final double RISE = 0.45;
	static final double FALL = 0.9;

	private boolean started;
	private float heard;
	private long since;

	/** An idling, naturally aspirated engine cracks softly; load and boost make each firing hit harder. */
	static float sharpness(float load, float boost) {
		float boosted = Math.max(0f, Math.min(1f, boost));
		return Math.max(0f, Math.min(1f, 0.15f + 0.55f * Math.min(load, 1f) + 0.5f * boosted));
	}

	/**
	 * {@code now} working as hard as is heard at {@code nowNanos}, its firings cracking to match. An engine that is not
	 * turning or not burning is left as it is, and its next load is taken at once.
	 */
	EngineNoteSynth.Params swelled(EngineNoteSynth.Params now, float boost, long nowNanos) {
		if (now.combustion() <= 0 || now.rpm() <= 1) {
			reset();
			return now;
		}
		float load = toward(now.load(), nowNanos);
		return new EngineNoteSynth.Params(now.rpm(), now.firingAngles(), now.firingShare(), load, now.combustion(),
			now.size(), sharpness(load, boost), now.roughness(), now.voice(), now.voiceRpm());
	}

	/** The load to be heard at {@code nowNanos}, on the way to {@code load}, what the engine says now. */
	float toward(float load, long nowNanos) {
		// A figure that is no number would be held for good: pass it on and start afresh
		if (!Float.isFinite(load)) {
			started = false;
			return load;
		}
		if (!started) {
			started = true;
			heard = load;
		} else {
			double seconds = Math.max(0, (nowNanos - since) * 1e-9);
			heard = (float) (load + (heard - load) * Math.exp(-seconds / (load > heard ? RISE : FALL)));
		}
		since = nowNanos;
		return heard;
	}

	/** Forgets where it was, so the next load is taken at once. */
	void reset() {
		started = false;
	}
}
