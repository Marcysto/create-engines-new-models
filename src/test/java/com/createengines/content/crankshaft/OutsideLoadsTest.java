package com.createengines.content.crankshaft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OutsideLoadsTest {

	@Test
	void twoSourcesAddUpRatherThanOverwriteEachOther() {
		OutsideLoads<String> loads = new OutsideLoads<>();
		assertTrue(loads.put("west", 4));
		assertTrue(loads.put("east", 2.5f));
		assertEquals(6.5f, loads.total());
		assertTrue(loads.put("west", 1));
		assertEquals(3.5f, loads.total());
	}

	@Test
	void sayingTheSameLoadAgainChangesNothing() {
		OutsideLoads<String> loads = new OutsideLoads<>();
		loads.put("west", 4);
		assertFalse(loads.put("west", 4));
		assertFalse(loads.put("never there", 0));
	}

	@Test
	void nothingOrJunkLetsTheSourceGo() {
		for (float none : new float[] {0, -3, Float.NaN, Float.POSITIVE_INFINITY}) {
			OutsideLoads<String> loads = new OutsideLoads<>();
			loads.put("west", 4);
			assertTrue(loads.put("west", none), "Load of " + none);
			assertEquals(0, loads.total(), "Load of " + none);
			assertTrue(loads.isEmpty(), "Load of " + none);
		}
	}

	@Test
	void aSourceThatNoLongerHoldsIsLetGoAndTheRestStay() {
		OutsideLoads<String> loads = new OutsideLoads<>();
		loads.put("west", 4);
		loads.put("east", 2);
		assertFalse(loads.retain(source -> true));
		assertTrue(loads.retain("east"::equals));
		assertEquals(2, loads.total());
		assertTrue(loads.retain(source -> false));
		assertEquals(0, loads.total());
		assertTrue(loads.isEmpty());
	}

	@Test
	void eachSourceCanBeAskedWhatItHasOn() {
		OutsideLoads<String> loads = new OutsideLoads<>();
		loads.put("west", 4);
		assertEquals(4, loads.get("west"));
		assertEquals(0, loads.get("east"));
	}
}
