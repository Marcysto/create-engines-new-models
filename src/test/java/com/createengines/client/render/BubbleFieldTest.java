package com.createengines.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BubbleFieldTest {

	private static final BubbleField.Liquid FULL_3 = BubbleField.Liquid.of(3, 3, 1f);

	@Test
	void liquidSitsInsideTheHullAndScalesWithLevel() {
		BubbleField.Liquid half = BubbleField.Liquid.of(2, 4, 0.5f);
		assertEquals(BubbleField.HULL, half.x0(), 1e-9);
		assertEquals(2 - BubbleField.HULL, half.x1(), 1e-9);
		assertEquals(0.3125, half.floor(), 1e-9);
		assertEquals((4 - 0.5 - 0.0625) / 2, half.depth(), 1e-9);
		assertEquals(0, BubbleField.Liquid.of(1, 1, Float.NaN).depth(), 0);
		assertEquals(BubbleField.Liquid.of(1, 1, 1f).depth(), BubbleField.Liquid.of(1, 1, 7f).depth(), 0);
	}

	@Test
	void aFilmHasNoBubblesAndABigTankIsCapped() {
		assertEquals(0, BubbleField.count(BubbleField.Liquid.of(3, 3, 0f)));
		assertEquals(0, BubbleField.count(BubbleField.Liquid.of(1, 1, 0.1f)));
		assertTrue(BubbleField.count(BubbleField.Liquid.of(1, 1, 1f)) >= 2);
		assertEquals(BubbleField.MAX_PER_TANK, BubbleField.count(BubbleField.Liquid.of(5, 8, 1f)));
	}

	@Test
	void everyBubbleStaysInsideTheLiquidAtAllTimes() {
		BubbleField.Bubble b = new BubbleField.Bubble();
		int shown = 0;
		for (int i = 0; i < BubbleField.count(FULL_3); i++)
			for (double t = 0; t < 120; t += 0.37)
				if (BubbleField.at(i, 99, t, FULL_3, b)) {
					shown++;
					assertTrue(b.x > FULL_3.x0() && b.x < FULL_3.x1(), "x " + b.x);
					assertTrue(b.z > FULL_3.z0() && b.z < FULL_3.z1(), "z " + b.z);
					assertTrue(b.y >= FULL_3.floor() && b.y <= FULL_3.floor() + FULL_3.depth(), "y " + b.y);
					assertTrue(b.size > 0 && b.size < 0.1, "size " + b.size);
					assertTrue(b.alpha >= 0 && b.alpha <= 1, "alpha " + b.alpha);
				}
		assertTrue(shown > 100, "shown " + shown);
	}

	@Test
	void aBubbleRisesAndIsTheSameWhenAskedAgain() {
		BubbleField.Bubble a = new BubbleField.Bubble(), c = new BubbleField.Bubble();
		double last = Double.NEGATIVE_INFINITY;
		int rising = 0;
		for (double t = 0; t < 6; t += 0.02) {
			if (!BubbleField.at(3, 5, t, FULL_3, a))
				continue;
			// y only climbs while a bubble is showing, and a new rise may start lower
			if (a.y >= last)
				rising++;
			last = a.y;
		}
		assertTrue(rising > 20);
		assertTrue(BubbleField.at(3, 5, 2.5, FULL_3, a));
		assertTrue(BubbleField.at(3, 5, 2.5, FULL_3, c));
		assertEquals(a.x, c.x, 0);
		assertEquals(a.y, c.y, 0);
		assertEquals(a.size, c.size, 0);
	}

	@Test
	void bubblesDifferByNumberAndByTank() {
		BubbleField.Bubble a = new BubbleField.Bubble(), c = new BubbleField.Bubble();
		BubbleField.at(0, 1, 3, FULL_3, a);
		BubbleField.at(1, 1, 3, FULL_3, c);
		assertTrue(a.x != c.x || a.z != c.z);
		BubbleField.at(0, 2, 3, FULL_3, c);
		assertTrue(a.x != c.x || a.z != c.z);
	}

	@Test
	void aBubbleShrinksAwayAtTheSurface() {
		BubbleField.Bubble b = new BubbleField.Bubble();
		double smallest = 1, atTop = 0;
		for (double t = 0; t < 30; t += 0.005)
			if (BubbleField.at(2, 8, t, FULL_3, b) && b.y > FULL_3.floor() + FULL_3.depth() * 0.97) {
				atTop = Math.max(atTop, b.y);
				smallest = Math.min(smallest, b.size);
			}
		assertTrue(atTop > 0, "never reached the top");
		assertTrue(smallest < 0.02, "pop size " + smallest);
	}

	@Test
	void hostileInputsShowNothingAndNeverThrow() {
		BubbleField.Bubble b = new BubbleField.Bubble();
		assertFalse(BubbleField.at(0, 0, Double.NaN, FULL_3, b));
		assertFalse(BubbleField.at(0, 0, Double.POSITIVE_INFINITY, FULL_3, b));
		assertFalse(BubbleField.at(0, 0, 1, BubbleField.Liquid.of(3, 3, 0f), b));
		assertFalse(BubbleField.at(Integer.MAX_VALUE, Integer.MIN_VALUE, 1, BubbleField.Liquid.of(1, 1, Float.NaN), b));
		assertEquals(0, BubbleField.count(new BubbleField.Liquid(0, 0, 0, 0, 0, 5)));
		BubbleField.at(-1, -1, -50, FULL_3, b);
		BubbleField.at(Integer.MAX_VALUE, 7, 1e9, FULL_3, b);
	}
}
