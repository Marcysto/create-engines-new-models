package com.createengines.content;

/**
 * Where an engine's firings leave it: each exhaust outlet's pipe with the grains still being struck into it, the low boom of
 * its whole system and the lean its waves pick up on the way out ({@link NoteShock}). It adds up what leaves them, apart for
 * what goes through a muffler and what does not. Pure Java; the sound thread alone uses it.
 */
final class NoteOutlets {

	private static final int MOST = EngineNoteSynth.MOST_OUTLETS;

	/**
	 * Each outlet's pipe is a little apart from the others, as no two exhaust runs are alike, and the nearer outlets are heard a
	 * little louder: what lets the uneven rhythm of one bank be heard through the even rhythm of the whole.
	 */
	private static final float[] DETUNE = {1f, 1.047f, 0.958f, 1.083f};
	private static final float[] WEIGHT = {1f, 0.8f, 0.9f, 0.72f};
	/** How loud a middling outlet's boom is beside the pipes. */
	private static final float BOOM_WEIGHT = 10f;
	/** How far waves lean at full load, the share of that left at none, and the share of it a muffler swallows. */
	private static final float LEAN = 0.9f;
	private static final float IDLE_LEAN = 0.4f;
	private static final float MUFFLER_SWALLOWS = 0.8f;
	/** How far they lean with cylinders that crack softly, as a share, and what the hardest add to that. */
	private static final float SOFT_LEAN = 0.35f;
	private static final float SHARP_LEAN = 0.95f;
	/** What a muffler takes of the wave itself, beside its edge. */
	private static final float MUFFLED_LEVEL = 0.86f;

	private final ExhaustPipe[] pipes = new ExhaustPipe[MOST];
	private final GrainBus[] blows = new GrainBus[MOST];
	private final NoteBoom[] booms = new NoteBoom[MOST];
	private final NoteShock[] shocks = new NoteShock[MOST];
	private int inUse = 1;

	/** What left the pipes and the booms this sample, out of the open and through the mufflers. */
	float open;
	float shut;
	double boomOpen;
	double boomShut;

	NoteOutlets() {
		for (int o = 0; o < MOST; o++) {
			pipes[o] = new ExhaustPipe();
			blows[o] = new GrainBus();
			booms[o] = new NoteBoom();
			shocks[o] = new NoteShock();
		}
	}

	/** How many of them the engine has. */
	void use(int outlets) {
		inUse = outlets;
	}

	/** Tunes each pipe for the cylinders' size and its run, and each boom for its run, at {@code revved} times its usual note. */
	void tune(float size, EngineNoteSynth.Voice voice, float revved) {
		for (int o = 0; o < MOST; o++)
			pipes[o].tune(EngineNoteSynth.PIPE_HZ * NotePitch.pitch(size, voice.pipe(o)) * DETUNE[o]);
		boomAt(voice, revved);
	}

	/** Moves everything here that rings to where it does at these revs ({@link NoteRev}). */
	void bend(EngineNoteSynth.Voice voice, float revved) {
		for (ExhaustPipe pipe : pipes)
			pipe.bend(revved);
		boomAt(voice, revved);
	}

	private void boomAt(EngineNoteSynth.Voice voice, float revved) {
		for (int o = 0; o < MOST; o++)
			booms[o].tune(NotePitch.boomNote(voice.pipe(o)) * DETUNE[o] * revved);
	}

	/** Takes up how muffled each outlet is and how hard the engine works, and how sharply it cracks, 0 to 1. */
	void follow(float[] muffled, float load, float sharpness) {
		float worked = LEAN * Math.min(1f, IDLE_LEAN + (1.1f - IDLE_LEAN) * load)
			* (SOFT_LEAN + SHARP_LEAN * sharpness);
		for (int o = 0; o < MOST; o++) {
			pipes[o].muffle(muffled[o]);
			shocks[o].lean(worked * (1 - MUFFLER_SWALLOWS * muffled[o]));
		}
	}

	/** Lets the booms ring {@code times} their usual time, for firings far apart. */
	void ring(float times) {
		for (NoteBoom boom : booms)
			boom.ring(times);
	}

	/** Where an outlet's pipe rings now, in hertz. */
	double note(int outlet) {
		return pipes[outlet].note();
	}

	/** A grain into an outlet's pipe. */
	void blow(int outlet, float[] grain, float gain) {
		blows[outlet].strike(grain, gain);
	}

	/** Sets an outlet's boom going. */
	void boom(int outlet, float strength) {
		booms[outlet].strike(strength);
	}

	/**
	 * Works out what leaves this sample.
	 *
	 * @param flow      the rushes of gas, or null when there are none
	 * @param breath    how much of them is heard
	 * @param brakes    the compression releases, or null when there are none
	 * @param boomShare how much of the booms is heard
	 */
	void advance(NoteFlow flow, float breath, NoteBrakes brakes, float boomShare, float[] muffled) {
		open = shut = 0;
		boomOpen = boomShut = 0;
		for (int o = 0; o < inUse; o++) {
			float boom = booms[o].isStill() ? 0 : booms[o].next();
			float into = blows[o].take();
			if (flow != null)
				into += flow.next(o) * breath;
			if (brakes != null)
				into += brakes.into(o);
			float mouth = shocks[o].next(pipes[o].next(into)) * WEIGHT[o];
			double under55 = boom * BOOM_WEIGHT * boomShare * WEIGHT[o];
			open += mouth * (1 - muffled[o]);
			shut += mouth * muffled[o] * MUFFLED_LEVEL;
			boomOpen += under55 * (1 - muffled[o]);
			boomShut += under55 * muffled[o] * MUFFLED_LEVEL;
		}
	}

	/** Whether nothing is left ringing. */
	boolean isSilent() {
		for (int o = 0; o < MOST; o++)
			if (!blows[o].idle() || o < inUse && !(pipes[o].isSilent() && booms[o].isSilent()))
				return false;
		return true;
	}

	void clear() {
		for (int o = 0; o < MOST; o++) {
			pipes[o].clear();
			blows[o].clear();
			booms[o].clear();
			shocks[o].clear();
		}
	}
}
