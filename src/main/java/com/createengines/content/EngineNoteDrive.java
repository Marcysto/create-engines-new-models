package com.createengines.content;

import com.createengines.engine.ServerLimits;
import com.createengines.config.CEClientConfig;
import com.createengines.content.crankshaft.CrankshaftBlockEntity;
import com.createengines.engine.EngineSummary;
import com.createengines.engine.sim.OutputGearing;

/**
 * Hands one {@link EngineNoteSynth} what its engine is doing each tick, aimed ahead by the time the audio waits to be
 * heard ({@link NoteLookahead}), and where its cam was seen. One for each synthesizer, a note's or the room voice's.
 * Client thread only.
 */
final class EngineNoteDrive {

	/** About how long the synthesizer takes to follow what it is told, in seconds: on top of the queue. */
	private static final double FOLLOWS = 0.09;
	private static final double AHEAD = EngineNoteSynth.OUTPUT_LATENCY + FOLLOWS;
	/** The furthest the speed (as a share of itself) and the load are carried past what the engine says. */
	private static final float MOST_RPM = 0.15f;
	private static final float MOST_LOAD = 0.15f;

	private final NoteLookahead rpm = new NoteLookahead();
	private final NoteLookahead load = new NoteLookahead();
	private final NoteGlide firingGlide = new NoteGlide();
	private final NoteGlide voiceGlide = new NoteGlide();
	private final NoteSwell swell = new NoteSwell();

	/**
	 * Firings a second from which they are heard as a tone and not one by one, and from which the drawn crank is no longer
	 * kept step with at all. Between the two the speed passes from the crank's to the engine's own.
	 */
	static final float TONE_FROM = 30;
	static final float TONE_WHOLLY = 45;

	/** What the synthesizer should be told for {@code now}, were it heard {@link #AHEAD} later. */
	EngineNoteSynth.Params ahead(EngineNoteSynth.Params now, long nowNanos) {
		if (now.combustion() <= 0 || now.rpm() <= 1)
			return now;
		float speed = rpm.ahead(now.rpm(), nowNanos, AHEAD, MOST_RPM * now.rpm());
		float worked = load.ahead(now.load(), nowNanos, AHEAD, MOST_LOAD);
		return now.atRpm(Math.max(1, speed))
			.atLoad(Math.clamp(worked, 0, 1.3f));
	}

	/** How far the firings have left the drawn crank's time for the engine's own, 0 to 1 ({@link #TONE_FROM}). */
	static float toneShare(int firings, float rpm) {
		return Math.clamp((firings * rpm / 120 - TONE_FROM) / (TONE_WHOLLY - TONE_FROM), 0, 1);
	}

	/** {@code now} with its speeds glided from the last ones told ({@link NoteGlide}); a stopped engine starts afresh. */
	EngineNoteSynth.Params smooth(EngineNoteSynth.Params now, long nowNanos) {
		if (now.rpm() <= 1) {
			firingGlide.reset();
			voiceGlide.reset();
			return now;
		}
		return now.atRpm(firingGlide.toward(now.rpm(), nowNanos))
			.voicedAt(voiceGlide.toward(now.voiceRpm(), nowNanos));
	}

	/** What the synthesizer is to play for this engine now, and where its cam was seen, if the note can keep step with it. */
	void drive(EngineNoteSynth synth, CrankshaftBlockEntity crank, EngineSummary summary, double phase, long seenAt) {
		EngineNoteSynth.Params wanted = EngineNoteSound.params(summary);
		float drawn = crank.getTheoreticalSpeed();
		synth.setTopRpm((float) OutputGearing.shaftLimit(ServerLimits.rpmScale(), ServerLimits.maxRotationSpeed()));
		// The firings follow the drawn crank, whose speed the engine sends only every half second or so and in steps of a
		// few percent (ShaftPublisher): heard as the pitch, those were stairs. The voice rises with the engine's own speed,
		// and so do the firings once there are too many to tell apart. That too is only sent now and then, so both glide.
		float own = Math.abs(summary.rpm());
		float told = EngineChorus.noteRpm(summary.rpm(), drawn);
		float tone = toneShare(summary.firingAngles().length, own);
		long now = System.nanoTime();
		synth.set(swell.swelled(smooth(ahead(wanted.atRpm(told + (own - told) * tone)
			.voicedAt(own), now), now), summary.boost(), now));
		// The overrun's pops listen for the lift-off itself, which the swell would draw out
		synth.burbles.asked(wanted.load());
		synth.setMuffling(summary.muffling());
		synth.setBangLevel(CEClientConfig.bangVolume());
		synth.setFaults(summary.sound().faults());
		if (tone == 0 && !Double.isNaN(phase) && EngineChorus.followsDrawing(summary.rpm(), drawn))
			synth.sight(phase, seenAt);
	}
}
