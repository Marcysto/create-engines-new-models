package com.createengines.content.refinery;

/** The colour of a texture, kept free of Minecraft so it is unit tested. */
public final class TextureColour {

	private TextureColour() {
	}

	/**
	 * The average colour of a texture's pixels (ABGR, as sprites hold them) times a tint (ARGB), as ARGB. Clear pixels
	 * count for less; a texture with nothing in it gives the tint itself.
	 */
	public static int average(int[] abgr, int tint) {
		long red = 0, green = 0, blue = 0, weight = 0;
		for (int pixel : abgr) {
			int alpha = pixel >>> 24;
			red += (long) (pixel & 0xFF) * alpha;
			green += (long) (pixel >> 8 & 0xFF) * alpha;
			blue += (long) (pixel >> 16 & 0xFF) * alpha;
			weight += alpha;
		}
		if (weight == 0)
			return 0xFF000000 | tint;
		int r = (int) (red / weight) * (tint >> 16 & 0xFF) / 255;
		int g = (int) (green / weight) * (tint >> 8 & 0xFF) / 255;
		int b = (int) (blue / weight) * (tint & 0xFF) / 255;
		return 0xFF000000 | r << 16 | g << 8 | b;
	}
}
