package com.createengines.compat.pym;

/**
 * What a sound of this mod answers when Pym asks its scale. Apart from {@link PymBridge} because it names no game or Pym
 * type, so a unit test can read it.
 */
public final class PymScale {

	/** No scale: a value Pym cannot use, which it takes as "not scaled", so it neither shifts the pitch nor stretches. */
	public static final double NONE = Double.NaN;

	private PymScale() {
	}
}
