package com.createengines.engine.sim;

/**
 * How a differential shares its input between its two sides. The differential is one block, like a gearbox with no
 * straight-through output: its two side faces turn the same way, each at its own share of the input speed. Everything on
 * both sides stays in the input's Create network, so the engine feels each side's load at that side's speed, as it does
 * through a gearbox, and what is left to decide here is only the two shares.
 * <p>
 * A side's load is its stress per RPM (Create charges a block its impact times its speed, so stress per RPM is torque). An
 * <b>open</b> differential gives both sides the same torque, so the lighter side spins up and the heavier one slows: with
 * one side unloaded it turns at twice the input and the other only creeps (the one wheel on ice). Here the sides share twice
 * the input in inverse proportion to their loads, which is that behaviour without the real one's knife edge. A
 * <b>limited-slip</b> one blends that towards a <b>locked</b> one, where both sides turn at the input speed like a plain
 * shaft. The blend is the bias: 0 open, 1 locked.
 * <p>
 * A side never stops dead: it creeps at {@link #CREEP} of the input at least. A side at no speed would leave the network,
 * and its load could no longer be read to speed it up again. Shares are whole steps of {@link #STEP}, so a load that wavers
 * a little does not re-propagate the network each time.
 */
public final class DifferentialSplit {

	/** Shares come in steps of this; a power of two, so every share is an exact float. */
	public static final double STEP = 1 / 32d;
	/** The least share a side turns at: one step. */
	public static final double CREEP = STEP;
	/** The most: an open differential's unloaded side turns at twice the input. */
	public static final double MOST = 2;

	private DifferentialSplit() {
	}

	/**
	 * One split: each side's speed over the input's, both positive (the sides turn the same way as each other).
	 */
	public record Split(double left, double right) {

		public static final Split EVEN = new Split(1, 1);

		/** How far the sides differ, as a share of the input speed: what the clutch pack slips by. */
		public double slip() {
			return Math.abs(left - right);
		}
	}

	/**
	 * @param leftLoad  the left side's stress per RPM of that side
	 * @param rightLoad the right side's stress per RPM of that side
	 * @param bias      0 open, 1 locked, between for a limited-slip
	 */
	public static Split split(double leftLoad, double rightLoad, double bias) {
		double l = clean(leftLoad);
		double r = clean(rightLoad);
		return mix(l, r, bias, 1, 1);
	}

	/**
	 * The open split by the loads blended with a locked one at {@code lockedLeft} and {@code lockedRight}: how far each side
	 * turns when held (both 1 for a plain lock, the sides' rolling shares for one that lets a corner through).
	 */
	private static Split mix(double l, double r, double bias, double lockedLeft, double lockedRight) {
		double b = Double.isFinite(bias) ? Math.max(0, Math.min(1, bias)) : 0;
		double total = l + r;
		if (!(total > 0) || !Double.isFinite(total))
			return new Split(share(lockedLeft), share(lockedRight));
		// Open: the sides share twice the input, the lighter side taking more
		double openLeft = 2 * r / total;
		double openRight = 2 * l / total;
		return new Split(share((1 - b) * openLeft + b * lockedLeft), share((1 - b) * openRight + b * lockedRight));
	}

	/**
	 * The shares a body turns its sides at when they hold to the ground: each side's ground speed over their mean. Even
	 * (1, 1) when a speed is unknown (NaN or negative), or the body is at rest or creeping (under {@link #GROUND_MIN} added).
	 */
	public static Split rolling(double leftGround, double rightGround) {
		if (!steers(leftGround, rightGround))
			return Split.EVEN;
		double total = leftGround + rightGround;
		return new Split(2 * leftGround / total, 2 * rightGround / total);
	}

	/** Whether two ground speeds are known and the body moving enough for their ratio to mean something. */
	private static boolean steers(double leftGround, double rightGround) {
		boolean known = Double.isFinite(leftGround) && Double.isFinite(rightGround) && leftGround >= 0 && rightGround >= 0;
		double total = known ? leftGround + rightGround : 0;
		return total >= GROUND_MIN && Double.isFinite(total);
	}

	/** The least and most share of the torque a center differential's dial sends to the negative side; 0.5 is equal torque. */
	public static final double MIN_TO_LEFT = 0.3;
	public static final double MAX_TO_LEFT = 0.7;

	/**
	 * {@link #split} with an uneven torque split, as a center differential has. The side given more torque behaves as if its
	 * load were lighter, so the loads are weighted before the same law runs. At 0.5 it is exactly {@link #split}.
	 *
	 * @param toLeft the left side's share of the torque, held between {@link #MIN_TO_LEFT} and {@link #MAX_TO_LEFT};
	 *               non-finite reads as 0.5
	 */
	public static Split split(double leftLoad, double rightLoad, double bias, double toLeft) {
		double t = torqueShare(toLeft);
		return split(clean(leftLoad) * (2 * (1 - t)), clean(rightLoad) * (2 * t), bias);
	}

	/** How hard a viscous coupling locks per unit of slip: the sides' unlocked difference as a share of the input speed. */
	public static final double VISCOUS_STRENGTH = 1.5;

	/**
	 * A center differential's split: {@link #split} with the torque split {@code toLeft}, locked by a viscous coupling
	 * that grips harder the faster the sides differ (see {@link #viscousBias}).
	 */
	public static Split viscous(double leftLoad, double rightLoad, double toLeft) {
		return split(leftLoad, rightLoad, viscousBias(leftLoad, rightLoad, toLeft), toLeft);
	}

	/**
	 * {@link #viscous} for a body that is moving. The torque split still sets the open part as it does at rest, and the corner
	 * is added on top: the outer axle gains and the inner loses what their wheels' rolling speeds differ by (see
	 * {@link #rolling}), so a corner is let through and the dial still counts. The coupling still grips on the loads, so an axle
	 * that loses its grip is pulled back toward the other's speed. Unknown ground speeds, or a body at rest, give
	 * {@link #viscous}; straight on, with equal ground speeds, it is the same.
	 */
	public static Split viscous(double leftLoad, double rightLoad, double toLeft, double leftGround, double rightGround) {
		if (!steers(leftGround, rightGround))
			return viscous(leftLoad, rightLoad, toLeft);
		double t = torqueShare(toLeft);
		double l = clean(leftLoad) * (2 * (1 - t));
		double r = clean(rightLoad) * (2 * t);
		double total = l + r;
		double openLeft = total > 0 && Double.isFinite(total) ? 2 * r / total : 1;
		double corner = rolling(leftGround, rightGround).left() - 1;
		double b = viscousBias(leftLoad, rightLoad, toLeft);
		return new Split(share((1 - b) * (openLeft + corner) + b), share((1 - b) * (2 - openLeft - corner) + b));
	}

	/**
	 * The coupling's bias. Its drag grows with the sides' speed difference, and that difference shrinks as it drags, so with
	 * {@code s} the difference left open and {@code k} {@link #VISCOUS_STRENGTH} they settle at {@code k*s / (1 + k*s)}:
	 * nothing while the sides turn together, little for a small difference (a corner), most for a side that has lost its
	 * load ({@code s} 2, bias 0.75). Found from the loads alone, so it cannot feed back on itself.
	 */
	public static double viscousBias(double leftLoad, double rightLoad, double toLeft) {
		double t = torqueShare(toLeft);
		double l = clean(leftLoad) * (1 - t);
		double r = clean(rightLoad) * t;
		double total = l + r;
		if (!(total > 0) || !Double.isFinite(total))
			return 0;
		double drag = VISCOUS_STRENGTH * 2 * Math.abs(l - r) / total;
		return drag / (1 + drag);
	}

	private static double torqueShare(double toLeft) {
		return Double.isFinite(toLeft) ? Math.max(MIN_TO_LEFT, Math.min(MAX_TO_LEFT, toLeft)) : 0.5;
	}

	/** The least bias ratio a torque-sensing differential's dial gives: the grippy side may carry 1.5 times the slipping one. */
	public static final double MIN_TBR = 1.5;
	/** The most: five times. */
	public static final double MAX_TBR = 5;

	/**
	 * A torque-sensing (Torsen) split: the bias follows the loads instead of a dial. While the heavier side's load is within
	 * {@code tbr} times the lighter's the sides turn together (bias 1); past that the bias falls as {@code tbr} over the load
	 * ratio, so a side that loses its load is let go smoothly. A side with no load at all is let go fully (open). Loads are stress
	 * per RPM, which does not depend on speed, so the bias cannot feed back on itself.
	 *
	 * @param tbr the bias ratio, held between {@link #MIN_TBR} and {@link #MAX_TBR}; non-finite reads as {@link #MIN_TBR}
	 */
	public static Split torsen(double leftLoad, double rightLoad, double tbr) {
		return split(leftLoad, rightLoad, torsenBias(leftLoad, rightLoad, tbr));
	}

	/**
	 * {@link #torsen} for a body that is moving. Within the bias ratio the gear set holds the sides to how fast their wheels roll
	 * (see {@link #rolling}) and not to an even speed, as a real one lets the inner wheel turn slower in a corner while it still
	 * shifts torque to the grippy side. Past the ratio the slipping side is let go as before. Unknown ground speeds, or a body at
	 * rest, give {@link #torsen}.
	 */
	public static Split torsen(double leftLoad, double rightLoad, double tbr, double leftGround, double rightGround) {
		Split hold = rolling(leftGround, rightGround);
		return mix(clean(leftLoad), clean(rightLoad), torsenBias(leftLoad, rightLoad, tbr), hold.left(), hold.right());
	}

	/** The most preload a torque-sensing differential's second dial gives: about one wheel mount's torque, stress per RPM. */
	public static final double MAX_PRELOAD = 16;

	/**
	 * {@link #torsen} with a preload: a torque (stress per RPM) the gear set always carries on each side, as a real one's
	 * preloaded friction does. A small difference between the sides then counts for less, so on uneven ground the bias and the
	 * shares stay steady instead of twitching with every bump; a big difference still opens it up. Zero is {@link #torsen}.
	 *
	 * @param preload held between 0 and {@link #MAX_PRELOAD}; non-finite reads as 0
	 */
	public static Split torsen(double leftLoad, double rightLoad, double tbr, double preload, double leftGround,
							   double rightGround) {
		double p = preloaded(preload);
		return torsen(clean(leftLoad) + p, clean(rightLoad) + p, tbr, leftGround, rightGround);
	}

	/** {@link #torsenBias} with a preload on each side. */
	public static double torsenBias(double leftLoad, double rightLoad, double tbr, double preload) {
		double p = preloaded(preload);
		return torsenBias(clean(leftLoad) + p, clean(rightLoad) + p, tbr);
	}

	private static double preloaded(double preload) {
		return Double.isFinite(preload) ? Math.max(0, Math.min(MAX_PRELOAD, preload)) : 0;
	}

	/** The bias {@link #torsen} blends with: 1 within the bias ratio, {@code tbr / ratio} past it, 0 for a side with no load. */
	public static double torsenBias(double leftLoad, double rightLoad, double tbr) {
		double t = Double.isFinite(tbr) ? Math.max(MIN_TBR, Math.min(MAX_TBR, tbr)) : MIN_TBR;
		double l = clean(leftLoad);
		double r = clean(rightLoad);
		double light = Math.min(l, r);
		double heavy = Math.max(l, r);
		if (!(heavy > 0))
			return 1;
		// No load on one side makes the ratio infinite, so the bias is 0: that side is let go fully
		return Math.min(1, t / (heavy / light));
	}

	/**
	 * The most share a side may have at {@code inputRpm} so that it stays within {@code maxRpm} (Create breaks a block
	 * turned faster than its limit), never under {@link #CREEP} nor over {@link #MOST}.
	 */
	public static double ceiling(double inputRpm, double maxRpm) {
		double input = Math.abs(inputRpm);
		if (!(input > 0) || !Double.isFinite(input) || !Double.isFinite(maxRpm))
			return MOST;
		return Math.max(CREEP, Math.min(MOST, Math.floor(maxRpm / input / STEP) * STEP));
	}

	/** Comparator strength per unit of slip: full (15) at a slip of 1, one side at half the input again, the other at half. */
	public static final double SIGNAL_PER_SLIP = 15;

	/**
	 * The comparator's reading for a slip: 0 only while the sides turn together, at least 1 for any slip at all, so a
	 * build can tell slipping from not, and 15 from a slip of 1 up (see {@link #SIGNAL_PER_SLIP}).
	 */
	public static int signal(double slip) {
		if (!Double.isFinite(slip))
			return 0;
		return (int) Math.max(0, Math.min(15, Math.ceil(slip * SIGNAL_PER_SLIP)));
	}

	/**
	 * The split to turn at, given the one in use and the one the loads ask for. A load that sits on the edge between two
	 * steps would flip the shares back and forth, each flip re-propagating the network, so a side moves only when it is
	 * asked to move by more than one step. A locked split is always taken at once: a lock that waited a step would not
	 * lock.
	 */
	public static Split settle(Split current, Split wanted) {
		if (wanted.equals(Split.EVEN) || current == null)
			return wanted;
		return steps(current.left(), wanted.left()) <= 1 && steps(current.right(), wanted.right()) <= 1 ? current : wanted;
	}

	/** How many whole steps apart two shares are. */
	private static long steps(double a, double b) {
		return Math.round(Math.abs(a - b) / STEP);
	}

	/** Both shares held to {@code most}, from {@link #ceiling}. */
	public static Split capped(Split split, double most) {
		double cap = Double.isFinite(most) ? Math.max(CREEP, Math.min(MOST, most)) : MOST;
		return new Split(Math.min(cap, split.left()), Math.min(cap, split.right()));
	}

	/** Rounded to the nearest step, between {@link #CREEP} and {@link #MOST}. */
	public static double share(double share) {
		if (!Double.isFinite(share))
			return 1;
		return Math.max(CREEP, Math.min(MOST, Math.round(share / STEP) * STEP));
	}

	/**
	 * The torque (stress per RPM) a full redstone signal on a wheel mount's brake adds to its side: as much as a mechanical
	 * press asks, enough that a braked side creeps while the other spins up. Offroad's own brake only makes a wheel push less,
	 * and its shaft goes on turning and asking the same stress, so the differential would otherwise see two equal sides.
	 */
	public static final double BRAKE_TORQUE = 8;

	/**
	 * What a wheel hanging in the air counts as, times the torque its mount asks. A wheel mount's own torque (about twice
	 * {@link #BRAKE_TORQUE}) is the same in the air as on the ground, so a brake's few extra units could not tell the two apart;
	 * a wheel that pushes against nothing is held down hard instead, so it creeps and the side that grips takes the speed.
	 */
	public static final double AIRBORNE_FACTOR = 16;

	/**
	 * The least torque (stress per RPM) a hanging wheel counts as whatever its mount reports: a mount in the air can report
	 * as little as a grounded one, so a multiple of that is no more than the grounded wheel's own figure (seen in game as both sides
	 * at 16.00). Well above any one mount's torque, so the grounded side always reads lighter.
	 */
	public static final double AIRBORNE_TORQUE = 256;

	/** The stress a hanging wheel counts as, given what its mount reports and the speed it turns at. */
	public static double airborneStress(double reported, double rpm) {
		double speed = Double.isFinite(rpm) ? Math.abs(rpm) : 0;
		return Math.max(reported * AIRBORNE_FACTOR, AIRBORNE_TORQUE * speed);
	}

	/** The stress a brake at {@code signal} (0 to 15) adds on a mount turning at {@code rpm}. */
	public static double brakeStress(int signal, double rpm) {
		double speed = Double.isFinite(rpm) ? Math.abs(rpm) : 0;
		return BRAKE_TORQUE * Math.max(0, Math.min(15, signal)) / 15d * speed;
	}

	/**
	 * The least ground speed (both sides added, in whatever unit the caller measures in; blocks per second) at which the sides'
	 * ground speeds steer the split. Under it the body is at rest or creeping, and a ratio of two tiny numbers is noise.
	 */
	public static final double GROUND_MIN = 0.2;

	/**
	 * The speed a wheel's contact point moves along its rolling direction, which is the speed the wheel must turn at to roll
	 * without scrubbing.
	 *
	 * @param velocity the point's velocity in the world, as the moving structure carries it (its spin included)
	 * @param roll     the wheel's rolling direction, any length but zero
	 * @return unsigned; 0 for anything non-finite or a zero direction
	 */
	public static double groundSpeed(double[] velocity, double[] roll) {
		double length = Math.sqrt(roll[0] * roll[0] + roll[1] * roll[1] + roll[2] * roll[2]);
		if (!(length > 0) || !Double.isFinite(length))
			return 0;
		double along = Math.abs(velocity[0] * roll[0] + velocity[1] * roll[1] + velocity[2] * roll[2]) / length;
		return Double.isFinite(along) ? along : 0;
	}

	/**
	 * {@link #split} for a body that is moving: an open differential lets each side turn as fast as its wheels roll along the
	 * ground, which in a corner is faster on the outside (it travels the longer arc) and slower on the inside, whatever the
	 * loads. So the open part follows the sides' ground speeds, {@code left} and {@code right}, when they are known and the
	 * body is moving; the dial's bias then locks toward even as it does for the loads. Unknown ground speeds (NaN or
	 * negative: a wheel in the air or braked, or no moving structure), or a body at rest, leave the loads to decide.
	 *
	 * @param leftGround  the left side's wheels' ground speed, or NaN if not known
	 * @param rightGround the right side's
	 */
	public static Split split(double leftLoad, double rightLoad, double bias, double leftGround, double rightGround) {
		if (!steers(leftGround, rightGround))
			return split(leftLoad, rightLoad, bias);
		Split rolling = rolling(leftGround, rightGround);
		double b = Double.isFinite(bias) ? Math.max(0, Math.min(1, bias)) : 0;
		return new Split(share((1 - b) * rolling.left() + b), share((1 - b) * rolling.right() + b));
	}

	private static double clean(double load) {
		return Double.isFinite(load) ? Math.max(0, load) : 0;
	}
}
