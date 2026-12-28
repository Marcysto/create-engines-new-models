package com.createengines.engine.topology;

import java.util.Arrays;
import java.util.List;

import com.createengines.engine.topology.FiringPlanner.Cylinder;

/**
 * Scores the {@link FiringPlanner}'s choice of throws, splits and revolutions: uneven spacing, and neighbours firing in a
 * row. The search tries a few hundred thousand choices, each one move from the last, so this keeps every cylinder's firing
 * angle and the firing order between moves and works out again only what a move touched: a move refires the cylinders on
 * one throw or lobe, and the order they were in is nearly the order they are in now.
 * <p>
 * The choice itself is read from the arrays given to the constructor, which the search changes in place. After changing
 * one, call the matching {@code moved} method, then {@link #cost}; {@link #undo} takes the last move's firings back.
 */
final class FiringScore {

	/** Weight of the preference for neighbouring cylinders not to fire one straight after the other. */
	private static final double NEIGHBOUR_WEIGHT = 0.001;

	private final int n;
	/** How many firings the cycle holds: one for each cylinder and one more for each two-stroke. */
	private final int firings;
	private final int direction;
	private final int[] steps;
	private final int[] splits;
	private final boolean[] revolution;
	private final int[] leaders;
	private final int[] crank;
	private final double[] bore;
	private final double[] share;
	/** For a two-stroke, the index of its second firing; -1 for a cylinder that fires once. */
	private final int[] second;

	/** The cylinders to fire again when a throw's angle or split moves, or a leader's revolution, ascending. */
	private final int[][] byThrow;
	private final int[][] byLeader;

	/** The rotor angle of each firing: each cylinder's first under its own index, two-strokes' second ones after those. */
	private final double[] fire;
	/** Firing indices in firing order, ties by index. */
	private final int[] order;
	private final int[] rank;
	private final double[] oldFire;
	private final int[] oldOrder;

	FiringScore(List<Cylinder> cylinders, int[] leaders, int direction, int[] steps, int[] splits, boolean[] revolution) {
		this.n = cylinders.size();
		this.leaders = leaders;
		this.direction = direction;
		this.steps = steps;
		this.splits = splits;
		this.revolution = revolution;
		crank = new int[n];
		bore = new double[n];
		share = new double[n];
		second = new int[n];
		int count = n;
		for (int i = 0; i < n; i++) {
			Cylinder cylinder = cylinders.get(i);
			crank[i] = cylinder.crank();
			bore[i] = cylinder.bore();
			share[i] = cylinder.share();
			second[i] = cylinder.twoStroke() ? count++ : -1;
		}
		firings = count;
		byThrow = dependents(steps.length, true);
		byLeader = dependents(n, false);
		fire = new double[firings];
		order = new int[firings];
		rank = new int[firings];
		oldFire = new double[firings];
		oldOrder = new int[firings];
		for (int i = 0; i < firings; i++)
			order[i] = i;
		for (int i = 0; i < n; i++)
			fire(i);
		sort();
	}

	/** For each throw, or each leader, the cylinders whose firing angle depends on it. */
	private int[][] dependents(int keys, boolean throwKeys) {
		int[][] found = new int[keys][];
		int[] list = new int[n];
		for (int key = 0; key < keys; key++) {
			int count = 0;
			for (int i = 0; i < n; i++)
				if (throwKeys ? crank[i] == key || crank[leaders[i]] == key : leaders[i] == key)
					list[count++] = i;
			found[key] = Arrays.copyOf(list, count);
		}
		return found;
	}

	/** A throw's angle or split angle changed. */
	void movedThrow(int index) {
		refire(byThrow[index]);
	}

	/** A leading cylinder's revolution changed. */
	void movedRevolution(int leader) {
		refire(byLeader[leader]);
	}

	/** Every revolution may have changed. */
	void movedAll() {
		for (int i = 0; i < n; i++)
			fire(i);
		sort();
	}

	/** Takes back the firings of the last {@code movedThrow} or {@code movedRevolution}. */
	void undo() {
		System.arraycopy(oldFire, 0, fire, 0, firings);
		System.arraycopy(oldOrder, 0, order, 0, firings);
	}

	private void refire(int[] changed) {
		System.arraycopy(fire, 0, oldFire, 0, firings);
		System.arraycopy(order, 0, oldOrder, 0, firings);
		for (int i : changed)
			fire(i);
		sort();
	}

	/**
	 * A cylinder that leads its lobe picks its revolution; one that shares a lobe fires as far after its leader as its top
	 * dead centre is after the leader's, within one crank turn. A leader has a lower index than its followers. A two-stroke
	 * has no revolution to pick: it fires within the first turn, and again in the second.
	 */
	private void fire(int i) {
		double tdc = topDeadCentre(i);
		int leader = leaders[i];
		if (leader == i)
			fire[i] = wrap(direction * tdc + (revolution[i] ? 360 : 0), FiringPlanner.CYCLE);
		else
			fire[i] = wrap(fire[leader] + wrap(direction * (tdc - topDeadCentre(leader)), 360), FiringPlanner.CYCLE);
		if (second[i] >= 0) {
			fire[i] = wrap(fire[i], 360);
			fire[second[i]] = fire[i] + 360;
		}
	}

	private double topDeadCentre(int i) {
		return bore[i] - steps[crank[i]] * FiringPlanner.THROW_STEP - share[i] * splits[crank[i]] * FiringPlanner.SPLIT_STEP;
	}

	/** An insertion sort: quick here, as the order starts nearly right. */
	private void sort() {
		for (int i = 1; i < firings; i++) {
			int moving = order[i];
			double angle = fire[moving];
			int j = i - 1;
			for (; j >= 0; j--) {
				int compared = Double.compare(fire[order[j]], angle);
				if (compared < 0 || compared == 0 && order[j] < moving)
					break;
				order[j + 1] = order[j];
			}
			order[j + 1] = moving;
		}
	}

	/** The rotor angle each cylinder fires at (a two-stroke's first), as a copy. */
	double[] fireAngles() {
		return Arrays.copyOf(fire, n);
	}

	/** The rotor angle of every firing in the cycle, a two-stroke's two among them, as a copy. */
	double[] firings() {
		return fire.clone();
	}

	/** How bad the current choice is. */
	double cost() {
		double ideal = FiringPlanner.CYCLE / firings;
		double cost = 0;
		for (int i = 0; i < firings; i++) {
			double gap = i + 1 < firings ? fire[order[i + 1]] - fire[order[i]]
				: fire[order[0]] + FiringPlanner.CYCLE - fire[order[firings - 1]];
			double off = (gap - ideal) / ideal;
			cost += off * off;
		}

		if (n > 2) {
			for (int i = 0; i < firings; i++)
				rank[order[i]] = i;
			for (int i = 0; i + 1 < n; i++)
				cost += NEIGHBOUR_WEIGHT / Math.max(1, apart(i, i + 1));
		}
		return cost;
	}

	/** How many firings lie between the nearest firings of two cylinders, round the cycle. */
	private int apart(int one, int other) {
		int least = between(rank[one], rank[other]);
		if (second[one] >= 0)
			least = Math.min(least, between(rank[second[one]], rank[other]));
		if (second[other] >= 0)
			least = Math.min(least, between(rank[one], rank[second[other]]));
		if (second[one] >= 0 && second[other] >= 0)
			least = Math.min(least, between(rank[second[one]], rank[second[other]]));
		return least;
	}

	private int between(int first, int last) {
		int distance = Math.abs(first - last);
		return Math.min(distance, firings - distance);
	}

	private static double wrap(double degrees, double period) {
		double wrapped = degrees % period;
		return wrapped < 0 ? wrapped + period : wrapped;
	}
}
