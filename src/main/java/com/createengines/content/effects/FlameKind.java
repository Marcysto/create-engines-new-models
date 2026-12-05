package com.createengines.content.effects;

import org.jetbrains.annotations.Nullable;

import com.createengines.engine.sim.FuelSpec;

/**
 * How a fuel's fire looks where it leaves an engine: the colours of a lick of flame as it cools, the flashes of a backfire,
 * how far a tongue reaches, how many sparks come with it and how dirty the puff is that follows. Worked out from the fuel's
 * own figures, so a pack's fuel burns like the built-in fuel it resembles. {@link #GASOLINE} is the way every fuel looked
 * before there were kinds, so an engine whose fuel is not known looks as it always did. Kept free of the game so it can be tested.
 */
public enum FlameKind {

	/** The orange and yellow every fuel burned with before; gasoline, naphtha, and any fuel that fits none of the others. */
	GASOLINE(null, 0xFFB848, 0xE03000, 0xFFE0A0, 0xFF6000, 0xFF9828, 0xB01800, 1, 1, 1, 1),
	/** Alcohol with a bit of water in it: a pale blue root under a light yellow, thin and quick. */
	ETHANOL(new float[][] {{0.78f, 0.88f, 1}, {1, 0.9f, 0.55f}, {1, 0.6f, 0.16f}, {0.82f, 0.3f, 0.06f}, {0.3f, 0.12f, 0.1f}},
		0xCFE0FF, 0xE08A30, 0xE6F0FF, 0xF08A30, 0xFFB050, 0xA03810, 0.9f, 0.8f, 0.6f, 0.35f),
	/** Methanol burns nearly invisible: a thin violet-blue that barely lights what is around it, with almost no sparks. */
	METHANOL(new float[][] {{0.82f, 0.9f, 1}, {0.55f, 0.66f, 1}, {0.42f, 0.46f, 0.92f}, {0.34f, 0.3f, 0.62f}, {0.2f, 0.17f, 0.32f}},
		0xA8C0FF, 0x4A4CC0, 0xD0DCFF, 0x6058D0, 0x8098FF, 0x302890, 0.55f, 0.65f, 0.3f, 0.15f),
	/** Diesel, plant oil and biodiesel: slow, deep orange going to red and a heavy sooty tail, a lazy flame with few sparks. */
	DIESEL(new float[][] {{1, 0.74f, 0.36f}, {1, 0.46f, 0.08f}, {0.82f, 0.22f, 0.04f}, {0.4f, 0.13f, 0.07f}, {0.18f, 0.1f, 0.09f}},
		0xFF9A40, 0xA02000, 0xFFC878, 0xC03800, 0xE06818, 0x701000, 1, 0.85f, 0.5f, 1.1f),
	/** Kerosene: a bright yellow-white flame that holds its length. */
	KEROSENE(new float[][] {{1, 0.98f, 0.82f}, {1, 0.86f, 0.34f}, {1, 0.58f, 0.12f}, {0.85f, 0.27f, 0.05f}, {0.3f, 0.12f, 0.08f}},
		0xFFD878, 0xF05010, 0xFFF4C8, 0xFF7810, 0xFFB038, 0xB02000, 1, 1.1f, 0.8f, 1);

	/** Colour stops of a tongue from new to spent, or null for the usual ones in {@link FlameMotion}. */
	private final float @Nullable [][] ramp;
	private final int lickFrom, lickTo, flashFrom, flashTo, bloomFrom, bloomTo;
	private final float strength, reach, sparkShare, smokiness;

	FlameKind(float @Nullable [][] ramp, int lickFrom, int lickTo, int flashFrom, int flashTo, int bloomFrom, int bloomTo,
			  float strength, float reach, float sparkShare, float smokiness) {
		this.ramp = ramp;
		this.lickFrom = lickFrom;
		this.lickTo = lickTo;
		this.flashFrom = flashFrom;
		this.flashTo = flashTo;
		this.bloomFrom = bloomFrom;
		this.bloomTo = bloomTo;
		this.strength = strength;
		this.reach = reach;
		this.sparkShare = sparkShare;
		this.smokiness = smokiness;
	}

	/**
	 * The look of what burns {@code fuel}: a fuel that burns clean and cools its charge is an alcohol (the more it cools, the more
	 * like methanol), one that soots and needs no spark is a diesel, a spark fuel that is hard to light is kerosene and anything
	 * else is gasoline. A fuel that is not known is gasoline.
	 */
	public static FlameKind of(@Nullable FuelSpec fuel) {
		if (fuel == null)
			return GASOLINE;
		if (fuel.sootFactor() <= 0 && fuel.chargeCooling() >= METHANOL_COOLING)
			return METHANOL;
		if (fuel.sootFactor() <= 0 && fuel.chargeCooling() > 0)
			return ETHANOL;
		if (fuel.sootFactor() >= SOOTY && !fuel.needsSpark())
			return DIESEL;
		if (fuel.needsSpark() && fuel.flammability() < 1)
			return KEROSENE;
		return GASOLINE;
	}

	/** Charge cooling from which a clean fuel burns like methanol and not like ethanol (ethanol 0.08, methanol 0.17). */
	private static final double METHANOL_COOLING = 0.12;
	/** Soot factor from which a fuel that needs no spark burns as a diesel does (biodiesel 0.5, diesel 1). */
	private static final double SOOTY = 0.5;

	/** The colour of a tongue of this fuel's flame {@code life} of the way through it, as red, green and blue. */
	public float[] colour(float life) {
		return ramp == null ? FlameMotion.flameColour(life) : FlameMotion.ramp(ramp, life);
	}

	/** Colour of the short-lived glow at the mouth of a lick of flame, 0xRRGGBB, when new. */
	public int lickFrom() {
		return lickFrom;
	}

	public int lickTo() {
		return lickTo;
	}

	/** Colours of a backfire's white flash at the mouth. */
	public int flashFrom() {
		return flashFrom;
	}

	public int flashTo() {
		return flashTo;
	}

	/** Colours of the bloom of fire a backfire throws out along the pipe. */
	public int bloomFrom() {
		return bloomFrom;
	}

	public int bloomTo() {
		return bloomTo;
	}

	/** How solid the flame is against what is behind it, 1 for the usual: methanol's is half seen. */
	public float strength() {
		return strength;
	}

	/** How far a tongue travels against the usual, 1 for gasoline. */
	public float reach() {
		return reach;
	}

	/** How many sparks come with the flame against the usual, 1 for gasoline. */
	public float sparkShare() {
		return sparkShare;
	}

	/** How much dirty smoke a backfire leaves against the usual, 1 for the sooty fuels' and next to none for the clean alcohols. */
	public float smokiness() {
		return smokiness;
	}

	/** Whether this is the look every fuel had before kinds: the particles and numbers of the old flame. */
	public boolean usual() {
		return this == GASOLINE;
	}

	/** The kind at {@code ordinal}, gasoline for a number that is none. */
	public static FlameKind byOrdinal(int ordinal) {
		FlameKind[] kinds = values();
		return ordinal < 0 || ordinal >= kinds.length ? GASOLINE : kinds[ordinal];
	}
}
