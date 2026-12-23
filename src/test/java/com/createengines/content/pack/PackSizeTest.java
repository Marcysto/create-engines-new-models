package com.createengines.content.pack;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The pack sizes' figures and the footprint arithmetic (docs/ROADMAP-3.0.md, benchtop designer, stage 1). */
class PackSizeTest {

	@Test
	void theFiguresGetWorseTheSmallerThePack() {
		PackSize[] sizes = PackSize.values();
		for (int i = 1; i < sizes.length; i++) {
			assertTrue(sizes[i].divisor() > sizes[i - 1].divisor(), "sizes run from half down to an eighth");
			assertTrue(sizes[i].output() < sizes[i - 1].output(), "output falls with size");
			assertTrue(sizes[i].cooling() < sizes[i - 1].cooling(), "cooling falls with size");
			assertTrue(sizes[i].fuel() > sizes[i - 1].fuel(), "fuel per SU rises as size falls");
		}
	}

	@Test
	void aPackMakesMoreThanItsVolumeAlone() {
		// Output above what volume gives: more than 35% at 1/2 (a share of 1/8 by volume would be 12.5%)
		for (PackSize size : PackSize.values()) {
			double volume = 1.0 / (size.divisor() * size.divisor() * size.divisor());
			assertTrue(size.output() > volume, size + " makes more than its volume");
			assertTrue(size.output() > 0 && size.output() < 1, size + " output is a share");
			assertTrue(size.cooling() > 0 && size.cooling() < 1, size + " cooling is a share");
			assertTrue(size.fuel() > 1, size + " burns more per SU");
		}
		assertTrue(PackSize.HALF.output() > 0.35, "more than 35% at 1/2");
	}

	@Test
	void aFootprintRoundsEachEdgeUpAndNeverBelowOneBlock() {
		assertArrayEquals(new int[] {1, 1, 1}, PackSize.HALF.footprint(1, 1, 1));
		assertArrayEquals(new int[] {2, 1, 2}, PackSize.HALF.footprint(4, 2, 3));
		assertArrayEquals(new int[] {2, 1, 1}, PackSize.QUARTER.footprint(5, 4, 1));
		assertArrayEquals(new int[] {1, 1, 1}, PackSize.EIGHTH.footprint(8, 3, 1));
		assertArrayEquals(new int[] {2, 1, 1}, PackSize.EIGHTH.footprint(9, 8, 8));
	}

	@Test
	void theThreadsExamplesStandInTheCellsItAsksFor() {
		// "1x1x1, 2x1x1, 2x1x2": a 72-block four at 1/2, 1/4 and 1/8
		assertEquals(1, PackSize.EIGHTH.footprintCells(8, 3, 3));
		assertEquals(2, PackSize.QUARTER.footprintCells(8, 3, 3));
		assertEquals(4 * 2 * 2, PackSize.HALF.footprintCells(8, 3, 3));
	}

	@Test
	void anEdgeBelowOneBlockIsRefused() {
		assertThrows(IllegalArgumentException.class, () -> PackSize.HALF.footprint(0, 1, 1));
		assertThrows(IllegalArgumentException.class, () -> PackSize.HALF.footprint(1, -2, 1));
	}

	@Test
	void aSizeIsFoundByNameInAnyCase() {
		assertEquals(PackSize.QUARTER, PackSize.byName("Quarter"));
		assertEquals(PackSize.EIGHTH, PackSize.byName("EIGHTH"));
		assertNull(PackSize.byName("third"));
		assertNull(PackSize.byName(""));
	}
}
