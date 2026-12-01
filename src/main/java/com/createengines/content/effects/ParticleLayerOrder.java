package com.createengines.content.effects;

import java.util.Arrays;
import java.util.Comparator;

/**
 * The mod's own particle layers, in the order they are drawn: gas, then flame, then glow, so a flame is always painted
 * over exhaust smoke. All are drawn after vanilla's layers.
 */
public enum ParticleLayerOrder {

	/** Puffs of smoke, steam and air. They leave no depth behind, or one nearer the camera would still cut a flame out. */
	GAS(false, false),
	/** Tongues of exhaust flame. */
	FLAME(true, false),
	/** Blobs added to what is behind them, so crowds of them brighten instead of covering each other. */
	GLOW(false, true);

	private final boolean writesDepth;
	private final boolean additive;

	ParticleLayerOrder(boolean writesDepth, boolean additive) {
		this.writesDepth = writesDepth;
		this.additive = additive;
	}

	public boolean writesDepth() {
		return writesDepth;
	}

	public boolean additive() {
		return additive;
	}

	/**
	 * Sorts new layer instances into the order the particle engine will draw them, which for layers that are not
	 * vanilla's is NeoForge's: by identity hash code. The instance for a layer is then the one at its ordinal.
	 */
	public static <T> T[] inDrawOrder(T[] instances) {
		Arrays.sort(instances, Comparator.comparingInt(System::identityHashCode));
		return instances;
	}
}
