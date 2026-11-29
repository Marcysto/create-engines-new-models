package com.createengines.content.rotor;

import com.createengines.engine.topology.PrecisionParts;

import net.minecraft.util.StringRepresentable;

/**
 * How the rotor fitted is made: stock (any rotor from before there was a choice, and the compression rotors), lightweight or
 * precision. A housing holds one rotor, so this is never set beside a high or low compression.
 */
public enum RotorMake implements StringRepresentable {
	STANDARD("standard", 0), LIGHTWEIGHT("lightweight", PrecisionParts.LIGHTWEIGHT_ROTOR),
	PRECISION("precision", PrecisionParts.PRECISION_ROTOR);

	private final String name;
	private final int bits;

	RotorMake(String name, int bits) {
		this.name = name;
		this.bits = bits;
	}

	@Override
	public String getSerializedName() {
		return name;
	}

	/** What this adds to a chamber's {@link PrecisionParts} bits. */
	public int bits() {
		return bits;
	}
}
