package com.createengines.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.createengines.api.FiringStep;

class FiringWordsTest {

	@Test
	void aBankIsNamedForWhereTheCylinderSitsFromItsThrow() {
		assertEquals("up", FiringWords.bank(0, 1, 0));
		assertEquals("down", FiringWords.bank(0, -1, 0));
		assertEquals("north", FiringWords.bank(0, 0, -1));
		assertEquals("south", FiringWords.bank(0, 0, 1));
		assertEquals("east", FiringWords.bank(1, 0, 0));
		assertEquals("west", FiringWords.bank(-1, 0, 0));
		assertEquals("up-east", FiringWords.bank(1, 1, 0));
		assertEquals("down-north", FiringWords.bank(0, -1, -1));
	}

	@Test
	void anAngleStaysInsideTheCycle() {
		assertEquals(0f, FiringWords.tenths(719.97));
		assertEquals(0f, FiringWords.tenths(720));
		assertEquals(719.9f, FiringWords.tenths(-0.1));
		assertEquals(360.5f, FiringWords.tenths(360.46));
	}

	@Test
	void theSequenceIsWrittenAsTheTimingToolWritesIt() {
		assertEquals("1-3-4-2", FiringWords.sequence(List.of(step(0, 1), step(180, 3), step(360, 4), step(540, 2))));
		assertEquals("", FiringWords.sequence(List.of()));
	}

	@Test
	void twoStrokesAloneSayTheOrderOfOneTurn() {
		assertEquals("1-3-4-2", FiringWords.sequence(List.of(step(0, 1), step(90, 3), step(180, 4), step(270, 2),
			step(360, 1), step(450, 3), step(540, 4), step(630, 2))));
		// With a four-stroke among them the turns differ, so the whole cycle is said
		assertEquals("1-2-1", FiringWords.sequence(List.of(step(0, 1), step(180, 2), step(360, 1))));
		// Rotors fire twice a cycle and have always been written twice
		assertEquals("1-2-1-2", FiringWords.sequence(List.of(rotor(0, 1), rotor(180, 2), rotor(360, 1), rotor(540, 2))));
	}

	private static FiringStep step(float angle, int cylinder) {
		return new FiringStep(angle, cylinder, 1, cylinder, "up", false, true);
	}

	private static FiringStep rotor(float angle, int cylinder) {
		return new FiringStep(angle, cylinder, 1, cylinder, "rotor", true, true);
	}
}
