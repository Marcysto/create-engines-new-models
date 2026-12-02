package com.createengines.content;

/**
 * What the brakes add to an engine note.
 * <p>
 * A compression brake lets each cylinder's squeezed charge out at the top of its stroke, from far higher a pressure than
 * any exhaust stroke starts at: a sharp wavefront, a hard blow into the pipe and a short tearing rush of gas, driven hard
 * enough to come out flat and raspy. Each is heard where the engine fires, so a braking engine rattles in its own rhythm.
 * <p>
 * An exhaust brake shuts a butterfly in the pipe: every pulse of gas swells a pressure behind it, which squeals out past
 * the blade as a rush that rises and sags with the pulses, and each pulse lands dull and heavy against it. The blade claps
 * shut, and opening it lets the held pressure go in one falling breath. How muffled and choked the note itself is, is
 * {@link NoteListening}'s part.
 * <p>
 * Everything is shaped noise and one-off grains, with a noise of its own, so an engine with no brake on sounds to the
 * sample as it did. Nothing is worked out while no brake sounds. Pure Java; the sound thread alone uses it.
 */
final class NoteBrakes {

	private static final int RATE = EngineNoteSynth.SAMPLE_RATE;
	private static final int OUTLETS = EngineNoteSynth.MOST_OUTLETS;

	/** The compression release: the blow into the pipe, the rush heard past it, the rush down it and the wavefront. */
	private static final float BLOW = 26f;
	private static final float TEAR = 34f;
	private static final float TEAR_PIPED = 12f;
	private static final float FRONT = 54f;
	/** How far the wavefront's low-pass follows each sample: a pole near 2.2 kHz. */
	private static final float FRONT_EDGE = 0.35f;
	/** How hard the rush is driven into its own clip: what makes it flat and hard-edged. */
	private static final float TEAR_DRIVE = 3.2f;
	/** The blow-down of a small cylinder and how much longer a big one's lasts, seconds to fall to about a third. */
	private static final double BLOW_FALL = 0.0022;
	private static final double BLOW_BIGGER = 0.0022;
	private static final double TEAR_FALL = 0.011;
	private static final double TEAR_BIGGER = 0.009;
	/** Where the rush sits, in hertz: a small cylinder's and how far a big one takes it down. */
	private static final double TEAR_TOP = 2300;
	private static final double TEAR_TOP_BIGGER = -900;
	private static final double TEAR_FLOOR = 520;
	private static final double TEAR_FLOOR_BIGGER = -270;
	/** The most of the gap to the next release a rush lasts, so a fast engine still rattles and does not roar. */
	private static final double OF_THE_GAP = 0.3;

	/** Releases a second at which each has come down by 3 dB. */
	private static final float CROWDED_AT = 14;

	/** The exhaust brake: how loud the rush past the blade is, and the thud of each pulse against it. */
	private static final float HISS = 13.5f;
	private static final float WHUFF = 6.5f;
	/** Seconds in which the pressure held behind the blade falls to about a third, and how fast a pulse swells it. */
	private static final float HELD_FALL = fall(0.17);
	private static final float HELD_RISE = pole(14);
	private static final float PULSE_SHARE = 0.65f;
	/** Where the rush past the blade sits: it rises the further the blade is shut and the narrower the gap. */
	private static final double HISS_FLOOR = 450;
	private static final double HISS_TOP = 1400;
	private static final double HISS_SHUT = 1500;
	/** The blade clapping shut. */
	private static final float CLAP = 48f;
	private static final float CLAP_BLOW = 2.8f;
	private static final float CLAP_FALL = fall(0.012);
	/** The held pressure let go: a breath that opens in a hundredth of a second, falls and darkens. */
	private static final float LET = 39f;
	private static final float LET_BLOW = 1.8f;
	private static final float LET_RISE = pole(45);
	private static final float LET_FALL = fall(0.13);
	/** A blade worked again sooner than this makes no second clap. */
	private static final int BETWEEN_CLAPS = RATE / 6;

	private static final float RISE = pole(900);
	private static final float WHUFF_RISE = pole(120);
	private static final float WHUFF_FALL = fall(0.02);
	private static final float GLIDE = (float) (1 - Math.exp(-EngineNoteSynth.SLOW_EVERY / (0.03 * RATE)));
	private static final float SILENT = 0.0004f;

	private static float pole(double hz) {
		return (float) (1 - Math.exp(-2 * Math.PI * hz / RATE));
	}

	private static float fall(double seconds) {
		return (float) Math.exp(-1 / (seconds * RATE));
	}

	/** Noise between two edges: three poles off the top, so little is left up where it would fizz, and one off the bottom. */
	private static final class Band {
		private float top = pole(HISS_TOP);
		private float floor = pole(HISS_FLOOR);
		private float one;
		private float two;
		private float three;
		private float under;

		void place(double from, double to) {
			floor = pole(from);
			top = pole(to);
		}

		float next(float noise) {
			one = Denormals.flush(one + top * (noise - one));
			two = Denormals.flush(two + top * (one - two));
			three = Denormals.flush(three + top * (two - three));
			under = Denormals.flush(under + floor * (three - under));
			return three - under;
		}

		void clear() {
			one = two = three = under = 0;
		}
	}

	private final EngineGrains grains = EngineGrains.bank();

	/** The blow of a release into each pipe: what drives it, and what of it has opened. */
	private final float[] blowDrive = new float[OUTLETS];
	private final float[] blow = new float[OUTLETS];
	private float blowFall = fall(BLOW_FALL);
	/** The rush of the releases, out of open outlets and through mufflers. */
	private float tearOpenDrive;
	private float tearOpen;
	private float tearShutDrive;
	private float tearShut;
	private float tearFall = fall(TEAR_FALL);
	private final Band tear = new Band();
	private final GrainBus openFronts = new GrainBus();
	private final GrainBus shutFronts = new GrainBus();
	private float frontOpen;
	private float frontShut;
	private float tearSize = -1;
	private int take;

	/** How far shut each outlet's blade is asked to be, and is. */
	private final float[] asked = new float[OUTLETS];
	private final float[] shut = new float[OUTLETS];
	private final float[] muffled = new float[OUTLETS];
	/** The pressure held behind each blade as the pulses leave it, and as it is heard. */
	private final float[] held = new float[OUTLETS];
	private final float[] swell = new float[OUTLETS];
	private final float[] whuffDrive = new float[OUTLETS];
	private final float[] whuff = new float[OUTLETS];
	private final Band hiss = new Band();
	private final Band clapBand = new Band();
	private final Band letBand = new Band();
	private float clapOpen;
	private float clapShut;
	private float letOpenDrive;
	private float letOpen;
	private float letShutDrive;
	private float letShut;
	private int sinceClap = BETWEEN_CLAPS;
	/** Whether the valves have been seen on a turning engine: how they stood then is no change to be heard. */
	private boolean seen;
	private float placedFor = -1;

	private final float[] into = new float[OUTLETS];
	private float open;
	private float closed;
	private int random = 0x1F83D9AB;
	/** Samples a brake's sound still has to run at the least, so an idle one costs one test a sample. */
	private int running;
	private static final int AT_LEAST = RATE / 20;
	/** The outlets the engine has: the rest are never worked out. */
	private int count = 1;
	private int sinceDarkened;

	NoteBrakes() {
		clapBand.place(260, 1700);
		letBand.place(240, 1500);
	}

	/**
	 * A compression release out of {@code outlet}.
	 *
	 * @param strength the firing's strength times how hard the brake is on, about 1 for a whole one
	 * @param size     how big each cylinder sounds, 0 to 1
	 * @param muffle   how muffled the outlet is
	 * @param apart    releases a second
	 */
	void release(int outlet, float strength, float size, float muffle, float apart) {
		if (!(strength > 0))
			return;
		if (size != tearSize) {
			tearSize = size;
			blowFall = fall(BLOW_FALL + BLOW_BIGGER * size);
			tear.place(TEAR_FLOOR + TEAR_FLOOR_BIGGER * size, TEAR_TOP + TEAR_TOP_BIGGER * size);
		}
		// Releases crowding together each give way a little, or a fast engine would only be one flat roar
		strength /= (float) Math.sqrt(1 + apart / CROWDED_AT);
		double lasts = TEAR_FALL + TEAR_BIGGER * size;
		if (apart > 0)
			lasts = Math.min(lasts, OF_THE_GAP / apart);
		tearFall = fall(lasts);
		blowDrive[outlet] += strength;
		tearOpenDrive = Math.min(1.5f, tearOpenDrive + strength * (1 - muffle));
		tearShutDrive = Math.min(1.5f, tearShutDrive + strength * muffle);
		take = NoteFirings.nextTake(take, unit());
		float[] front = grains.crack(NoteFirings.sizeSet(size), take);
		openFronts.strike(front, strength * (1 - muffle) * FRONT);
		shutFronts.strike(front, strength * muffle * FRONT);
		running = AT_LEAST;
	}

	/** A pulse of gas out of {@code outlet}, which only a shut blade makes anything of. */
	void pushed(int outlet, float strength) {
		float blade = shut[outlet];
		if (blade <= 0 || !(strength > 0))
			return;
		held[outlet] += (1 - held[outlet]) * Math.min(1f, strength * PULSE_SHARE);
		whuffDrive[outlet] += strength * blade;
		running = AT_LEAST;
	}

	/**
	 * Takes up how far shut each outlet's blade is, once every {@link EngineNoteSynth#SLOW_EVERY} samples.
	 *
	 * @param blades  for each outlet, how far shut, 0 to 1; outlets it does not reach are open
	 * @param muffles how muffled each outlet is as built
	 * @param turning whether the engine is turning: a blade worked on a still one is not heard
	 */
	void follow(float[] blades, float[] muffles, int outlets, boolean turning) {
		sinceClap = Math.min(BETWEEN_CLAPS, sinceClap + EngineNoteSynth.SLOW_EVERY);
		count = outlets;
		if (!turning)
			return;
		float most = 0;
		for (int o = 0; o < OUTLETS; o++) {
			float wanted = o < outlets && o < blades.length ? blades[o] : 0;
			muffled[o] = muffles[o];
			if (seen && wanted > 0 && asked[o] == 0)
				clap(o, wanted);
			else if (seen && wanted == 0 && asked[o] > 0)
				let(o, asked[o]);
			// A brake already on when the engine is first heard is simply on
			if (!seen)
				shut[o] = wanted;
			asked[o] = wanted;
			shut[o] = Denormals.flush(shut[o] + (wanted - shut[o]) * GLIDE);
			if (wanted == 0 && shut[o] < 0.002f)
				shut[o] = 0;
			most = Math.max(most, shut[o]);
		}
		seen = true;
		if (Math.abs(most - placedFor) > 0.01f) {
			placedFor = most;
			hiss.place(HISS_FLOOR, HISS_TOP + HISS_SHUT * most);
		}
	}

	private void clap(int outlet, float blade) {
		if (sinceClap < BETWEEN_CLAPS)
			return;
		sinceClap = 0;
		clapOpen += blade * (1 - muffled[outlet]);
		clapShut += blade * muffled[outlet];
		whuffDrive[outlet] += CLAP_BLOW * blade / WHUFF;
		running = AT_LEAST;
	}

	/** The pressure behind an opening blade goes: as hard as it was shut, and more where it had built up. */
	private void let(int outlet, float blade) {
		float gone = blade * (0.4f + 0.6f * held[outlet]);
		letOpenDrive += gone * (1 - muffled[outlet]);
		letShutDrive += gone * muffled[outlet];
		blowDrive[outlet] += gone * LET_BLOW / BLOW;
		held[outlet] = 0;
		running = AT_LEAST;
	}

	/** Whether no brake is making a sound. */
	boolean idle() {
		return running == 0;
	}

	/** Moves on a sample; then {@link #into}, {@link #open} and {@link #shut} say what it is. Only while not idle. */
	void advance() {
		float loudest = 0;
		float openHeld = 0;
		float shutHeld = 0;
		float blowing = 0;
		for (int o = 0; o < count; o++) {
			blowDrive[o] = Denormals.flush(blowDrive[o] * blowFall);
			blow[o] = Denormals.flush(blow[o] + RISE * (blowDrive[o] - blow[o]));
			whuffDrive[o] = Denormals.flush(whuffDrive[o] * WHUFF_FALL);
			whuff[o] = Denormals.flush(whuff[o] + WHUFF_RISE * (whuffDrive[o] - whuff[o]));
			held[o] = Denormals.flush(held[o] * HELD_FALL);
			swell[o] = Denormals.flush(swell[o] + HELD_RISE * (held[o] - swell[o]));
			into[o] = blow[o] * BLOW + whuff[o] * WHUFF;
			blowing += blow[o];
			float rushing = swell[o] * shut[o];
			openHeld += rushing * (1 - muffled[o]);
			shutHeld += rushing * muffled[o];
			loudest = Math.max(loudest, Math.max(blow[o], Math.max(whuff[o], rushing)));
		}
		open = 0;
		closed = 0;
		tearOpenDrive = Denormals.flush(tearOpenDrive * tearFall);
		tearOpen = Denormals.flush(tearOpen + RISE * (tearOpenDrive - tearOpen));
		tearShutDrive = Denormals.flush(tearShutDrive * tearFall);
		tearShut = Denormals.flush(tearShut + RISE * (tearShutDrive - tearShut));
		if (tearOpen > SILENT || tearShut > SILENT) {
			float gas = tear.next(white());
			// Driven into its own clip, each side as loud as it is, so a quiet release is soft and not only quiet
			float openGas = NoteMath.tanh(gas * tearOpen * TEAR_DRIVE);
			float shutGas = NoteMath.tanh(gas * tearShut * TEAR_DRIVE);
			open += openGas * TEAR;
			closed += shutGas * TEAR;
			float down = (openGas + shutGas) * TEAR_PIPED;
			// Down whichever pipes are blowing
			if (blowing > SILENT)
				for (int o = 0; o < count; o++)
					into[o] += down * blow[o] / blowing;
			loudest = Math.max(loudest, Math.max(tearOpen, tearShut));
		}
		// The wavefront comes down the exhaust too, which takes its glassy edge off
		frontOpen = Denormals.flush(frontOpen + FRONT_EDGE * (openFronts.take() - frontOpen));
		frontShut = Denormals.flush(frontShut + FRONT_EDGE * (shutFronts.take() - frontShut));
		open += frontOpen;
		closed += frontShut;
		if (openHeld > SILENT || shutHeld > SILENT) {
			float rush = hiss.next(white()) * HISS;
			open += rush * openHeld;
			closed += rush * shutHeld;
		}
		if (clapOpen > SILENT || clapShut > SILENT) {
			float slap = clapBand.next(white()) * CLAP;
			open += slap * clapOpen;
			closed += slap * clapShut;
			clapOpen *= CLAP_FALL;
			clapShut *= CLAP_FALL;
			loudest = Math.max(loudest, Math.max(clapOpen, clapShut));
		} else
			clapOpen = clapShut = 0;
		letOpenDrive = Denormals.flush(letOpenDrive * LET_FALL);
		letOpen = Denormals.flush(letOpen + LET_RISE * (letOpenDrive - letOpen));
		letShutDrive = Denormals.flush(letShutDrive * LET_FALL);
		letShut = Denormals.flush(letShut + LET_RISE * (letShutDrive - letShut));
		if (letOpen > SILENT || letShut > SILENT) {
			// It darkens as it goes, moved no oftener than the note's own tuning is
			float left = Math.max(letOpen, letShut);
			if (--sinceDarkened <= 0) {
				sinceDarkened = EngineNoteSynth.SLOW_EVERY;
				letBand.place(240, 500 + 2400 * Math.min(1f, left));
			}
			float breath = letBand.next(white()) * LET;
			open += breath * letOpen;
			closed += breath * letShut;
			loudest = Math.max(loudest, left);
		}
		loudest = Math.max(loudest, Math.max(Math.abs(frontOpen), Math.abs(frontShut)) / FRONT);
		if (loudest > SILENT || !openFronts.idle() || !shutFronts.idle())
			running = AT_LEAST;
		else if (--running == 0)
			quiet();
	}

	/** What this sample puts into {@code outlet}'s pipe. */
	float into(int outlet) {
		return into[outlet];
	}

	/** What this sample leaves open outlets straight, past their pipes. */
	float open() {
		return open;
	}

	/** And through mufflers. */
	float shut() {
		return closed;
	}

	/** Rung out: what is left is too small to hear, and is dropped so the next starts from rest. */
	private void quiet() {
		java.util.Arrays.fill(blowDrive, 0);
		java.util.Arrays.fill(blow, 0);
		java.util.Arrays.fill(whuffDrive, 0);
		java.util.Arrays.fill(whuff, 0);
		java.util.Arrays.fill(held, 0);
		java.util.Arrays.fill(swell, 0);
		java.util.Arrays.fill(into, 0);
		tearOpenDrive = tearOpen = tearShutDrive = tearShut = 0;
		letOpenDrive = letOpen = letShutDrive = letShut = clapOpen = clapShut = 0;
		open = closed = frontOpen = frontShut = 0;
		tear.clear();
		hiss.clear();
		clapBand.clear();
		letBand.clear();
	}

	void clear() {
		quiet();
		openFronts.clear();
		shutFronts.clear();
		java.util.Arrays.fill(asked, 0);
		java.util.Arrays.fill(shut, 0);
		seen = false;
		placedFor = -1;
		sinceDarkened = 0;
		sinceClap = BETWEEN_CLAPS;
		running = 0;
	}

	private float unit() {
		return Math.clamp((white() + 1) * 0.5f, 0f, 1f);
	}

	/** White noise, -1 to 1, from its own sequence, so a brake leaves the note's own firings as they were. */
	private float white() {
		random ^= random << 13;
		random ^= random >>> 17;
		random ^= random << 5;
		return random / (float) Integer.MAX_VALUE;
	}
}
