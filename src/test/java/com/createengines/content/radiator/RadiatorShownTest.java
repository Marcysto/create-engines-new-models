package com.createengines.content.radiator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class RadiatorShownTest {

	/** The case the old decimal packing lost: heat down a unit while the airflow rose by ten read the same. */
	@Test
	void heatAndAirflowNeverRunIntoEachOther() {
		assertNotEquals(RadiatorShown.key(1, 0, false, false), RadiatorShown.key(0, 10, false, false));
		assertNotEquals(RadiatorShown.key(5, 2.0, false, false), RadiatorShown.key(4, 12.0, false, false));
	}

	@Test
	void eachShownPartMovesTheKey() {
		long base = RadiatorShown.key(40, 3.2, false, true);
		assertNotEquals(base, RadiatorShown.key(41, 3.2, false, true));
		assertNotEquals(base, RadiatorShown.key(40, 3.3, false, true));
		assertNotEquals(base, RadiatorShown.key(40, 3.2, true, true));
		assertNotEquals(base, RadiatorShown.key(40, 3.2, false, false));
	}

	/** What the goggles round away does not send. */
	@Test
	void changesTheGogglesDoNotShowAreNotSent() {
		assertEquals(RadiatorShown.key(40.2, 3.21, false, true), RadiatorShown.key(39.9, 3.18, false, true));
	}
}
