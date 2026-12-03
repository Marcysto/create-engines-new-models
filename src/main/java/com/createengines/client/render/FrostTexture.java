package com.createengines.client.render;

/**
 * Where things are in the frost texture, {@code block/frost}: a strip of {@link #LAYERS} tiles, each covering one block. The
 * first is the rime ({@link #HAZE}), a soft, uneven white haze drawn see-through over the metal; the second is the crystal
 * glints ({@link #GLINT}), sparse needles drawn {@link #GLINT_LIFT} above the haze so they catch the light on their own. Each
 * block's tile is mirrored its own way ({@link #variant}), so a long pipe or a big tank does not repeat one pattern.
 * <p>
 * Pure arithmetic, so it is tested without a game. Never non-finite and never outside its ranges.
 */
public final class FrostTexture {

	/** Tiles in the strip; {@code tools/generate_textures.py} draws the same number. */
	public static final int LAYERS = 2;
	public static final int HAZE = 0, GLINT = 1;
	/** How far the glints stand above the haze, in blocks (a tenth of a pixel). */
	public static final double GLINT_LIFT = 0.006;
	/** Keeps a tile's texture coordinates off the edges of its tile in the strip, so its neighbour never bleeds in. */
	private static final float INSET = 0.002f;

	private FrostTexture() {
	}

	/** The strip's texture coordinate across for {@code local} (0..1 across a tile) in tile {@code layer}. */
	public static float u(int layer, float local) {
		int k = Math.max(0, Math.min(LAYERS - 1, layer));
		return (k + INSET + clamp(local) * (1 - 2 * INSET)) / LAYERS;
	}

	/** The strip's texture coordinate down for {@code local} (0..1 down a tile). */
	public static float v(float local) {
		return INSET + clamp(local) * (1 - 2 * INSET);
	}

	/**
	 * How opaque the glints are where the rime has grown to {@code coverage}: they come in after the haze, so thin frost is a
	 * bare haze and the crystals show where it is thick.
	 */
	public static float glint(float coverage) {
		float c = clamp(coverage);
		return c * c;
	}

	/** Which way a block's tile is mirrored, 0..3 (bit 1 across, bit 2 down), fixed for a block {@code x, y, z} and its {@code face}. */
	public static int variant(int x, int y, int z, int face) {
		int h = x * 73856093 ^ y * 19349663 ^ z * 83492791 ^ face * 2654435;
		h ^= h >>> 15;
		h *= 0x2c1b3c6d;
		h ^= h >>> 12;
		return h & 3;
	}

	/** {@code local} (0..1 across a tile), turned end for end if {@code variant} has the {@code bit} set. */
	public static float mirror(int variant, int bit, float local) {
		return (variant & bit) != 0 ? 1 - local : local;
	}

	private static float clamp(float value) {
		return Float.isFinite(value) ? Math.max(0, Math.min(1, value)) : 0;
	}
}
