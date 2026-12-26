package com.createengines.client.designer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DesignerHintPlaceTest {

	/** The scaled windows of the designer's pictures: the smallest there is, 854 by 480 at 2 and 1280 by 720 at 3. */
	private static final int[][] WINDOWS = {{320, 240}, {427, 240}, {426, 240}};

	@Test
	void aHintThatFitsIsWhollyInTheWindowWhereverTheMouseIs() {
		for (int[] window : WINDOWS)
			for (int width : new int[] {20, 178, 200})
				for (int height : new int[] {8, 28, 98})
					for (int x = 0; x < window[0]; x += 7)
						for (int y = 0; y < window[1]; y += 7) {
							int[] at = DesignerHintPlace.at(window[0], window[1], x, y, width, height);
							String where = width + " by " + height + " at " + x + ", " + y + ": " + at[0] + ", " + at[1];
							assertTrue(at[0] >= DesignerHintPlace.FRAME && at[0] + width + DesignerHintPlace.FRAME <= window[0], where);
							assertTrue(at[1] >= DesignerHintPlace.FRAME && at[1] + height + DesignerHintPlace.FRAME <= window[1], where);
						}
	}

	@Test
	void withRoomItStandsBesideThePointerAsTheGamePutsIt() {
		assertArrayEquals(new int[] {112, 88}, DesignerHintPlace.at(427, 240, 100, 100, 150, 28));
		assertArrayEquals(new int[] {400 - 12 - 150, 88}, DesignerHintPlace.at(427, 240, 400, 100, 150, 28));
	}

	@Test
	void atTheTopItGoesUnderThePointerNotOverTheButton() {
		int[] at = DesignerHintPlace.at(426, 240, 235, 10, 178, 18);
		assertTrue(at[1] >= 10 + 12, "under the button pointed at: " + at[1]);
	}

	@Test
	void oneTooTallForTheWindowShowsItsFirstLines() {
		assertArrayEquals(new int[] {22, DesignerHintPlace.FRAME}, DesignerHintPlace.at(320, 240, 10, 120, 100, 400));
	}
}
