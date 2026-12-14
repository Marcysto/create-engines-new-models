package com.createengines;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.createengines.content.refinery.TextureColour;

import org.junit.jupiter.api.Test;

/** A sight window takes a modded fluid's colour from its texture (ABGR pixels) and its tint (ARGB). */
class TextureColourTest {

	private static final int WHITE_TINT = 0xFFFFFFFF;

	@Test
	void aColouredTextureKeepsItsColourUnderAWhiteTint() {
		assertEquals(0xFF102030, TextureColour.average(new int[] {0xFF302010, 0xFF302010}, WHITE_TINT));
	}

	@Test
	void aGreyTextureTakesTheTint() {
		assertEquals(0xFF804000, TextureColour.average(new int[] {0xFFFFFFFF}, 0xFF804000));
	}

	@Test
	void clearPixelsDoNotCount() {
		assertEquals(0xFF0000FF, TextureColour.average(new int[] {0xFFFF0000, 0x000000FF}, WHITE_TINT));
	}

	@Test
	void anEmptyTextureGivesTheTint() {
		assertEquals(0xFF123456, TextureColour.average(new int[] {0}, 0x123456));
	}
}
