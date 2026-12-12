package com.createengines.engine.topology;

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
	private final int direction;
	private final int[] steps;
	private final int[] splits;
	private final boolean[] revolution;
	private final int[] leaders;
	private final int[] crank;
	private final double[] bore;
	private final double[] share;

	/** The cylinders to fire again when a throw's angle or split moves, or a leader's revolution, ascending. */
	private final int[][] byThrow;
	private final int[][] byLeader;

	/** The rotor angle each cylinder fires at. */
	private final double[] fire;
	/** Cylinder indices in firing order, ties by index. */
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
		for (int i = 0; i < n; i++) {
			Cylinder cylinder = cylinders.get(i);
			crank[i] = cylinder.crank();
			bore[i] = cylinder.bore();
			share[i] = cylinder.share();
		}
		byThrow = dependents(steps.length, true);
		byLeader = dependents(n, false);
		fire = new double[n];
		order = new int[n];
		rank = new int[n];
		oldFire = new double[n];
		oldOrder = new int[n];
		for (int i = 0; i < n; i++) {
			order[i] = i;
			fire(i);
		}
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
			found[key] = java.util.Arrays.copyOf(list, count);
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
		System.arraycopy(oldFire, 0, fire, 0, n);
		System.arraycopy(oldOrder, 0, order, 0, n);
	}

	private void refire(int[] changed) {
		System.arraycopy(fire, 0, oldFire, 0, n);
		System.arraycopy(order, 0, oldOrder, 0, n);
		for (int i : changed)
			fire(i);
		sort();
	}

	/**
	 * A cylinder that leads its lobe picks its revolution; one that shares a lobe fires as far after its leader as its top
	 * dead centre is after the leader's, within one crank turn. A leader has a lower index than its followers.
	 */
	private void fire(int i) {
		double tdc = topDeadCentre(i);
		int leader = leaders[i];
		if (leader == i)
			fire[i] = wrap(direction * tdc + (revolution[i] ? 360 : 0), FiringPlanner.CYCLE);
		else
			fire[i] = wrap(fire[leader] + wrap(direction * (tdc - topDeadCentre(leader)), 360), FiringPlanner.CYCLE);
	}

	private double topDeadCentre(int i) {
		return bore[i] - steps[crank[i]] * FiringPlanner.THROW_STEP - share[i] * splits[crank[i]] * FiringPlanner.SPLIT_STEP;
	}

	/** An insertion sort: quick here, as the order starts nearly right. */
	private void sort() {
		for (int i = 1; i < n; i++) {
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

	/** The rotor angle each cylinder fires at, as a copy. */
	double[] fireAngles() {
		return fire.clone();
	}

	/** How bad the current choice is. */
	double cost() {
		double ideal = FiringPlanner.CYCLE / n;
		double cost = 0;
		for (int i = 0; i < n; i++) {
			double gap = i + 1 < n ? fire[order[i + 1]] - fire[order[i]]
				: fire[order[0]] + FiringPlanner.CYCLE - fire[order[n - 1]];
			double off = (gap - ideal) / ideal;
			cost += off * off;
		}

		if (n > 2) {
			for (int i = 0; i < n; i++)
				rank[order[i]] = i;
			for (int i = 0; i + 1 < n; i++) {
				int distance = Math.abs(rank[i] - rank[i + 1]);
				distance = Math.min(distance, n - distance);
				cost += NEIGHBOUR_WEIGHT / Math.max(1, distance);
			}
		}
		return cost;
	}

	private static double wrap(double degrees, double period) {
		double wrapped = degrees % period;
		return wrapped < 0 ? wrapped + period : wrapped;
	}
}
