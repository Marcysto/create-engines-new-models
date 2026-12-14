package com.createengines.content.radiator;

/**
 * What a Radiator's goggles show (whole heat units, the airflow to a tenth, whether it boils and whether it is on an
 * engine) as one number that moves whenever any of them does, so the block entity sends only then. Each part has bits of
 * its own: packed as decimal digits, an airflow of 10 or more ran into the heat and a change could go unsent. Pure, so it is
 * unit tested.
 */
final class RadiatorShown {

	private RadiatorShown() {
	}

	static long key(double heat, double airflow, boolean boiling, boolean onEngine) {
		return Math.round(heat) << 32 | (Math.round(airflow * 10) & 0x3FFFFFFFL) << 2 | (boiling ? 1 : 0) | (onEngine ? 2 : 0);
	}
}
