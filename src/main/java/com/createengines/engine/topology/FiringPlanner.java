package com.createengines.engine.topology;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Works out a firing order for an engine that is already built: which angle each crank throw should be set to and which
 * angle each cam lobe should be set to, so that the cylinders fire as evenly as the layout allows.
 * <p>
 * A four-stroke cylinder fires at one point in the two crank revolutions of its cycle, and a two-stroke once in each of
 * them, so it counts as two firings 360 degrees apart and has no revolution to choose. Its piston reaches top dead centre at
 * {@code bore - throwAngle} (mod 360), where {@code bore} says which side of the throw it is bored on, and its cam lobe
 * picks which of the two revolutions it fires on: the lobe angle is half of the rotor angle it fires at. So the firing
 * time of a cylinder is set by exactly two things the player can change, its throw angle and its lobe angle, and the
 * planner searches those for the best spacing around the 720 degree cycle.
 * <p>
 * A lobe that works several cylinders (a cam in the valley of a vee) times the first of them by its angle and the others
 * at the same offset from their own top dead centres, on whichever turn puts them within one turn after the first. They
 * have no revolution of their own to choose: where they fire follows from where the first does.
 * <p>
 * Pure Java, so it can be unit tested without a world.
 */
public final class FiringPlanner {

	/** Two crank revolutions. */
	public static final double CYCLE = 720;
	/** Throw angles are set in steps of this many degrees. */
	public static final double THROW_STEP = 15;
	/** Lobe angles are set in steps of this many cam degrees. */
	public static final double LOBE_STEP = 7.5;
	/** Split angles, how far a throw's second pin is set round from its first, are set in steps of this many degrees. */
	public static final double SPLIT_STEP = 5;

	private static final int RESTARTS = 40;
	private static final int STEPS = 6000;
	/** A split angle is a 72 way choice on top of the rest, so a plan with one searches longer. */
	private static final int SPLIT_STEPS = 30000;
	private static final int EXHAUSTIVE_LIMIT = 16;

	/** Which throw angles the planner may choose. */
	public enum Style {
		/** Any angle in 15 degree steps: the most even firing the layout allows. */
		SMOOTH(1),
		/** Throws a quarter turn apart, as in a cross-plane V8. */
		CROSS_PLANE(6),
		/** Throws a half turn apart only, as in a flat-plane four or a boxer. */
		FLAT_PLANE(12),
		/** Leave the throws where they are and only choose the cam lobes. */
		CAMS_ONLY(0);

		private final int stride;

		Style(int stride) {
			this.stride = stride;
		}

		/** Number of 15 degree steps between the angles this style may choose, or 0 if it chooses none. */
		public int stride() {
			return stride;
		}
	}

	/**
	 * One cylinder that works.
	 *
	 * @param crank index of the crank throw it sits on
	 * @param bore  crank angle, degrees, its top dead centre has with the throw at zero: TDC is {@code bore - throwAngle}
	 * @param lobe  index of the cam lobe that works it, shared by every cylinder with the same index
	 * @param share the part of the throw's split angle its rod's pin is set round from the throw angle: +0.5 or -0.5 for a rod
	 *              on one of a split pin's two pins, whose top dead centre is set back by that part of it, and 0 for any other
	 * @param twoStroke whether it fires every turn of the crank; its lobe, if any, turns with the crank, not half as fast
	 */
	public record Cylinder(int crank, double bore, int lobe, double share, boolean twoStroke) {
		public Cylinder(int crank, double bore, int lobe) {
			this(crank, bore, lobe, 0);
		}

		public Cylinder(int crank, double bore, int lobe, double share) {
			this(crank, bore, lobe, share, false);
		}

		/** Whether its rod rides one of a split pin's two pins. */
		public boolean split() {
			return share != 0;
		}
	}

	/**
	 * @param throwAngles each throw's angle, degrees
	 * @param fireAngles  the rotor angle, 0 to 720, each cylinder fires at; a two-stroke's first, under 360
	 * @param lobeAngles  each lobe's angle, cam degrees; lobes that no cylinder uses keep their entry
	 * @param order       cylinder indices in firing order, starting from the first to fire after top dead centre zero: over the
	 *                    cycle, a two-stroke twice, but over one turn when every cylinder is a two-stroke
	 * @param deviation   the largest amount, degrees, any gap between firings is from an even spacing
	 * @param splitAngles each throw's split angle, degrees; a throw with no split cylinder keeps its entry
	 * @param firings     the rotor angle of every firing in the cycle: {@code fireAngles}, and a two-stroke's second
	 */
	public record Plan(double[] throwAngles, double[] fireAngles, double[] lobeAngles, int[] order, double deviation,
					   double[] splitAngles, double[] firings) {
		public boolean even() {
			return deviation < 0.5;
		}
	}

	private FiringPlanner() {
	}

	/**
	 * @param direction  +1 or -1, the way the crank turns
	 * @param currentThrows each throw's current angle, degrees
	 * @param lobes      each lobe's current angle, cam degrees
	 */
	public static Plan solve(Style style, int direction, double[] currentThrows, double[] lobes, List<Cylinder> cylinders) {
		return solve(style, direction, currentThrows, new double[currentThrows.length], lobes, cylinders);
	}

	/**
	 * As above, with each throw's current split angle. A throw that has a split cylinder gets its split angle chosen too, in
	 * the smooth style only (a cross-plane or flat-plane crank is one without split pins, and cams-only moves no throw); the
	 * others keep what they have.
	 */
	public static Plan solve(Style style, int direction, double[] currentThrows, double[] currentSplits, double[] lobes,
							 List<Cylinder> cylinders) {
		int n = cylinders.size();
		int t = currentThrows.length;
		if (n == 0)
			return new Plan(currentThrows.clone(), new double[0], lobes.clone(), new int[0], 0, currentSplits.clone(),
				new double[0]);
		int[] splitThrows = style == Style.SMOOTH ? splitThrows(cylinders, t) : new int[0];
		int[] startSplits = new int[t];
		for (int i = 0; i < t; i++)
			startSplits[i] = splitStep(currentSplits[i]);

		int[] leaders = leaders(cylinders);
		int[] free = freeCylinders(cylinders, leaders);
		int[] options = optionsFor(style);
		State best = null;
		if (style == Style.CAMS_ONLY && n <= EXHAUSTIVE_LIMIT) {
			int[] steps = new int[t];
			for (int i = 0; i < t; i++)
				steps[i] = angleStep(currentThrows[i]);
			boolean[] revolutions = new boolean[n];
			FiringScore score = new FiringScore(cylinders, leaders, direction, steps, startSplits, revolutions);
			for (long mask = 0; mask < 1L << free.length; mask++) {
				for (int k = 0; k < free.length; k++)
					revolutions[free[k]] = (mask >> k & 1) == 1;
				score.movedAll();
				double cost = score.cost();
				if (best == null || cost < best.cost) {
					best = new State(steps.clone(), startSplits.clone(), revolutions.clone(), cost);
					if (cost < 1e-12)
						break;
				}
			}
		} else {
			Random random = new Random(31L * n + 7L * t + style.ordinal());
			for (int restart = 0; restart < RESTARTS && (best == null || best.cost > 1e-9); restart++) {
				State candidate = anneal(style, options, direction, currentThrows, startSplits, splitThrows, cylinders, leaders,
					free, random);
				if (best == null || candidate.cost < best.cost)
					best = candidate;
			}
		}

		double[] throwAngles = new double[t];
		for (int i = 0; i < t; i++)
			throwAngles[i] = best.steps[i] * THROW_STEP;
		double[] splitAngles = new double[t];
		for (int i = 0; i < t; i++)
			splitAngles[i] = best.splits[i] * SPLIT_STEP;
		FiringScore score = new FiringScore(cylinders, leaders, direction, best.steps, best.splits, best.revolution);
		double[] fire = score.fireAngles();
		double[] firings = score.firings();

		// A lobe is set for the first cylinder on it: to half the angle it fires at, or all of it for a cam at crank speed
		double[] lobeAngles = lobes.clone();
		for (int i = 0; i < n; i++) {
			int lobe = cylinders.get(i)
				.lobe();
			if (leaders[i] == i && lobe >= 0 && lobe < lobes.length)
				lobeAngles[lobe] = cylinders.get(i)
					.twoStroke() ? fire[i] : fire[i] / 2;
		}

		return new Plan(throwAngles, fire, lobeAngles, order(cylinders, fire), deviation(firings), splitAngles, firings);
	}

	private static int[] order(List<Cylinder> cylinders, double[] fire) {
		List<double[]> events = new ArrayList<>();
		boolean allTwoStroke = true;
		for (int i = 0; i < cylinders.size(); i++) {
			events.add(new double[] { fire[i], i });
			if (cylinders.get(i)
				.twoStroke())
				events.add(new double[] { fire[i] + 360, i });
			else
				allTwoStroke = false;
		}
		events.sort(Comparator.comparingDouble(event -> event[0]));
		// Two-strokes repeat every turn, so one turn says their whole order
		int[] order = new int[allTwoStroke ? cylinders.size() : events.size()];
		for (int i = 0; i < order.length; i++)
			order[i] = (int) events.get(i)[1];
		return order;
	}

	/** The gaps, degrees, between one firing and the next around the cycle, in firing order. */
	public static double[] intervals(double[] fireAngles) {
		int n = fireAngles.length;
		double[] sorted = fireAngles.clone();
		Arrays.sort(sorted);
		double[] gaps = new double[n];
		for (int i = 0; i < n; i++)
			gaps[i] = i + 1 < n ? sorted[i + 1] - sorted[i] : sorted[0] + CYCLE - sorted[n - 1];
		return gaps;
	}

	private static double deviation(double[] fire) {
		if (fire.length < 2)
			return 0;
		double ideal = CYCLE / fire.length;
		double worst = 0;
		for (double gap : intervals(fire))
			worst = Math.max(worst, Math.abs(gap - ideal));
		return worst;
	}

	// The search

	private record State(int[] steps, int[] splits, boolean[] revolution, double cost) {
	}

	/** The throws that carry at least one split cylinder, whose split angle is the planner's to choose. */
	private static int[] splitThrows(List<Cylinder> cylinders, int throwCount) {
		boolean[] has = new boolean[throwCount];
		for (Cylinder cylinder : cylinders)
			if (cylinder.split() && cylinder.crank() >= 0 && cylinder.crank() < throwCount)
				has[cylinder.crank()] = true;
		return java.util.stream.IntStream.range(0, throwCount)
			.filter(i -> has[i])
			.toArray();
	}

	private static int splitStep(double degrees) {
		int count = (int) (360 / SPLIT_STEP);
		return ((int) Math.round(degrees / SPLIT_STEP) % count + count) % count;
	}

	private static int[] optionsFor(Style style) {
		if (style.stride() == 0)
			return new int[0];
		int count = (int) (360 / THROW_STEP);
		List<Integer> options = new ArrayList<>();
		for (int step = 0; step < count; step += style.stride())
			options.add(step);
		return options.stream()
			.mapToInt(Integer::intValue)
			.toArray();
	}

	private static int angleStep(double degrees) {
		int count = (int) (360 / THROW_STEP);
		return ((int) Math.round(degrees / THROW_STEP) % count + count) % count;
	}

	/**
	 * For each cylinder, the first cylinder on the same lobe, which is the one the lobe's angle times; a cylinder that
	 * is the first on its lobe, or has no lobe, is its own.
	 */
	private static int[] leaders(List<Cylinder> cylinders) {
		int n = cylinders.size();
		int[] leaders = new int[n];
		for (int i = 0; i < n; i++) {
			leaders[i] = i;
			int lobe = cylinders.get(i)
				.lobe();
			for (int j = 0; lobe >= 0 && j < i; j++)
				if (cylinders.get(j)
					.lobe() == lobe) {
					leaders[i] = j;
					break;
				}
		}
		return leaders;
	}

	/** The cylinders that choose their own revolution: every four-stroke that leads its lobe. */
	private static int[] freeCylinders(List<Cylinder> cylinders, int[] leaders) {
		return java.util.stream.IntStream.range(0, leaders.length)
			.filter(i -> leaders[i] == i && !cylinders.get(i)
				.twoStroke())
			.toArray();
	}

	private static State anneal(Style style, int[] options, int direction, double[] current, int[] startSplits,
								int[] splitThrows, List<Cylinder> cylinders, int[] leaders, int[] free, Random random) {
		int n = cylinders.size();
		int t = current.length;
		int[] steps = new int[t];
		for (int i = 0; i < t; i++)
			steps[i] = style == Style.CAMS_ONLY ? angleStep(current[i]) : options[random.nextInt(options.length)];
		int splitCount = (int) (360 / SPLIT_STEP);
		int[] splits = startSplits.clone();
		for (int i : splitThrows)
			splits[i] = random.nextInt(splitCount);
		boolean[] revolution = new boolean[n];
		for (int i = 0; i < n; i++)
			revolution[i] = random.nextBoolean();

		FiringScore score = new FiringScore(cylinders, leaders, direction, steps, splits, revolution);
		double cost = score.cost();
		State best = new State(steps.clone(), splits.clone(), revolution.clone(), cost);
		boolean movableThrows = style != Style.CAMS_ONLY && t > 0;
		// Two-strokes have no revolution to flip, so an engine of them with nothing else to move is as good as it starts
		if (!movableThrows && splitThrows.length == 0 && free.length == 0)
			return best;
		boolean throwsOnly = free.length == 0 && splitThrows.length == 0;
		int budget = splitThrows.length > 0 ? SPLIT_STEPS : STEPS;
		for (int step = 0; step < budget && best.cost > 1e-9; step++) {
			double temperature = 0.05 * (1 - step / (double) budget) + 1e-6;
			int throwIndex = -1;
			int oldStep = 0;
			int flipped = -1;
			int splitIndex = -1;
			int oldSplit = 0;
			if (movableThrows && (throwsOnly || random.nextBoolean())) {
				throwIndex = random.nextInt(t);
				oldStep = steps[throwIndex];
				steps[throwIndex] = options[random.nextInt(options.length)];
				score.movedThrow(throwIndex);
			} else if (splitThrows.length > 0 && (free.length == 0 || random.nextBoolean())) {
				splitIndex = splitThrows[random.nextInt(splitThrows.length)];
				oldSplit = splits[splitIndex];
				splits[splitIndex] = random.nextInt(splitCount);
				score.movedThrow(splitIndex);
			} else {
				flipped = free[random.nextInt(free.length)];
				revolution[flipped] = !revolution[flipped];
				score.movedRevolution(flipped);
			}
			double next = score.cost();
			if (next <= cost || random.nextDouble() < Math.exp((cost - next) / temperature)) {
				cost = next;
				if (cost < best.cost)
					best = new State(steps.clone(), splits.clone(), revolution.clone(), cost);
			} else {
				score.undo();
				if (throwIndex >= 0)
					steps[throwIndex] = oldStep;
				else if (splitIndex >= 0)
					splits[splitIndex] = oldSplit;
				else
					revolution[flipped] = !revolution[flipped];
			}
		}
		return best;
	}
}
