package com.createengines.content.plate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class PlateLetteringTest {

	private static List<String> texts(List<PlateLettering.Line> lines) {
		return lines.stream()
			.map(PlateLettering.Line::text)
			.toList();
	}

	@Test
	void aNamedStampedPlateShowsTheNameAndTheBuilderAndItsFigures() {
		List<PlateLettering.Line> lines = PlateLettering.lines("Thunder V8", "Built by Alex", "120 SU @ 256", "Class A 612");
		assertEquals(List.of("Thunder V8", "Built by Alex", "120 SU @ 256", "Class A 612"), texts(lines));
		assertEquals(List.of(false, false, true, true), lines.stream()
			.map(PlateLettering.Line::figures)
			.toList(), "only the measured lines fade with a stale stamp");
	}

	@Test
	void linesWithNothingToSayAreLeftOut() {
		assertEquals(List.of("Thunder V8", "Built by Alex"), texts(PlateLettering.lines("Thunder V8", "Built by Alex", "", "")));
		assertEquals(List.of("Built by Alex", "120 SU @ 256", "Class A 612"),
			texts(PlateLettering.lines("", "Built by Alex", "120 SU @ 256", "Class A 612")));
		assertEquals(List.of("Thunder V8"), texts(PlateLettering.lines("Thunder V8", "", "", "")));
		assertTrue(PlateLettering.lines("", "", "", "")
			.isEmpty());
	}

	@Test
	void theBlockOfTextIsCentredOnTheFace() {
		for (int count = 1; count <= 4; count++) {
			float top = PlateLettering.top(count);
			float bottom = top + (count - 1) * PlateLettering.LINE_PITCH + PlateLettering.LETTER_HEIGHT;
			assertEquals(0, top + bottom, 1e-6, count + " lines");
		}
	}

	@Test
	void fourLinesFitInsideTheRimOfALonePlate() {
		// The face inside the rim is 9 - 2 * 0.7 pixels deep; one block is 1 / 0.0085 text pixels
		float faceDepth = (9 - 2 * 0.7f) / 16 / 0.0085f;
		float height = 3 * PlateLettering.LINE_PITCH + PlateLettering.LETTER_HEIGHT;
		assertTrue(height < faceDepth - 8, "four lines, " + height + " text pixels, in a face " + faceDepth + " deep");
	}
}
