package com.createengines.content;

/**
 * How much louder an engine with an open exhaust is played in the world (the author, 2026-12-01: brighter, but it could be
 * louder in game). A steady engine settles about 3 dB quieter ({@link EngineChorus.Settle}) and a note plays a little under
 * its source's full volume: an open exhaust does neither, a muffled one both, and a part-muffled one in proportion. Neither
 * touches the note itself, so nothing is driven any harder. Pure Java, so it is tested.
 */
final class OpenExhaust {

	/** The source volume of a muffled engine's note, with the volume setting at 1. */
	static final float MUFFLED_VOLUME = 0.9f;

	private OpenExhaust() {
	}

	/** How open an exhaust is, 0 to 1, from how muffled it is. */
	static float share(float muffling) {
		return Float.isFinite(muffling) ? 1 - Math.clamp(muffling, 0f, 1f) : 0;
	}

	/** The share an engine is played at, from what it has settled to. */
	static float settled(float settle, float open) {
		return settle + (1 - settle) * open;
	}

	/** The source volume its note plays at, before the volume setting: never past full. */
	static float volume(float open) {
		return MUFFLED_VOLUME + (1 - MUFFLED_VOLUME) * open;
	}
}
