package com.createengines.content.starter;

/**
 * A starter motor turning an engine over, made sample by sample so its rhythm is the engine's own: the crank's angle
 * moves on every sample, and each cylinder's compression stroke drags the motor down as its piston climbs and lets it go
 * past the top. That drag is what a car starter sounds like ("rur-rur-rur").
 * <p>
 * Its movement is that of recorded starters (2026-12-25, docs/DESIGN.md): the pinion's teeth striking the ring gear some
 * hundreds of times a second and ringing the bell housing ({@link StarterHousing}), each stroke swelling the whole sound at
 * once for about half its length, and never silence between. The gear comes in high as the free motor meets the engine and
 * is pulled down to its pace. Let go, it stops at once, and an engine that did not catch rocks to and fro on its
 * compression, a few clacks further and further down. Its tone is softer than theirs, which grated in game: the teeth are
 * rounded and nearly even, and how much of them is heard over the motor is the starter's own ({@link StarterVoice}).
 * <p>
 * The game sets what it is cranking ({@link #set}) once a tick; everything is followed smoothly between, so a speed
 * reported in steps is heard as a glide and nothing clicks. Pure Java so it can be tested and rendered to a file.
 */
public final class StarterSynth {

	/** The note's rate (EngineNoteSynth.SAMPLE_RATE, held equal by the test), written out so this stands alone. */
	public static final int SAMPLE_RATE = 32000;

	private static final float DT = 1f / SAMPLE_RATE;
	private static final float TWO_PI = (float) (Math.PI * 2);
	/** How fast the speed and the loudness follow what the game sets, as time constants in seconds. */
	private static final float FOLLOW = 0.08f;
	private static final float LEVEL_FOLLOW = 0.03f;
	/** How fast the motor takes hold, and winds down when it lets go. */
	private static final float SPIN_UP = 0.03f;
	private static final float SPIN_DOWN = 0.3f;
	/** How far above its pace the free motor meets the gear, and how fast the engine pulls it down. */
	private static final float RUSH = 0.35f;
	private static final float RUSH_SECONDS = 0.09f;
	/**
	 * Teeth struck a second: 550 at a car's 250 rpm, as recorded. A starter turns far slower than that in game, where a
	 * true count would be a rattle under 110, so it falls more slowly than the crank does.
	 */
	private static final float TEETH_AT_REST = 270;
	private static final float TEETH_PER_RPM = 1.12f;
	private static final float MOST_TEETH = 800;
	/** Teeth on the pinion: each strikes with a weight of its own, so its turn is heard as a growl under the note. */
	private static final int PINION = 9;
	private static final int MOST_CYLINDERS = 32;
	/** Where through its stroke a piston passes the top and lets the motor go. */
	private static final float TOP = 0.62f;
	/** When the crank rocks after letting go, in seconds, and how hard each time. */
	private static final float[] ROCK_AT = { 0.12f, 0.27f, 0.43f, 0.57f };
	private static final float[] ROCK_LEVEL = { 0.55f, 0.24f, 0.17f, 0.08f };
	/** How far a tooth's blow is rounded off, twice over: a bare spike is a click, and hundreds a second are a rattle. */
	private static final float BLOW = 0.14f;
	private static final float ROCK_FADE = (float) Math.exp(-DT / 0.012);
	/** Below this a filter's memory is nothing, and slow to reckon with. */
	private static final float SILENT = 1e-12f;

	// What the game wants, set from the client thread
	private volatile float wantedRpm;
	private volatile int wantedCylinders = 4;
	private volatile boolean wantedDiesel;
	private volatile boolean wantedMeshed;
	private volatile float wantedLevel;
	private volatile boolean caught;

	// Followed on the sound thread
	private float rpm;
	private float level;
	/** The motor's own speed, 0 stopped to 1 at its free speed for the crank rpm asked. */
	private float spin;
	/** How much the engine is on the pinion: 1 while meshed, easing to 0 as it lets go. */
	private float mesh;
	private float rush;
	private float sag;
	private int cylinders = 4;
	/** Compression strokes through so far, as a whole number and a fraction. */
	private double stroke;
	/** How hard the stroke under way pulls: its cylinder's own, and never quite the same twice. */
	private float pull = 1;
	private float toothPhase;
	/** How far off the next tooth is, 1 for the usual: a pinion is never cut or worn quite evenly. */
	private float gap = 1;
	private int tooth;
	private float strike;
	private float motorPhase, gruntPhase;
	private int noise;
	private float blow, blowSoft;
	private float hissLow, hissDull, dcIn, dcOut;
	private final StarterVoice voice;
	private final StarterHousing housing;
	private final float[] toothWeight = new float[PINION];
	private final float[] cylinderWeight = new float[MOST_CYLINDERS];
	/** Samples since it let go, and how many of the rocks since have been heard; past the last when there are none to come. */
	private int sinceLetGo;
	private int rocked = ROCK_AT.length;
	private float rock;
	private boolean wasMeshed;

	StarterSynth(int seed, StarterVoice voice) {
		this.voice = voice;
		noise = seed == 0 ? 0x2F6E2B1 : seed;
		// A few steps, as a small seed's first numbers are small ones
		for (int i = 0; i < 8; i++)
			nextNoise();
		for (int i = 0; i < PINION; i++)
			toothWeight[i] = 1 + 0.1f * nextNoise();
		for (int i = 0; i < MOST_CYLINDERS; i++)
			cylinderWeight[i] = 1 + 0.12f * nextNoise();
		// No two starters are bolted to quite the same housing
		housing = new StarterHousing(SAMPLE_RATE, 1 + 0.06f * nextNoise(), voice.housing);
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
		wantedCylinders = Math.max(1, Math.min(MOST_CYLINDERS, cylinders));
		wantedDiesel = diesel;
		wantedMeshed = meshed;
		wantedLevel = Float.isFinite(level) ? Math.max(0, Math.min(1, level)) : 0;
	}

	/** Whether the engine is running by itself: one that is does not rock on its compression when the starter lets go. */
	public void setCaught(boolean caught) {
		this.caught = caught;
	}

	/** How many compression strokes it has played, for tests. */
	double strokes() {
		return stroke;
	}

	public void render(short[] out, int offset, int count) {
		float follow = DT / FOLLOW;
		float levelFollow = DT / LEVEL_FOLLOW;
		boolean meshed = wantedMeshed;
		float targetRpm = wantedRpm;
		float targetLevel = wantedLevel;
		boolean diesel = wantedDiesel;
		float depth = diesel ? 0.3f : 0.2f;
		if (meshed != wasMeshed)
			turnOver(meshed);
		housing.tune(diesel);
		float rushFade = (float) Math.exp(-DT / RUSH_SECONDS);
		float strikeFade = (float) Math.exp(-DT / 0.0006);
		// Slow strokes are heard apart, and heave; fast ones run together
		float strokesPerSecond = rpm * cylinders / 120;
		float rest = 0.11f + 0.09f * Math.min(1, strokesPerSecond / 10);
		for (int i = 0; i < count; i++) {
			rpm += (targetRpm - rpm) * follow;
			level += (targetLevel - level) * levelFollow;
			spin += ((meshed ? 1 : 0) - spin) * DT / (meshed ? SPIN_UP : SPIN_DOWN);
			mesh += ((meshed ? 1 : 0) - mesh) * DT / (meshed ? 0.01f : 0.02f);
			sag += (depth - sag) * follow;
			rush *= rushFade;

			// The crank's strokes; the cylinder count only changes at the end of one, so the rhythm never jumps
			float s = (float) (stroke - Math.floor(stroke));
			float load = load(s) * mesh;
			// The motor, and the crank geared to it, slow into each stroke and pick up past the top, so the strokes
			// themselves come unevenly, as a real engine's do on the starter
			float speed = spin * (1 - sag * load);
			double before = stroke;
			// Made up for the time it spends slowed, so the crank still turns at the speed asked on average
			stroke += rpm / 60f * cylinders / 2f * mesh * speed * pace(sag) * DT;
			if ((long) stroke != (long) before) {
				cylinders = wantedCylinders;
				pull = cylinderWeight[(int) ((long) stroke % cylinders)] * (1 + 0.08f * nextNoise());
			}

			// The teeth: each a strike of its own weight, never quite the same twice
			float teeth = Math.min(MOST_TEETH, TEETH_AT_REST + rpm * TEETH_PER_RPM) * speed * (1 + rush);
			toothPhase += teeth * DT;
			float hit = 0;
			if (toothPhase >= gap) {
				toothPhase -= gap;
				tooth = tooth + 1 == PINION ? 0 : tooth + 1;
				hit = toothWeight[tooth] * (1 + 0.05f * nextNoise());
				strike = 1;
				gap = 1 + 0.3f * (toothWeight[tooth] - 1) + 0.02f * nextNoise();
			}
			strike *= strikeFade;

			// Everything swells into the stroke and eases off past it, the top of the range the least
			float swell = (rest + (1 - rest) * load * pull) * mesh;
			float airy = (0.4f + 0.6f * load * pull) * mesh;
			float white = nextNoise();
			// The crank rocking back: a knock on the same housing, with no gear in it
			if (rocked < ROCK_AT.length)
				rock();
			rock *= ROCK_FADE;
			hissLow += (white - hissLow) * 0.6f;
			hissDull += (hissLow - hissDull) * 0.22f;
			blow += (hit - blow) * BLOW;
			blowSoft += (blow - blowSoft) * BLOW;
			float ring = housing.ring(swell * (voice.teeth * blowSoft + 0.08f * white * strike + 0.01f * white) + 0.55f * rock * hissDull);

			// Grit between the teeth: what is left of the noise above the housing's own range
			float grit = (white - hissLow) * airy * (0.25f + 0.75f * strike);

			// The motor itself, all that is left once it lets go: a low hum, labouring as it is loaded
			motorPhase = wrap(motorPhase + teeth * 0.5f * DT);
			float p = motorPhase * TWO_PI;
			float hum = (float) (Math.sin(p) + 0.5 * Math.sin(2 * p + 0.5)
				+ (voice.fullMotor ? 0.5 * Math.sin(3 * p + 1.1) + 0.28 * Math.sin(4 * p + 2) + 0.12 * Math.sin(5 * p + 0.3)
					: 0.3 * Math.sin(3 * p + 1.1)))
				* spin * spin * (voice.fullMotor ? mesh : 1);
			// The block heaving under each stroke, its pitch climbing with the squeeze
			gruntPhase = wrap(gruntPhase + (65 + 85 * s) * DT);
			float grunt = (float) Math.sin(gruntPhase * TWO_PI) * load * pull;

			float body = ring + 0.003f * grit + voice.hum * hum * (voice.humAtRest + voice.humUnderLoad * load) + 0.045f * grunt;
			float x = 0.8f * (float) Math.tanh(voice.drive * body) * level;
			// Block any offset the clip leaves behind
			dcOut = x - dcIn + 0.995f * dcOut;
			dcIn = x;
			out[offset + i] = (short) Math.round(Math.max(-1, Math.min(1, dcOut)) * 32767);
		}
		housing.settle();
		if (blowSoft < SILENT)
			blow = blowSoft = 0;
		if (Math.abs(dcOut) < SILENT)
			dcOut = 0;
		if (rock < SILENT)
			rock = 0;
		if (rush < SILENT)
			rush = 0;
	}

	/** The pinion going in, with the motor ahead of the engine, or coming out, with the crank left to rock. */
	private void turnOver(boolean meshed) {
		wasMeshed = meshed;
		if (meshed)
			rush = RUSH;
		sinceLetGo = 0;
		rocked = meshed ? ROCK_AT.length : 0;
	}

	/** One sample nearer the next rock; none are heard of an engine that has caught, whenever word of it comes. */
	private void rock() {
		if (++sinceLetGo < ROCK_AT[rocked] * SAMPLE_RATE)
			return;
		if (!caught)
			rock = ROCK_LEVEL[rocked];
		rocked++;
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
	 * The drag of a climbing piston at a point through its stroke, as the recordings swell: up within the first half as
	 * the charge is squeezed, held to the top, and let go a little quicker past it.
	 */
	static float load(float s) {
		if (s < TOP)
			return smooth((s - 0.08f) / 0.38f);
		return 1 - smooth((s - TOP) / 0.3f);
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
