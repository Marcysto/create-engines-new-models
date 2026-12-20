package com.createengines.content;

import com.createengines.engine.EngineSound;

/**
 * An engine's exhaust note, made up as it is heard instead of played from a loop. Every firing the engine's firing order
 * puts in its 720 degree cycle strikes a grain, a single firing synthesized beforehand ({@link EngineGrains}), into the
 * modelled pipe of the outlet it goes out of ({@link ExhaustPipe}), so an even straight six hums at one pitch, a V-twin
 * potato-potatoes, a four with a dead cylinder limps, and a rotary buzzes, all from the same code and nothing recorded.
 * <p>
 * Each firing also sends a rush of gas down its pipe ({@link NoteFlow}), and what leaves the pipes goes through the
 * resonances of the kind of engine it is ({@link NoteTimbre}). Under that are a low thump on each firing, a faint
 * mechanical bed that turns with the crank and, where firings run together, a tone at their rate. Between a slow
 * engine's firings are its other strokes and a steady bed ({@link NoteBed}).
 * <p>
 * What the engine is built of shapes it ({@link Voice}): each exhaust outlet rings its own pipe, tuned by the run's length and
 * the cylinders' size, so the firings an outlet gets, even or uneven, are heard as that outlet's rhythm; compression-ignition
 * fuels knock; and no two firings are quite alike, least of all at idle or on a rough, crude engine. A plain voice is one
 * outlet of middling length, the note as it was before the build shaped it.
 * <p>
 * Pure Java with no Minecraft in it, so the numbers can be tested and rendered to a file. The game thread hands over
 * what the engine is doing with {@link #set}; the audio thread asks for samples with {@link #render} and follows the
 * speed and loudness smoothly between the two.
 */
public final class EngineNoteSynth {

	public static final int SAMPLE_RATE = 32000;

	/**
	 * What the engine is doing.
	 *
	 * @param rpm          crankshaft speed
	 * @param firingAngles where in the 720 degree cycle each cylinder fires, sorted
	 * @param firingShare  the share of firings that light, 0 to 1: the rest are misfires and make a faint puff
	 * @param load         how hard it is working against what it could do, 0 to about 1.3
	 * @param combustion   how much of the note is burning: 1 for a running engine, a quarter for a coasting or cranking one
	 *                     (only air being pumped), 0 for silence
		 * @param size         how big each cylinder sounds, 0 to 1: a big one thumps lower and its crack hangs on longer
		 * @param sharpness    how hard each firing cracks, 0 to 1: boost, a hot engine and a hard-worked one crack harder
	 */
	public record Params(float rpm, float[] firingAngles, float firingShare, float load, float combustion, float size,
							 float sharpness, float roughness, Voice voice, float voiceRpm) {

				/** A voice that rises with the same speed the firings keep. */
				public Params(float rpm, float[] firingAngles, float firingShare, float load, float combustion, float size,
							  float sharpness, float roughness, Voice voice) {
					this(rpm, firingAngles, firingShare, load, combustion, size, sharpness, roughness, voice, rpm);
				}

			/** An engine of middling size and sharpness. */
			public Params(float rpm, float[] firingAngles, float firingShare, float load, float combustion) {
				this(rpm, firingAngles, firingShare, load, combustion, 0.5f, 0.5f);
			}

			/** An engine that runs smoothly, with a plain voice. */
			public Params(float rpm, float[] firingAngles, float firingShare, float load, float combustion, float size,
						  float sharpness) {
				this(rpm, firingAngles, firingShare, load, combustion, size, sharpness, 0, Voice.PLAIN);
			}

		public static final Params SILENT = new Params(0, new float[0], 1, 0, 0);

		/** The same engine at another speed. */
		Params atRpm(float speed) {
			return new Params(speed, firingAngles, firingShare, load, combustion, size, sharpness, roughness, voice, voiceRpm);
		}

		/**
		 * The same engine whose voice rises with {@code speed} while its firings keep their own. The firings follow the drawn
		 * crank, which the engine sends a new speed to only now and then, in steps; the voice follows the engine's own
		 * speed, which moves smoothly.
		 */
		Params voicedAt(float speed) {
			return new Params(rpm, firingAngles, firingShare, load, combustion, size, sharpness, roughness, voice, speed);
		}

		/** The same engine working harder or less hard. */
		Params atLoad(float worked) {
			return new Params(rpm, firingAngles, firingShare, worked, combustion, size, sharpness, roughness, voice, voiceRpm);
		}
	}

	/** How the fuel is lit: a spark, or the heat of compression, which knocks. */
	public enum Ignition {
		SPARK, COMPRESSION
	}

	/**
	 * What the engine is built of, as far as it changes the sound. The game works it out from the build; it changes only when
	 * the build does.
	 *
	 * @param outlet     for each firing angle, in the same order, which exhaust outlet it goes out of, 0 to {@link #MOST_OUTLETS}
	 *                   - 1. Banks that share an exhaust share an outlet. Empty: every firing goes out of outlet 0
	 * @param pipeLength for each outlet, how long its exhaust run is, 0 (a stub) to 1 (a long run): a longer one rings lower
	 * @param ignition   spark or compression
	 * @param precision  how much of the engine is precision parts, 0 (all crude) to 1: crude parts fire less evenly
	 * @param enclosure  how much of the engine is clad in casing, 0 to 1: a clad engine is heard dulled, its crack muffled
	 * @param muffle     for each outlet, how much of its gas goes through a muffler, 0 to 1. Empty: every outlet is muffled as
	 *                   much as {@link #setMuffling} says
	 * @param rotary     rotor housings rather than cylinders: it buzzes
	 * @param brake      how hard a compression brake is on, 0 to 1: each firing's place lets its charge go as hard
	 * @param choke      for each outlet, how far shut an exhaust brake holds it, 0 to 1. Empty: none is
	 */
	public record Voice(int[] outlet, float[] pipeLength, Ignition ignition, float precision, float enclosure,
						float[] muffle, boolean rotary, float brake, float[] choke) {

		/** A voice with no exhaust brake shut. */
		public Voice(int[] outlet, float[] pipeLength, Ignition ignition, float precision, float enclosure,
					 float[] muffle, boolean rotary, float brake) {
			this(outlet, pipeLength, ignition, precision, enclosure, muffle, rotary, brake, new float[0]);
		}

		/** A voice with no brake on. */
		public Voice(int[] outlet, float[] pipeLength, Ignition ignition, float precision, float enclosure,
					 float[] muffle, boolean rotary) {
			this(outlet, pipeLength, ignition, precision, enclosure, muffle, rotary, 0);
		}

		/** A piston engine's voice. */
		public Voice(int[] outlet, float[] pipeLength, Ignition ignition, float precision, float enclosure,
					 float[] muffle) {
			this(outlet, pipeLength, ignition, precision, enclosure, muffle, false);
		}

		/** A voice whose outlets are all muffled alike, as {@link #setMuffling} says. */
		public Voice(int[] outlet, float[] pipeLength, Ignition ignition, float precision, float enclosure) {
			this(outlet, pipeLength, ignition, precision, enclosure, new float[0]);
		}

		/** One outlet of middling length, a smooth spark engine: the note before the build shaped it. */
		public static final Voice PLAIN = new Voice(new int[0], new float[0], Ignition.SPARK, 1f, 0f);

		/** The voice for what the server says the engine is built of; plain for an engine it said nothing about. */
		static Voice of(EngineSound sound) {
			if (sound == null || sound == EngineSound.NONE)
				return PLAIN;
			return new Voice(sound.outlets(), sound.pipes(), sound.compression() ? Ignition.COMPRESSION : Ignition.SPARK,
				sound.precision(), sound.enclosure(), sound.muffles(), sound.rotary(), sound.brake(), sound.chokes());
		}

		/** A voice for an engine with no casing round it. */
		public Voice(int[] outlet, float[] pipeLength, Ignition ignition, float precision) {
			this(outlet, pipeLength, ignition, precision, 0f);
		}

		/** Whether two voices ring the same pipes, so the resonances need no retuning. */
		boolean tunedLike(Voice other) {
			return other != null && java.util.Arrays.equals(pipeLength, other.pipeLength);
		}

		/** How many outlets ring pipes: one more than the highest any firing goes out of. */
		int outlets() {
			int most = 0;
			for (int o : outlet)
				most = Math.max(most, o);
			return most + 1;
		}

		float pipe(int outlet) {
			return outlet < pipeLength.length ? pipeLength[outlet] : 0.5f;
		}
	}

	/** At most this many outlets ring pipes of their own. */
	public static final int MOST_OUTLETS = 4;

	private static final double CYCLE = 720;

	/** Where a middling pipe rings, in hertz, before the cylinders' size and the run's length move it. */
	private static final double PIPE_HZ = 86;
	/** How hard the grains strike the pipes, and how loud the crack and the knock are beside them. */
	private static final float BODY_WEIGHT = 110f;
	private static final float CRACK_WEIGHT = 100f;
	private static final float CRACK_FLOOR = 0.2f;
	private static final float KNOCK_WEIGHT = 120f;
	/** The weight of a compression release's body in its pipe, under what {@link NoteBrakes} makes of it. */
	private static final float RELEASE_BODY = 70f;
	/** Firings a second at which the crack has faded to half: on each of a hundred a second it would only buzz. */
	private static final float CRACK_FADE_AT = 20;
	/** Firings a second at which one thump has not quite died before the next starts. */
	private static final float THUMPS_BEFORE_PILE_UP = 16;
	private static final float TONE_FROM = 40;
	/** Per-sample share of the way to the asked-for speed and loudness: about a tenth of a second. */
	private static final float FOLLOW = (float) (1 / (0.0907 * SAMPLE_RATE));
	/** How loud a middling outlet's boom is beside the pipes, and the firing rate that thins it. */
	private static final float BOOM_WEIGHT = 10f;
	private static final float BOOMS_BEFORE_PILE_UP = 28f;
	/** How much of a deep engine's crack is taken away. */
	private static final float DEEP_SOFTER = 0.4f;
	/** Overall level, set so a running engine sits around a fifth of full scale. */
	private static final float LEVEL = 0.035f;

	/**
	 * Each outlet's pipe is a little apart from the others, as no two exhaust runs are alike, and the nearer outlets are heard a
	 * little louder: what lets the uneven rhythm of one bank be heard through the even rhythm of the whole.
	 */
	private static final float[] OUTLET_DETUNE = {1f, 1.047f, 0.958f, 1.083f};
	private static final float[] OUTLET_WEIGHT = {1f, 0.8f, 0.9f, 0.72f};

	private final EngineGrains grains = EngineGrains.bank();
	/** Each outlet's pipe, and the grains still being struck into it. */
	private final ExhaustPipe[] pipes = new ExhaustPipe[MOST_OUTLETS];
	private final GrainBus[] blows = new GrainBus[MOST_OUTLETS];
	/** Each outlet's low boom, which a big engine has. */
	private final NoteBoom[] booms = new NoteBoom[MOST_OUTLETS];
	private final NoteRaps raps = new NoteRaps();
	private final NoteBrakes brakes = new NoteBrakes();
	/** The take last struck of each kind, so the next is another. */
	private final int[] blowTake = new int[MOST_OUTLETS];
	private int crackTake;
	private int knockTake;
	private int outlets = 1;
	private int[] outletOf = new int[0];
	private Voice tunedVoice;
	private float tunedSize = Float.NaN;
	/** The closest two firings come, for the jitter. */
	private float closestFirings = (float) CYCLE;
	private double nextJitter;
	private float jitterDegrees;
	private float strengthSpread = 0.1f;

	private volatile NotePrepared prepared = NotePrepared.of(Params.SILENT, null);
	/** The kind of engine the note is heard as, kept from the last that listed its firings. */
	private NoteTimbre timbre = prepared.timbre();
	/** That tone as it sounds at the present speed. */
	private final NoteOpening opening = new NoteOpening();
	private NoteTimbre heardAs = timbre;
	private final NoteBody openBody = new NoteBody();
	private final NoteBody shutBody = new NoteBody();
	private final NoteFlow flow = new NoteFlow();
	private final NoteSlam slam = new NoteSlam();
	private final NoteSystem openSystem = new NoteSystem(0x6C8E9CF5);
	private final NoteSystem shutSystem = new NoteSystem(0x3AD7B15B);
	private float flowShare = 1;
	private final NoteDense dense = new NoteDense();
	/** The last of them the audio thread took up. */
	private NotePrepared taken;
	private float[] angles = new float[0];

	private double phase;
	private int nextEvent;
	private float rpm;
	/** The speed the voice's pitch rises with: smoothed as {@link #rpm} is, but from {@link Params#voiceRpm}. */
	private float voiceRpm;
	private float load;
	private float combustion;
	private final NoteUndertone under = new NoteUndertone();
	/** The one-offs played in this note's own stream: backfires, spits and a stopped crank rocking to rest. */
	private final NoteBangs bangs = new NoteBangs();
	private final NoteExit exit = new NoteExit();
	private final NoteTipIn tipIn = new NoteTipIn();
	/** How much more each firing cracks at the height of a tip-in bark. */
	private static final float TIP_CRACK = 0.6f;
	private final NoteBed bed = new NoteBed();
	private float firingsASecond;
	private int random;
	/** The slow drift in how hard the cylinders pull, and how far it strays ({@link NoteWander}). */
	private final NoteWander wander;
	private float wanderDepth;

	/** Worn and broken parts, heard in time with the cycle but apart from the note's own sample ({@link #fault}). */
	private final NoteFaults faults;
	private volatile int[] wantedFaults = NO_FAULTS;
	private float faultSample;

	/** No faults to be heard: shared, since an empty array cannot be changed. */
	public static final int[] NO_FAULTS = new int[0];

	/** The engine's faults to be heard, each a {@code FaultBeat}, sorted; from the game thread. */
	public void setFaults(int[] beats) {
		wantedFaults = beats;
	}

	/** The faults' share of the sample {@link #next} last made, -1 to 1: mixed in at a level of their own. */
	public float fault() {
		return faultSample;
	}

	public EngineNoteSynth(int seed) {
		random = seed == 0 ? 0x2545F491 : seed;
		faults = new NoteFaults(seed);
		wander = new NoteWander(seed);
		for (int o = 0; o < MOST_OUTLETS; o++) {
			pipes[o] = new ExhaustPipe();
			blows[o] = new GrainBus();
			booms[o] = new NoteBoom();
		}
		tune(0.5f, Voice.PLAIN);
	}

	/** Tunes each outlet's pipe for the cylinders' size and the outlet's run; only when either changes. */
	private void tune(float size, Voice voice) {
		tunedSize = size;
		tunedVoice = voice;
		flow.sized(size);
		for (int o = 0; o < MOST_OUTLETS; o++) {
			pipes[o].tune(PIPE_HZ * NotePitch.pitch(size, voice.pipe(o)) * OUTLET_DETUNE[o]);
			booms[o].tune(NotePitch.boomNote(voice.pipe(o)) * OUTLET_DETUNE[o] * revved);
		}
	}

	/** Where the revs have the voice ({@link NoteRev}). */
	private float revved = 1;

	/** The fastest the shaft may turn, which the rise in pitch is measured against. */
	private volatile float topRpm = NoteRev.USUAL_TOP;

	/** Tells the note the fastest this world lets the shaft turn ({@link NoteRev}). */
	public void setTopRpm(float rpm) {
		topRpm = rpm;
	}

	/** Where an outlet's pipe rings now, in hertz. */
	double pipeNote(int outlet) {
		return pipes[outlet].note();
	}

	/** Moves everything that rings to where it does at these revs. */
	private void rev(float times) {
		if (times == revved)
			return;
		revved = times;
		for (int o = 0; o < MOST_OUTLETS; o++) {
			pipes[o].bend(times);
			booms[o].tune(NotePitch.boomNote(tunedVoice.pipe(o)) * OUTLET_DETUNE[o] * revved);
		}
		openBody.bend(times);
		shutBody.bend(times);
		openSystem.bend(times);
		shutSystem.bend(times);
	}

	/**
	 * About how long after a sample is rendered it is heard: it waits behind the three other chunks
	 * ({@link EngineNotePcm#CHUNK}) queued with the sound engine. The game thread aims the cycle this far ahead of the engine, so a firing is heard as the engine fires.
	 */
	public static final double OUTPUT_LATENCY = EngineNoteClock.LEAD;
	/** Per-sample share of a phase error closed: about a fifth of a second, so the correction is a glide and never a click. */
	private static final double LOCK_FOLLOW = 1 / (0.2 * SAMPLE_RATE);
	/** The most the cycle may be sped up or slowed by catching up, as a share of its own speed; it never runs backwards. */
	private static final double LOCK_SLEW = 0.35;
	/** An error this large is a different place in the cycle, not drift, and the cycle jumps there. */
	private static final double LOCK_SNAP = 180;

	private volatile double lockTarget = Double.NaN;
	private boolean locked;
	private double correction;

	/**
	 * Called by the game thread with where the engine's cycle will be, in degrees, at the moment the sound now being
	 * rendered is heard. The synthesizer keeps its own clock, which would otherwise wander against the engine's real
	 * crank (a speed it follows a tenth of a second late, the stream's own delay, a start at any angle) so firings were
	 * heard off from the flames and puffs that follow the cam. It closes the gap smoothly and snaps only on the first
	 * call or a large error.
	 */
	public void lockTo(double cycleDegrees) {
		if (Double.isFinite(cycleDegrees))
			lockTarget = ((cycleDegrees % CYCLE) + CYCLE) % CYCLE;
	}

	/** Where the cam was, and when: what the game thread saw, aimed ahead by the audio thread when it takes it up. */
	private record Sighting(double degrees, long atNanos) {
	}

	private volatile Sighting sighting;
	private final EngineNoteClock clock = new EngineNoteClock();
	private long rendered;
	/** Sightings in a row that put the cycle somewhere else altogether. */
	private int astray;
	/** The share of the way to what a sighting says, so one read late or between frames moves the cycle only part way. */
	private static final double TRUST = 0.5;

	/**
	 * Called by the game thread with where the engine's cam was, in cycle degrees, at {@code atNanos}. The audio thread
	 * works out how long after that the sample it is rendering is heard, and aims there at the engine's speed.
	 */
	public void sight(double cycleDegrees, long atNanos) {
		if (Double.isFinite(cycleDegrees))
			sighting = new Sighting(cycleDegrees, atNanos);
	}

	/** For a synthesizer put into a stream already going; on the audio thread, before its first sample. */
	void joinRunningStream() {
		clock.joinRunningStream();
	}

	/** The pitch the sound engine plays this voice at, and how far its sound is behind, in seconds ({@link NoteDoppler}). */
	private volatile float dopplerPitch = 1;
	private volatile double dopplerLag;

	/**
	 * Called by the game thread with the pitch its sound instance now plays at for a Doppler shift, and the lag that goes with
	 * it. Played faster, the firings are heard faster, so the cycle is aimed at where the cam was {@code lagSeconds} before
	 * the sample is heard, and the lock follows the shifted rate instead of pulling it back to the engine's. A voice never
	 * shifted keeps 1 and 0, and aims exactly as before.
	 */
	public void setDoppler(float pitch, double lagSeconds) {
		if (Float.isFinite(pitch) && pitch > 0 && Double.isFinite(lagSeconds)) {
			dopplerPitch = pitch;
			dopplerLag = lagSeconds;
		}
	}

	/** Takes up what the game thread last saw or asked for; on the audio thread, before each block of samples. */
	void applyLock(long nowNanos) {
		applyLock();
		float pitch = dopplerPitch;
		long heard = clock.heardAt(rendered, nowNanos, pitch);
		blockSample = rendered;
		blockHeard = heard;
		blockPitch = pitch;
		Sighting seen = sighting;
		// A stall winds the cycle down itself: the cam has already stopped, or is about to
		if (dying())
			return;
		// Until it has locked, the speed has not caught up from standstill, and aiming ahead with part of it lands short
		if (seen != null && !locked)
			rpm = prepared.params().rpm;
		if (seen == null || rpm < 1)
			return;
		sighting = null;
		double lag = dopplerLag;
		double target = lag == 0 ? seen.degrees + rpm * 6.0 * (heard - seen.atNanos) * 1e-9
			: seen.degrees + rpm * 6.0 * ((heard - seen.atNanos) * 1e-9 - lag);
		target = (target % CYCLE + CYCLE) % CYCLE;
		double error = ((target - phase) % CYCLE + CYCLE * 1.5) % CYCLE - CYCLE / 2;
		if (!locked)
			jump(target);
		else if (Math.abs(error) <= LOCK_SNAP) {
			astray = 0;
			correction = error * TRUST;
		} else if (++astray >= 2)
			// One wild reading is a hitch; two are a different place in the cycle
			jump(target);
	}

	/** The first sample of the block being rendered, and when it is heard. */
	private long blockSample;
	private long blockHeard;
	/** The pitch the block is played at: shifted, its samples go by faster or slower than their count. */
	private float blockPitch = 1;

	/** Says when a bang that went off with the sample just rendered is heard. */
	private void cueStarted() {
		NoteCue cue = bangs.takeStarted();
		if (cue != null)
			cue.heardAt(blockHeard + (long) ((rendered - blockSample) * 1e9 / SAMPLE_RATE / blockPitch));
	}

	/** Where in its 720 degree cycle the next sample is. */
	double cycleDegrees() {
		return phase;
	}

	private void jump(double target) {
		astray = 0;
		locked = true;
		phase = target;
		correction = 0;
		nextEvent = NoteFirings.firstAfter(angles, phase);
		nextJitter = drawJitter(nextEvent);
		faults.seek(phase);
	}

	/** Takes up a new aim from the game thread; on the audio thread, once per block of samples. */
	void applyLock() {
		double target = lockTarget;
		if (Double.isNaN(target))
			return;
		lockTarget = Double.NaN;
		double error = ((target - phase) % CYCLE + CYCLE * 1.5) % CYCLE - CYCLE / 2;
		if (!locked || Math.abs(error) > LOCK_SNAP)
			jump(target);
		else
			correction = error;
	}

	/** Called by the game thread; takes effect over the next tenth of a second. Ignored while a stall is being played out. */
	public void set(Params next) {
		if (dying())
			return;
		NotePrepared made = NotePrepared.of(NoteInput.clean(next), prepared);
		prepared = made;
		if (made.params().combustion() > 0 && made.params().rpm() > 1 && made.params().firingAngles().length > 0)
			lastTurning = made;
	}

	/** The catch or stall being played, if any. */
	private volatile EngineNoteGesture gesture;
	/** What was last asked for while the engine turned, which a stall winds down from. */
	private NotePrepared lastTurning;
	/** How much of the note burns while a stall winds down, whatever little the engine was burning as it stopped. */
	private static final float DYING_COMBUSTION = 0.85f;

	/**
	 * Plays a catch or a stall with the note's own firings, from the game thread.
	 * A stall winds down from the speed the note was last playing, so there is no jump where it begins.
	 *
	 * @return the speed a stall winds down from, 0 for a catch, or -1 for a stall of a note with nothing turning to wind
	 *         down
	 */
	float perform(EngineNoteGesture.Kind kind) {
		float from = 0;
		if (kind.dies()) {
			NotePrepared held = lastTurning;
			if (held == null)
				return -1;
			lastTurning = null;
			gesture = null;
			prepared = held;
			from = held.params().rpm();
		}
		gesture = new EngineNoteGesture(kind, from);
		return from;
	}

	/** Drops whatever catch or stall is playing, for an engine that has been turned again. */
	void endGesture() {
		gesture = null;
		bangs.dropRest();
	}

	/** Plays a backfire or a spit in this note, from the game thread: see {@link NoteBangs}. */
	NoteCue bang(NoteBangs.Kind kind, float strength, float pitch) {
		return bangs.ask(kind, strength, pitch);
	}

	/** Whether a stalled engine's crank is still rocking to rest. */
	boolean resting() {
		return bangs.resting();
	}

	/** Whether a stall is still winding down, and so the note has not finished. */
	boolean dying() {
		EngineNoteGesture current = gesture;
		return current != null && current.kind.dies();
	}

	private final NoteListening listening = new NoteListening();

	/**
	 * How far the listener is, 0 (beside it) to 1 (at the edge of hearing), from the game thread. Far off, the crack and the
	 * knock fade first and the note is heard duller: only the boom of the exhaust carries.
	 */
	public void setDistance(float share) {
		listening.wantedFar = NoteListening.share(share);
	}

	/** The outlet of the latest firing, and how muffled what every cylinder shares is now. */
	private int firingOutlet;
	private float firingMuffle;
	private static final float MUFFLE_SWITCH = (float) (1 - Math.exp(-1 / (0.002 * SAMPLE_RATE)));
	/**
	 * How much of the exhaust goes through a muffler, 0 to 1, from the game thread, for a voice that does not say outlet by
	 * outlet ({@link Voice#muffle}). A muffler works on the exhaust alone: it
	 * is heard quieter and duller, its crack and knock going first.
	 */
	public void setMuffling(float share) {
		listening.wantedMuffling = NoteListening.share(share);
	}

	/** Whether there is nothing left to hear: the engine is quiet and the pipe has stopped ringing. */
	public boolean isSilent() {
		for (int o = 0; o < MOST_OUTLETS; o++)
			if (!faults.idle() || !blows[o].idle() || o < outlets && !(pipes[o].isSilent() && booms[o].isSilent()))
				return false;
		return prepared.params().combustion <= 0 && combustion < 0.001f && raps.idle() && brakes.idle()
			&& openSystem.isSilent() && shutSystem.isSilent()
			&& under.isSilent() && flow.isStill() && bed.isSilent() && bangs.idle();
	}

	/** Fills {@code out[offset, offset + count)} with 16-bit samples. */
	public void render(short[] out, int offset, int count) {
		applyLock(System.nanoTime());
		for (int i = 0; i < count; i++)
			out[offset + i] = (short) Math.round(Math.clamp(next() + faultSample, -1f, 1f) * 30000);
	}

	/** One sample, -1 to 1. */
	public float next() {
		rendered++;
		EngineNoteGesture playing = gesture;
		if (playing != null) {
			playing.advance();
			if (playing.over()) {
				if (playing.kind.dies()) {
					// The crank has stopped: quiet at once, and not back up to speed before the game thread next says so
					prepared = NotePrepared.of(Params.SILENT, null);
					rpm = voiceRpm = combustion = 0;
					locked = false;
					correction = 0;
					bangs.rest(playing.kind.slam, playing.kind.sigh);
				}
				if (gesture == playing)
					gesture = null;
				playing = null;
			}
		}
		NotePrepared state = prepared;
		Params p = state.params();
		rpm += (p.rpm - rpm) * FOLLOW;
		voiceRpm += (p.voiceRpm - voiceRpm) * FOLLOW;
		load += (p.load - load) * FOLLOW;
		combustion += (p.combustion - combustion) * FOLLOW;
		if (playing != null && playing.kind.dies()) {
			rpm = voiceRpm = playing.rpm();
			combustion = DYING_COMBUSTION;
		}
		if (state != taken) {
			taken = state;
			outletOf = p.voice.outlet();
			outlets = state.outlets();
			if (p.firingAngles.length > 0)
				timbre = state.timbre();
			closestFirings = state.closest();
			// Each sync brings a new array, mostly with the same firings in it: finding the place again would skip one still waiting
			if (!java.util.Arrays.equals(p.firingAngles, angles)) {
				angles = p.firingAngles;
				nextEvent = NoteFirings.firstAfter(angles, phase);
				nextJitter = drawJitter(nextEvent);
			}
			if (p.size != tunedSize || !p.voice.tunedLike(tunedVoice))
				tune(p.size, p.voice);
		}

		faults.take(wantedFaults, phase);
		double advance = rpm * 6.0 / SAMPLE_RATE;
		// Clamped by hand: Math.clamp goes the long way round when both bounds are zero, as they are while nothing turns
		double trim = Math.min(LOCK_SLEW * advance, Math.max(correction * LOCK_FOLLOW, -LOCK_SLEW * advance));
		correction -= trim;
		phase += advance + trim;
		fireDue(p);
		if (rpm > 1)
			faults.strikeDue(phase, combustion, load);
		if (phase >= CYCLE) {
			phase %= CYCLE;
			bed.turned();
			nextEvent = 0;
			nextJitter = drawJitter(0);
			fireDue(p);
			faults.turned();
			if (rpm > 1)
				faults.strikeDue(phase, combustion, load);
		}
		faultSample = faults.next();

		float piped = 0;
		float pipedShut = 0;
		double boomed = 0;
		double boomedShut = 0;
		boolean breathing = !flow.isStill();
		if (breathing)
			flow.advance();
		// Uneven banks keep their rush: it is much of what keeps a revving crossplane V8 from being mostly bass
		float breath = timbre.flow() * flowShare * (timbre.burbles() ? 1 : dense.flow());
		boolean braking = !brakes.idle();
		if (braking)
			brakes.advance();
		// Each outlet's grains and rush of gas go through its own pipe
		for (int o = 0; o < outlets; o++) {
			float boom = booms[o].isStill() ? 0 : booms[o].next();
			float into = blows[o].take();
			if (breathing)
				into += flow.next(o) * breath;
			if (braking)
				into += brakes.into(o);
			float mouth = pipes[o].next(into) * OUTLET_WEIGHT[o];
			double under55 = boom * BOOM_WEIGHT * boomShare * OUTLET_WEIGHT[o];
			piped += mouth * (1 - listening.muffled[o]);
			pipedShut += mouth * listening.muffled[o];
			boomed += under55 * (1 - listening.muffled[o]);
			boomedShut += under55 * listening.muffled[o];
		}
		// The boom is under the resonances, not through them: they would take it away
		double body = openBody.next(openSystem.next(piped, heardAs), heardAs) + boomed;
		double behind = listening.most > 0.001f
			? shutBody.next(shutSystem.next(pipedShut, heardAs), heardAs) + boomedShut
			: pipedShut + boomedShut;

		if ((slowTick++ & (SLOW_EVERY - 1)) == 0)
			refreshSlow();
		float shared = under.next(noise(), phase, rpm, combustion, pileUp * heardAs.thump() * slam.thump(1 - firingMuffle),
			toneShare * (1 - heardAs.thin()));

		// Far off or behind casing, the sharp parts go first
		float sharp = highShare;
		// What every cylinder shares is muffled as the outlet of the latest firing is, so a muffled bank is heard as muffled
		// firings between open ones
		firingMuffle += MUFFLE_SWITCH * (listening.muffled[firingOutlet] - firingMuffle);
		float rapped = raps.open();
		float rappedShut = raps.shut();
		if (braking) {
			rapped += brakes.open();
			rappedShut += brakes.shut();
		}
		float open = (float) (body + shared * (1 - firingMuffle) + rapped * sharp) * scale * 2;
		float shut = (float) (behind + shared * firingMuffle + rappedShut * sharp) * scale * 2;
		// Only a fast engine is levelled, so the lope of a slow one is left alone, a stopping engine is not turned up, and a
		// note of a pipe the firing rate happens to hit is turned down
		// Before the levelling, which brings the whole back up where much of it was one tone
		open = dense.tame(open, phase * angles.length / CYCLE);
		open = slam.next(open, 1 - firingMuffle);
		float out = exit.next(open, shut, toneShare * Math.min(1f, combustion * 2), listening.most > 0.001f, dense.lift(),
			tipIn.next(load, NoteThrottle.gain(load, combustion)));
		if (!Float.isFinite(out)) {
			reset();
			return 0;
		}
		out += bed.next(out, state.strokes(), phase, rpm, combustion, firingsASecond,
			Math.max(listening.most, 1 - highShare), pipes[0].note()) * slam.between(1 - listening.most);
		if (bangs.idle())
			return EngineRoomMix.limit(out);
		out = EngineRoomMix.limit(out + bangs.next());
		cueStarted();
		return out;
	}

	/**
	 * How the note's mix depends on the firing rate. The rate follows the speed over about a tenth of a second, so these
	 * (two square roots, a power and divisions) are worked out once every {@link #SLOW_EVERY} samples, about 0.7 ms, instead
	 * of for every sample.
	 */
	static final int SLOW_EVERY = 16;
	/** Firings a second under which the thump and the boom ring longer, in proportion to the gap, and the most. */
	private static final float RINGS_ON_BELOW = 8;
	private static final float MOST_STRETCH = 1.6f;
	private int slowTick;
	private float pileUp = 1;
	private float crackShare = 1;
	private float toneShare;
	private float scale = LEVEL;
	private float boomShare;

	private void refreshSlow() {
		rev(NoteRev.of(voiceRpm, topRpm));
		float eventsPerSecond = angles.length * rpm / 120f;
		firingsASecond = eventsPerSecond;
		float stretch = Math.clamp(RINGS_ON_BELOW / (eventsPerSecond + 0.01f), 1f, MOST_STRETCH);
		under.ring(stretch);
		for (NoteBoom boom : booms)
			boom.ring(stretch);
		float pile = eventsPerSecond / THUMPS_BEFORE_PILE_UP;
		pileUp = 1 / (float) Math.sqrt(1 + pile * pile);
		float fade = eventsPerSecond / CRACK_FADE_AT;
		crackShare = 1 / (1 + fade * fade);
		heardAs = opening.at(timbre, eventsPerSecond);
		dense.follow(eventsPerSecond, load);
		slam.pace(eventsPerSecond);
		under.hold(slam.held(1 - listening.most));
		openBody.flatten(dense.share());
		shutBody.flatten(dense.share());
		openSystem.hush(dense.hush());
		shutSystem.hush(dense.hush());
		openSystem.pace(eventsPerSecond);
		shutSystem.pace(eventsPerSecond);
		float rate = eventsPerSecond * eventsPerSecond;
		toneShare = rate / (rate + TONE_FROM * TONE_FROM);
		scale = LEVEL / (float) Math.pow(1 + 0.03f * eventsPerSecond, 0.7);
		flowShare = Math.min(1f, BARE_BREATH + eventsPerSecond / BREATHS_COVERED_AT)
			/ (float) Math.sqrt(1 + eventsPerSecond / BREATHS_BEFORE_PILE_UP);
		// The boom is there to carry from one firing to the next. Where they come close enough to carry themselves it goes,
		// steeply, or it would ring on what differs between them and blur the engine's rhythm
		float crowd = eventsPerSecond / BOOMS_BEFORE_PILE_UP;
		boomShare = taken == null ? 0 : taken.depth() * (1 - heardAs.thin()) / (1 + crowd * crowd * crowd * crowd);
		float knocks = eventsPerSecond / KNOCK_FADE_AT;
		knockShare = Math.max(KNOCK_FLOOR, 1 / (1 + knocks * knocks));
		// No two firings alike: a little apart in time and strength, more at idle, on a rough engine and with crude parts
		Params p = prepared.params();
		raps.ignition(p.voice().ignition() == Ignition.COMPRESSION);
		// Idle is below half load; a working engine fires as evenly as its parts allow
		float idle = Math.max(0f, 1 - 2 * load);
		float crude = 1 - p.voice().precision();
		// Capped in time as well as in degrees: a slow engine's few degrees are long enough to be heard as bad timing
		float mostLate = rpm * 6 * MOST_LATE;
		float scatter = rpm * 6 * SCATTER * dense.steady();
		jitterDegrees = Math.min(Math.min(0.3f * closestFirings, mostLate),
			scatter + 1.5f * idle + 8 * p.roughness() + 2 * crude);
		strengthSpread = Math.min(0.6f, 0.2f + 0.15f * idle + 0.35f * p.roughness() + 0.1f * crude) * dense.steady();
		// A cold, idling or rough engine wanders most; a smooth one under load still never sits quite still
		wanderDepth = (WANDER + WANDER_IDLE * idle + WANDER_ROUGH * p.roughness() + WANDER_CRUDE * crude)
			* (1 - DENSE_STILLS * (1 - dense.steady()));
		listening.follow(p.voice().muffle(), p.voice().choke(), outlets);
		brakes.follow(p.voice().choke(), listening.lined, outlets, p.combustion() > 0 && p.rpm() > 1);
		exit.barks(NoteStraight.bark(listening.asked, outlets, p.voice()), dense.share());
		for (int o = 0; o < MOST_OUTLETS; o++)
			pipes[o].muffle(listening.muffled[o]);
		float clad = p.voice().enclosure();
		highShare = (1 - 0.8f * listening.far) * (1 - 0.7f * clad);
		exit.dulledBy(clad, listening.far);
		bangs.dulledBy(clad, listening.far);
	}

	/** Firings a second at which the rushes of gas have begun to run together, and each is turned down. */
	private static final float BREATHS_BEFORE_PILE_UP = 60;
	/** How much of a rush is heard with firings far apart, where it is bare, and about how often covers it. */
	private static final float BARE_BREATH = 0.4f;
	private static final float BREATHS_COVERED_AT = 80;

	/** How far a firing's strength drifts from the last few: always, more at idle, on a rough engine and with crude parts. */
	private static final float WANDER = 0.32f;
	private static final float WANDER_IDLE = 0.1f;
	private static final float WANDER_ROUGH = 0.15f;
	private static final float WANDER_CRUDE = 0.05f;
	/** Dense engines lose this share of what steadies their scatter from the drift: it is smooth, not the roughness they lose. */
	private static final float DENSE_STILLS = 0.8f;

	/** How far apart in time, in seconds, even a smooth engine's firings fall from where the cam puts them. */
	private static final float SCATTER = 0.0007f;

	/** The latest a firing's variation may make it, in seconds: too little to be heard against the flash it belongs to. */
	static final float MOST_LATE = 0.006f;

	private float knockShare = 1;
	/** How much of the crack and knock is heard, 0 to 1. */
	private float highShare = 1;

	/** Firings a second at which the knock has faded to half, and the share of it a fast diesel keeps. */
	private static final float KNOCK_FADE_AT = 40;
	private static final float KNOCK_FLOOR = 0.15f;

	/** Back to a quiet, stopped engine, if the arithmetic ever goes wrong. */
	private void reset() {
		for (int o = 0; o < MOST_OUTLETS; o++) {
			pipes[o].clear();
			blows[o].clear();
			booms[o].clear();
		}
		raps.clear();
		brakes.clear();
		faults.clear();
		faultSample = 0;
		nextJitter = 0;
		exit.clear();
		tipIn.clear();
		dense.clear();
		slam.clear();
		firingMuffle = 0;
		firingOutlet = 0;
		phase = 0;
		nextEvent = 0;
		gesture = null;
		locked = false;
		correction = 0;
		rpm = voiceRpm = load = combustion = 0;
		under.clear();
		bed.clear();
		flow.clear();
		openBody.clear();
		openSystem.clear();
		shutSystem.clear();
		shutBody.clear();
		bangs.clear();
	}

	/** Strikes every firing whose crank angle the cycle has now reached. */
	private void fireDue(Params p) {
		while (nextEvent < angles.length && angles[nextEvent] + nextJitter <= phase) {
			fire(nextEvent, p);
			nextEvent++;
			nextJitter = drawJitter(nextEvent);
		}
	}

	/** How late the firing at {@code index} lands, in degrees: never so late it passes the next one or the end of the cycle. */
	private double drawJitter(int index) {
		if (index >= angles.length || jitterDegrees <= 0)
			return 0;
		double room = Math.max(0, CYCLE - 0.01 - angles[index]);
		double random = Math.min(jitterDegrees, room) * (noise() + 1) * 0.5;
		return Math.min(random + dense.late(index, closestFirings), room);
	}

	private void fire(int index, Params p) {
		firingOutlet = index < outletOf.length ? outletOf[index] : 0;
		bangs.fired(pipes[firingOutlet].note(), listening.muffled[firingOutlet]);
		// Up to strengthSpread weaker than the cylinder's best, a fifth on a smooth engine at load
		float strength = NoteFirings.cylinderGain(index) * (1 + 0.15f - strengthSpread * 0.5f * (noise() + 1));
		float[] lope = taken.lope();
		if (index < lope.length)
			strength *= lope[index];
		strength *= dense.strength(index);
		float depth = taken.depth();
		float brake = p.voice().brake();
		if (brake > 0) {
			// The squeezed charge leaves at the top of its stroke, whatever is burning
			strikeBlow(firingOutlet, true, p.size, 1, strength * brake * RELEASE_BODY);
			brakes.release(firingOutlet, strength * brake, p.size, listening.muffled[firingOutlet], firingsASecond);
		}
		brakes.pushed(firingOutlet, strength);
		// The brake is a valve, not a cylinder: only what burns drifts
		strength *= wander.next(firingsASecond, wanderDepth);
		boolean lit = (noise() + 1) * 0.5f < p.firingShare;
		EngineNoteGesture playing = gesture;
		if (playing != null) {
			float share = playing.strength();
			if (share == EngineNoteGesture.MISS)
				lit = false;
			else
				strength *= share;
		}
		float burn = combustion * (lit ? 1f : 0.18f);
		if (burn <= 0)
			return;
		under.pressure(strength * burn);
		boolean compression = p.voice().ignition() == Ignition.COMPRESSION;
		strikeBlow(firingOutlet, compression, p.size, lit ? p.load() : 0, strength * burn * BODY_WEIGHT);
		// A hard-worked cylinder empties with more of a rush than an idling one
		flow.breathe(firingOutlet, strength * burn * BODY_WEIGHT * (lit ? 0.3f + 0.8f * Math.min(1f, p.load()) : 0.3f));
		if (depth > 0)
			booms[firingOutlet].strike(strength * burn);
		if (lit && compression) {
			// A diesel knocks hardest at idle and light load, where the charge lights all at once
			// A braked cylinder has no fuel to knock
			float knock = strength * burn * (0.6f + 0.6f * (1 - Math.min(1f, p.load()))) * (1 - brake);
			knockTake = NoteFirings.nextTake(knockTake, unitNoise());
			raps.strike(grains.knock(knockTake), knock * knockShare * KNOCK_WEIGHT, listening.muffled[firingOutlet]);
		}
		if (lit) {
			slam.strike(strength * burn);
			// A bigger cylinder thumps lower, and each has its own pitch within that
			// A long run takes it lower, a stub higher
			float run = (float) Math.sqrt(NotePitch.pipeTone(p.voice().pipe(firingOutlet)));
			under.thump((0.92f + 0.16f * (NoteFirings.cylinderGain(index) - 0.88f) / 0.24f) * (1.22f - 0.44f * p.size) * run
				* revved);
			// A small, hot cylinder cracks harder than a big, cool one, and the grains by size crack higher
			float crack = strength * (CRACK_FLOOR + (1 - CRACK_FLOOR) * p.sharpness) * (0.4f + 0.7f * Math.min(1f, p.load)) * (1 + TIP_CRACK * tipIn.bark()) * burn;
			crackTake = NoteFirings.nextTake(crackTake, unitNoise());
			raps.strike(grains.crack(NoteFirings.sizeSet(p.size), crackTake), crack * crackShare * CRACK_WEIGHT * (1 - DEEP_SOFTER * depth),
				listening.muffled[firingOutlet]);
		}
	}

	/** The body of a firing into its outlet's pipe: the same take of the two loads either side, so load moves it smoothly. */
	private void strikeBlow(int outlet, boolean compression, float size, float load, float gain) {
		int take = blowTake[outlet] = NoteFirings.nextTake(blowTake[outlet], unitNoise());
		if (dense.oneTake())
			take = 0;
		float place = Math.min(1f, load) * (EngineGrains.LOADS - 1);
		int under = Math.min((int) place, EngineGrains.LOADS - 2);
		float over = place - under;
		blows[outlet].strike(grains.body(compression, NoteFirings.sizeSet(size), under, take), gain * (1 - over));
		blows[outlet].strike(grains.body(compression, NoteFirings.sizeSet(size), under + 1, take), gain * over);
	}

	private float unitNoise() {
		return Math.clamp((noise() + 1) * 0.5f, 0f, 1f);
	}

	/** White noise, -1 to 1. */
	private float noise() {
		random ^= random << 13;
		random ^= random >>> 17;
		random ^= random << 5;
		return random / (float) Integer.MAX_VALUE;
	}
}
