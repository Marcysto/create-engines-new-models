package com.createengines.content.starter;

/**
 * A starter motor turning an engine over, made sample by sample from what a real one was measured to do
 * ({@link StarterTable}): gear teeth and noise, their 40 bands rising and falling as a truck's did, first as its starter took
 * hold and then with each compression ("rur-rur-rur"). Nothing recorded is played.
 * <p>
 * The strokes come at that truck's own pace, about twelve a second, not at the pistons': cranked at the speeds the game turns
 * an engine, two a second sounded like nothing a starter does (the author's choice by ear, 2026-12-27). A faster starter,
 * a diesel and the starter's kind ({@link StarterVoice}) move the whole voice up or down, as a tape run fast or slow, and
 * each cylinder's stroke has a weight of its own. Let go, it stops at once, and an engine that did not catch rocks to and fro
 * on its compression, a few knocks further and further down.
 * <p>
 * The game sets what it is cranking ({@link #set}) once a tick; everything is followed smoothly between, so a speed
 * reported in steps is heard as a glide and nothing clicks. Pure Java so it can be tested and rendered to a file.
 */
public final class StarterSynth {

	/** The note's rate (EngineNoteSynth.SAMPLE_RATE, held equal by the test), written out so this stands alone. */
	public static final int SAMPLE_RATE = 32000;

	private static final float DT = 1f / SAMPLE_RATE;
	/** How fast the speed and the loudness follow what the game sets, as time constants in seconds. */
	private static final float FOLLOW = 0.08f;
	private static final float LEVEL_FOLLOW = 0.03f;
	/** How fast the gear takes up and, let go, falls silent. */
	private static final float MESH = 0.004f;
	private static final float RELEASE = 0.03f;
	/** Let go for less than this and it carries on where it was, rather than take hold afresh. */
	private static final int AFRESH = SAMPLE_RATE * 3 / 10;
	/** Let go for this long, with its rocks over, it is silent and costs nothing. */
	private static final int SETTLED = SAMPLE_RATE;
	/** The level the table was scaled at: what the game sets for full. */
	private static final float FULL = 0.9f;
	/** The take-hold goes over into the strokes across its last this many seconds. */
	private static final float CROSS = 0.2f;
	/** The crank speed the voice is heard as measured at, a battery starter's, and how far a faster one raises it. */
	private static final float USUAL_RPM = 48;
	private static final float PACE_POWER = 0.15f;
	private static final float SLOWEST = 0.9f, FASTEST = 1.2f;
	/** A diesel's starter is bigger, and works harder. */
	private static final float DIESEL = 0.87f;
	/** Teeth on the pinion: each strikes with a weight of its own. */
	private static final int PINION = 9;
	private static final int MOST_CYLINDERS = 32;
	/** When the crank rocks after letting go, in seconds, how hard each time, how loud that is, and how fast a knock dies. */
	private static final float[] ROCK_AT = { 0.12f, 0.27f, 0.43f, 0.57f };
	private static final float[] ROCK_LEVEL = { 0.55f, 0.24f, 0.17f, 0.08f };
	private static final float ROCK_GAIN = 0.7f;
	private static final float ROCK_FADE = (float) Math.exp(-DT / 0.022);
	/** Samples between readings of the table. */
	private static final int BLOCK = 32;
	/** Above this the loudest peaks are eased over, to stay under {@code KNEE + HEADROOM}. */
	private static final float KNEE = 0.7f, HEADROOM = 0.18f;

	// What the game wants, set from the client thread
	private volatile float wantedRpm;
	private volatile int wantedCylinders = 4;
	private volatile boolean wantedDiesel;
	private volatile boolean wantedMeshed;
	private volatile float wantedLevel;
	private volatile boolean caught;

	private final StarterTable table = StarterTable.get();
	private final float speedOfItsOwn;
	private final float teethShare, noiseShare;
	private final float[] toothWeight = new float[PINION];
	private final float[] cylinderWeight = new float[MOST_CYLINDERS];

	// Followed on the sound thread
	private float level;
	/** How fast the voice is run: 1 as measured. */
	private float speed;
	private float mesh;
	private boolean wasMeshed;
	/** Seconds since it took hold. */
	private float turned;
	/** Compression strokes so far, as a whole number and a fraction. */
	private double stroke;
	/** How long the stroke under way lasts against the usual, and how hard it pulls. */
	private float length = 1, pull = 1;
	private float toothPhase;
	private int tooth;
	private int noise;
	private int sinceLetGo = SETTLED;
	private int rocked = ROCK_AT.length;
	/** The knock sounding now: how hard, and the samples since it was struck. */
	private float rock;
	private int sinceRock;
	/** The last two samples of the voice's own clock, and how far between them the sound has got. */
	private float previous, current, position;

	private final float[] gain = new float[StarterTable.BANDS];
	private final float[] step = new float[StarterTable.BANDS];
	private int untilRead;
	private final double[][] bankState = new double[StarterTable.BANDS][4];
	private final double[] toothState = new double[2], highState = new double[2], bodyState = new double[4];
	private boolean resting = true;

	StarterSynth(int seed, StarterVoice voice) {
		noise = seed == 0 ? 0x2F6E2B1 : seed;
		// A few steps, as a small seed's first numbers are small ones
		for (int i = 0; i < 8; i++)
			nextNoise();
		for (int i = 0; i < PINION; i++)
			toothWeight[i] = 1 + 0.12f * nextNoise();
		for (int i = 0; i < MOST_CYLINDERS; i++)
			cylinderWeight[i] = 1 + 0.08f * nextNoise();
		// No two starters run quite alike
		speedOfItsOwn = voice.speed * (1 + 0.03f * nextNoise());
		speed = speedOfItsOwn;
		teethShare = (float) Math.sqrt(table.toothShare) * table.toothScale;
		// Uniform noise has a third of the strength the table was measured with
		noiseShare = (float) Math.sqrt(3 * (1 - table.toothShare));
	}

	/**
	 * What it is cranking now.
	 *
	 * @param crankRpm  how fast the starter turns the crank
	 * @param cylinders the engine's cylinders, whose strokes each have a weight of their own
	 * @param diesel    lit by compression, so it is heard lower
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
		boolean meshed = wantedMeshed;
		if (meshed != wasMeshed)
			turnOver(meshed);
		float pace = (float) Math.pow(Math.max(1, wantedRpm) / USUAL_RPM, PACE_POWER);
		float wantedSpeed = speedOfItsOwn * (wantedDiesel ? DIESEL : 1) * Math.max(SLOWEST, Math.min(FASTEST, pace));
		float targetLevel = wantedLevel;
		float follow = DT / FOLLOW;
		float levelFollow = DT / LEVEL_FOLLOW;
		for (int i = 0; i < count; i++) {
			speed += (wantedSpeed - speed) * follow;
			level += (targetLevel - level) * levelFollow;
			position += speed;
			while (position >= 1) {
				position -= 1;
				previous = current;
				current = voice(meshed);
			}
			float x = (previous + (current - previous) * position) * (level / FULL);
			out[offset + i] = (short) Math.round(eased(x) * 32767);
		}
	}

	private static float eased(float x) {
		float size = Math.abs(x);
		if (size <= KNEE)
			return x;
		return Math.copySign(KNEE + HEADROOM * (float) Math.tanh((size - KNEE) / HEADROOM), x);
	}

	/** The pinion going in, to take hold, or coming out, with the crank left to rock. */
	private void turnOver(boolean meshed) {
		wasMeshed = meshed;
		if (meshed) {
			if (sinceLetGo >= AFRESH) {
				turned = 0;
				stroke = Math.ceil(stroke);
			}
			rocked = ROCK_AT.length;
			rock = 0;
		} else {
			rocked = 0;
		}
		sinceLetGo = 0;
	}

	/** One sample of the voice at its own pace. */
	private float voice(boolean meshed) {
		if (!meshed && sinceLetGo >= SETTLED) {
			rest();
			return 0;
		}
		resting = false;
		mesh += ((meshed ? 1 : 0) - mesh) * DT / (meshed ? MESH : RELEASE);
		if (meshed) {
			turned += DT;
			long before = (long) stroke;
			stroke += DT / (table.strokeSeconds * length);
			if ((long) stroke != before)
				nextStroke();
		} else {
			sinceLetGo++;
			rockIfDue();
		}
		if (untilRead-- == 0) {
			read();
			untilRead = BLOCK - 1;
		}
		float x = teethShare * teeth() + noiseShare * nextNoise();
		double sum = 0;
		for (int k = 0; k < StarterTable.BANDS; k++) {
			double[] c = table.bank[k], z = bankState[k];
			sum += gain[k] * section(c, 5, z, 2, section(c, 0, z, 0, x));
			gain[k] += step[k];
		}
		double high = section(table.smallHigh, 0, highState, 0, sum);
		double body = section(table.smallBody, 5, bodyState, 2, section(table.smallBody, 0, bodyState, 0, high));
		return (float) (high + table.smallBoost * body) + knock();
	}

	/** The crank coming to a stop against its compression: a dull knock, the same each time but for how hard. */
	private float knock() {
		if (rock == 0)
			return 0;
		float t = sinceRock++ * DT;
		float ring = (float) (0.5 * Math.sin(2 * Math.PI * 120 * t) + 0.35 * Math.sin(2 * Math.PI * 430 * t)
			+ 0.15 * Math.sin(2 * Math.PI * 760 * t));
		float out = rock * ring;
		rock *= ROCK_FADE;
		if (rock < 1e-4f)
			rock = 0;
		return out;
	}

	/** One second-order filter section: its coefficients from {@code at} in {@code c}, its memory from {@code from} in z. */
	private static double section(double[] c, int at, double[] z, int from, double x) {
		double y = c[at] * x + z[from];
		z[from] = c[at + 1] * x - c[at + 3] * y + z[from + 1];
		z[from + 1] = c[at + 2] * x - c[at + 4] * y;
		return y;
	}

	/** Every band's level for the moment the voice has reached, to glide to over the next block. */
	private void read() {
		int rows = table.load.length;
		float row = (float) (stroke - Math.floor(stroke)) * rows;
		int i = Math.min(rows - 1, (int) row), j = (i + 1) % rows;
		float between = row - i;
		int last = table.onset[0].length - 1;
		float at = Math.min(last - 0.001f, turned / table.rowSeconds);
		int a = (int) at;
		float within = at - a;
		float into = Math.max(0, Math.min(1, (turned - (last * table.rowSeconds - CROSS)) / CROSS));
		for (int k = 0; k < StarterTable.BANDS; k++) {
			float[] turning = table.stroke[k], taking = table.onset[k];
			float heard = (taking[a] + (taking[a + 1] - taking[a]) * within) * (1 - into)
				+ (turning[i] + (turning[j] - turning[i]) * between) * into * pull;
			step[k] = (heard * mesh - gain[k]) / BLOCK;
		}
	}

	/** A stroke is through: the next has its cylinder's weight, and is never quite as long. */
	private void nextStroke() {
		pull = cylinderWeight[(int) ((long) stroke % wantedCylinders)] * (1 + 0.05f * nextNoise());
		length = 1 + 0.04f * nextNoise();
	}

	/** The gear's teeth: a rounded blow each, dragged down as the stroke is squeezed. */
	private float teeth() {
		int rows = table.load.length;
		int i = Math.min(rows - 1, (int) ((stroke - Math.floor(stroke)) * rows));
		toothPhase += table.toothHz * (1 - table.bend * (table.load[i] - 0.5f) * 2) * DT;
		float hit = 0;
		if (toothPhase >= 1) {
			toothPhase -= 1;
			tooth = tooth + 1 == PINION ? 0 : tooth + 1;
			hit = toothWeight[tooth] * (1 + 0.08f * nextNoise());
		}
		return (float) section(table.toothCut, 0, toothState, 0, hit);
	}

	/** Knocks the crank back when its time comes; none are heard of an engine that has caught, whenever word of it comes. */
	private void rockIfDue() {
		if (rocked >= ROCK_AT.length || sinceLetGo < ROCK_AT[rocked] * SAMPLE_RATE)
			return;
		if (!caught) {
			rock = ROCK_LEVEL[rocked] * ROCK_GAIN;
			sinceRock = 0;
		}
		rocked++;
	}

	/** Forgets every ring, so nothing is left shrinking for ever, slow to reckon with. */
	private void rest() {
		if (resting)
			return;
		resting = true;
		mesh = 0;
		rock = 0;
		untilRead = 0;
		java.util.Arrays.fill(gain, 0);
		java.util.Arrays.fill(step, 0);
		for (double[] z : bankState)
			java.util.Arrays.fill(z, 0);
		java.util.Arrays.fill(toothState, 0);
		java.util.Arrays.fill(highState, 0);
		java.util.Arrays.fill(bodyState, 0);
	}

	/** White noise, -1 to 1. */
	private float nextNoise() {
		noise ^= noise << 13;
		noise ^= noise >>> 17;
		noise ^= noise << 5;
		return noise * (1f / Integer.MAX_VALUE);
	}
}
