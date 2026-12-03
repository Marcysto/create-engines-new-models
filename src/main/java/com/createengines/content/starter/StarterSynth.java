package com.createengines.content.starter;

/**
 * A starter motor turning an engine over, made sample by sample so its rhythm is the engine's own: the crank's angle
 * moves on every sample, and each cylinder's compression stroke drags the motor down as its piston climbs and lets it go
 * past the top. That drag is what a car starter sounds like ("rur-rur-rur"): the motor's whine sags in pitch and
 * strains louder and buzzier into every stroke, a low grunt comes through the block with each one, the pinion's grit
 * grinds hardest at the top, and the squeezed charge chuffs back past it. A diesel's strokes drag deeper and slower.
 * <p>
 * The rhythm has to be heard on any speaker at the slow speeds a starter turns in game (48 RPM on batteries), where the
 * whine's fundamental and the grunt are too low for most of them: so the buzz and the chuff carry each stroke in the
 * middle of the range, and the motor running free between strokes is kept low.
 * <p>
 * The game sets what it is cranking ({@link #set}) once a tick; everything is followed smoothly between, so a speed
 * reported in steps is heard as a glide and nothing clicks. Pure Java so it can be tested and rendered to a file.
 */
public final class StarterSynth {

	/** The note's rate (EngineNoteSynth.SAMPLE_RATE, held equal by the test), written out so this stands alone. */
	public static final int SAMPLE_RATE = 32000;

	private static final float DT = 1f / SAMPLE_RATE;
	private static final float TWO_PI = (float) (Math.PI * 2);
	/** How fast the speed and loudness follow what the game sets, as a time constant in seconds. */
	private static final float FOLLOW = 0.08f;
	/** How fast the motor spins up when it takes hold, and winds down when it lets go. */
	private static final float SPIN_UP = 0.12f;
	private static final float SPIN_DOWN = 0.35f;
	/** The motor's whine per crank rpm (it is geared down a long way to the ring gear), and its bounds. */
	private static final float HZ_PER_RPM = 1.1f;
	private static final float LOWEST_HZ = 55;
	private static final float HIGHEST_HZ = 420;
	/** Where through its stroke a piston's drag is greatest and the squeezed charge starts to push back. */
	private static final float TOP = 0.8f;
	/** The chuff of the charge pushing back past the top: its pitch for a spark engine and a diesel, and longest ring. */
	private static final float CHUFF_HZ = 560;
	private static final float DIESEL_CHUFF_HZ = 400;
	private static final float CHUFF_SECONDS = 0.075f;

	// What the game wants, set from the client thread
	private volatile float wantedRpm;
	private volatile int wantedCylinders = 4;
	private volatile boolean wantedDiesel;
	private volatile boolean wantedMeshed;
	private volatile float wantedLevel;

	// Followed on the sound thread
	private float rpm;
	private float level;
	/** The motor's own speed, 0 stopped to 1 at its free speed for the crank rpm asked. */
	private float spin;
	/** How much the engine is on the pinion: 1 while meshed, easing to 0 as it lets go. */
	private float mesh;
	private float sag;
	private int cylinders = 4;
	/** Compression strokes through so far, as a whole number and a fraction: a whole number is a piston at the top. */
	private double stroke;
	private float motorPhase;
	private float gearPhase;
	private int noise;
	private float growlA, growlB, gritLow, gruntPhase, dcIn, dcOut;
	/** The chuff: how loud it still is, and the resonator it rings through. */
	private float chuff, chuffLow, chuffBand;

	public StarterSynth(int seed) {
		noise = seed == 0 ? 0x2F6E2B1 : seed;
	}

	/**
	 * What it is cranking now.
	 *
	 * @param crankRpm  how fast the starter turns the crank
	 * @param cylinders the engine's cylinders, each compressing once every two turns
	 * @param diesel    lit by compression, so its strokes drag harder
	 * @param meshed    the pinion is in the ring gear and the engine is on the motor
	 * @param level     0 silent to 1 full, followed smoothly
	 */
	public void set(float crankRpm, int cylinders, boolean diesel, boolean meshed, float level) {
		wantedRpm = Float.isFinite(crankRpm) ? Math.max(0, Math.min(600, Math.abs(crankRpm))) : 0;
		wantedCylinders = Math.max(1, Math.min(32, cylinders));
		wantedDiesel = diesel;
		wantedMeshed = meshed;
		wantedLevel = Float.isFinite(level) ? Math.max(0, Math.min(1, level)) : 0;
	}

	/** Whether it has wound down to nothing and been asked for nothing more. */
	public boolean isSilent() {
		return spin <= 0.001f && level <= 0.001f && wantedLevel <= 0 && !wantedMeshed;
	}

	/** How many compression strokes it has played, for tests. */
	double strokes() {
		return stroke;
	}

	public void render(short[] out, int offset, int count) {
		float follow = DT / FOLLOW;
		boolean meshed = wantedMeshed;
		float targetRpm = wantedRpm;
		float targetLevel = wantedLevel;
		float depth = wantedDiesel ? 0.42f : 0.28f;
		// The resonator the chuff rings through (a state-variable filter), and how fast it dies away: shorter on a fast
		// crank so one stroke's chuff is gone before the next
		float chuffTune = 2 * (float) Math.sin(Math.PI * (wantedDiesel ? DIESEL_CHUFF_HZ : CHUFF_HZ) / SAMPLE_RATE);
		float strokeSeconds = 120f / Math.max(1, rpm * cylinders);
		float chuffFade = (float) Math.exp(-DT / Math.min(CHUFF_SECONDS, 0.3f * strokeSeconds));
		for (int i = 0; i < count; i++) {
			rpm += (targetRpm - rpm) * follow;
			level += (targetLevel - level) * follow;
			spin += ((meshed ? 1 : 0) - spin) * DT / (meshed ? SPIN_UP : SPIN_DOWN);
			mesh += ((meshed ? 1 : 0) - mesh) * DT / (meshed ? 0.03f : 0.06f);
			sag += (depth - sag) * follow;

			// The crank's strokes; the cylinder count only changes at the top of one, so the rhythm never jumps
			int wanted = wantedCylinders;
			float s = (float) (stroke - Math.floor(stroke));
			float load = load(s) * mesh;
			// The motor, and the crank geared to it, slow into each stroke and pick up past the top, so the strokes
			// themselves come unevenly, as a real engine's do on the starter
			float speed = spin * (1 - sag * load);
			double before = stroke;
			// Made up for the time it spends slowed, so the crank still turns at the speed asked on average
			stroke += rpm / 60f * cylinders / 2f * mesh * speed * pace(sag) * DT;
			if (wanted != cylinders && (long) stroke != (long) before)
				cylinders = wanted;
			// Past the top the squeezed charge pushes back: a chuff of air, the one part of a stroke that is heard on any
			// speaker at any speed
			float after = (float) (stroke - Math.floor(stroke));
			if (s < TOP && (after >= TOP || (long) stroke != (long) before) && mesh > 0.5f)
				chuff = 0.9f + 0.1f * nextNoise();
			float hz = Math.max(LOWEST_HZ, Math.min(HIGHEST_HZ, LOWEST_HZ + rpm * HZ_PER_RPM)) * speed;
			motorPhase = wrap(motorPhase + hz * DT);
			gearPhase = wrap(gearPhase + hz * 2.6f * DT);
			float p = motorPhase * TWO_PI;
			float whine = (float) (Math.sin(p) + 0.55 * Math.sin(2 * p + 0.5) + 0.32 * Math.sin(3 * p + 1.1)
				+ 0.18 * Math.sin(4 * p + 2.0) + 0.1 * Math.sin(5 * p + 0.3));
			// Labouring, the motor draws more current and its whine goes hard and buzzy: upper harmonics that come and go
			// with each stroke, in the range a speaker carries even when the fundamental is lost
			float rasp = (float) (Math.sin(6 * p + 0.7) + 0.7 * Math.sin(8 * p + 1.9) + 0.45 * Math.sin(11 * p + 0.2));
			float gear = (float) Math.sin(gearPhase * TWO_PI);

			// The strain: low noise through the block, swelling with the load
			float n = nextNoise();
			growlA += (n - growlA) * 0.05f;
			growlB += (growlA - growlB) * 0.05f;
			// A grunt at each top: a low tone pulled by the load, felt more than heard on a small engine
			gruntPhase = wrap(gruntPhase + (38 + 30 * load) * DT);
			float grunt = (float) Math.sin(gruntPhase * TWO_PI) * load * load;
			// The pinion's grit, hardest at the top of the stroke
			float bright = nextNoise();
			gritLow += (bright - gritLow) * 0.35f;
			float grit = (bright - gritLow) * (0.15f + 0.85f * load) * mesh;
			// The chuff rings a resonator with noise
			chuffLow += chuffTune * chuffBand;
			chuffBand += chuffTune * (nextNoise() * chuff - chuffLow - 0.35f * chuffBand);
			chuff *= chuffFade;

			// Everything strains into the top of the stroke and eases off past it: that swing is the rhythm
			float strain = 0.3f + 0.7f * load * load;
			// The free-running motor is kept low between strokes, so the strokes are what is heard, not a steady whir
			float body = 0.45f * whine * (0.12f + 0.95f * load) + 0.22f * rasp * load + 0.05f * gear * (0.25f + 0.75f * load)
				+ 1.1f * growlB * strain + 0.4f * grunt + 0.16f * grit + 0.32f * chuffBand;
			float x = (float) Math.tanh(1.1f * body * spin) * level * 0.95f;
			// Block any offset the clip leaves behind
			dcOut = x - dcIn + 0.995f * dcOut;
			dcIn = x;
			out[offset + i] = (short) Math.round(Math.max(-1, Math.min(1, dcOut)) * 32767);
		}
	}

	/** For each sag in hundredths: how much faster the free part must run to keep the average pace. */
	private static final float[] PACE = new float[61];

	static {
		for (int i = 0; i < PACE.length; i++) {
			double sag = i / 100.0, time = 0;
			int steps = 400;
			for (int k = 0; k < steps; k++)
				time += 1 / (1 - sag * load((k + 0.5f) / steps));
			PACE[i] = (float) (time / steps);
		}
	}

	private static float pace(float sag) {
		float at = Math.max(0, Math.min(PACE.length - 1.001f, sag * 100));
		int i = (int) at;
		return PACE[i] + (PACE[i + 1] - PACE[i]) * (at - i);
	}

	/**
	 * The drag of a climbing piston at a point through its stroke: little at first, then building hard near the top as
	 * the charge is squeezed, and let go quickly past it. Peaked rather than an even ramp, so a slowly cranked engine is
	 * heard as a heave on each stroke with the motor running free between, not as a slow swell.
	 */
	static float load(float s) {
		if (s < TOP) {
			float rise = smooth(s / TOP);
			return rise * rise * rise;
		}
		return 1 - smooth((s - TOP) / (1 - TOP));
	}

	private static float smooth(float x) {
		x = Math.max(0, Math.min(1, x));
		return x * x * (3 - 2 * x);
	}

	private static float wrap(float phase) {
		return phase >= 1 ? phase - (int) phase : phase;
	}

	/** White noise, -1 to 1. */
	private float nextNoise() {
		noise ^= noise << 13;
		noise ^= noise >>> 17;
		noise ^= noise << 5;
		return noise * (1f / Integer.MAX_VALUE);
	}
}
